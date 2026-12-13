package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.DietaryTags;
import com.sheshbazar.model.Donation;
import com.sheshbazar.model.DonationStatus;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Ngo;
import com.sheshbazar.model.NgoKind;
import com.sheshbazar.model.Shop;
import com.sheshbazar.repository.DonationRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JdbcDonationRepository extends JdbcSupport implements DonationRepository {
    private static final String NGO_COLUMNS = """
            n.id AS n_id, n.name AS n_name, n.kind AS n_kind, n.about AS n_about, n.address AS n_address, n.contact AS n_contact, n.email AS n_email, n.mobile AS n_mobile,
            n.zone_id AS n_zone, n.lang AS n_lang, n.active AS n_active, n.demo AS n_demo,
            z.name AS n_zone_name, z.lat AS n_lat, z.lon AS n_lon
            """;
    private static final String NGO = "SELECT " + NGO_COLUMNS + " FROM ngos n JOIN zones z ON z.id = n.zone_id ";
    private static final String DONATION = "SELECT d.*, " + NGO_COLUMNS + """
            , s.name AS s_name, s.address AS s_address, s.area AS s_area, s.district AS s_district,
            s.lat AS s_lat, s.lon AS s_lon, s.seller_id AS s_seller, u.mobile AS s_mobile,
            b.expiry_at AS b_expiry, l.dietary_tags AS l_tags, l.food_type AS l_type
            FROM donations d
            LEFT JOIN ngos n ON n.id = d.ngo_id
            LEFT JOIN zones z ON z.id = n.zone_id
            JOIN shops s ON s.id = d.shop_id
            JOIN users u ON u.id = s.seller_id
            JOIN listings l ON l.id = d.listing_id
            LEFT JOIN batches b ON b.id = d.batch_id
            """;

    public JdbcDonationRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public long insert(Donation d) {
        long id = insert("""
                        INSERT INTO donations (shop_id, listing_id, batch_id, title, quantity, unit_value, note, lang,
                                               status, pickup_code, respond_by, collect_by, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                d.getShopId(), d.getListingId(), d.getBatchId(), d.getTitle(), d.getQuantity(),
                d.getUnitValue(), d.getNote(), d.getLang(), d.getStatus(), d.getPickupCode(), d.getRespondBy(), d.getCollectBy(),
                d.getCreatedAt());
        d.setId(id);
        for (Donation.Offer o : d.getOffers()) {
            update("INSERT INTO donation_offers (donation_id, ngo_id, opens_at) VALUES (?, ?, ?)", id, o.ngo().id(), o.opensAt());
        }
        return id;
    }

    @Override
    public Optional<Donation> findById(long id) {
        return load(" WHERE d.id = ?", id).stream().findFirst();
    }

    @Override
    public Optional<Donation> findByOffer(long offerId) {
        return load(" WHERE d.id = (SELECT donation_id FROM donation_offers WHERE id = ?)", offerId).stream().findFirst();
    }

    /** Loads donations and, with one more query, everyone who was asked. */
    private List<Donation> load(String where, Object... params) {
        List<Donation> list = query(DONATION + where, JdbcDonationRepository::map, params);
        if (list.isEmpty()) {
            return list;
        }
        Map<Long, List<Donation.Offer>> offers = new HashMap<>();
        String marks = String.join(",", Collections.nCopies(list.size(), "?"));
        query("SELECT o.id AS o_id, o.donation_id, o.answer, o.opens_at, o.sent, " + NGO_COLUMNS
                        + " FROM donation_offers o JOIN ngos n ON n.id = o.ngo_id JOIN zones z ON z.id = n.zone_id"
                        + " WHERE o.donation_id IN (" + marks + ") ORDER BY o.id",
                rs -> offers.computeIfAbsent(rs.getLong("donation_id"), k -> new ArrayList<>())
                        .add(new Donation.Offer(rs.getLong("o_id"), mapNgo(rs), enumOf(Donation.Answer.class, rs, "answer"),
                                instant(rs, "opens_at"), rs.getBoolean("sent"))),
                list.stream().map(Donation::getId).toArray());
        list.forEach(d -> d.setOffers(offers.getOrDefault(d.getId(), List.of())));
        return list;
    }

    @Override
    public List<Donation> findByShop(long shopId) {
        return load(" WHERE d.shop_id = ? ORDER BY d.created_at DESC, d.id DESC LIMIT 100", shopId);
    }

    @Override
    public List<Donation> findRecent(int limit) {
        return load(" ORDER BY d.created_at DESC, d.id DESC LIMIT " + Math.max(1, limit));
    }

    @Override
    public List<Donation> findOverdue(Instant respondBy, Instant collectBy) {
        return load(" WHERE (d.status = 'OFFERED' AND d.respond_by <= ?)"
                + " OR (d.status = 'ACCEPTED' AND d.collect_by <= ?)", respondBy, collectBy);
    }

    @Override
    public long countOpen(long shopId) {
        return queryLong("SELECT COUNT(*) FROM donations WHERE shop_id = ? AND status IN ('OFFERED', 'ACCEPTED')", shopId);
    }

    @Override
    public boolean move(long id, DonationStatus from, DonationStatus to, Instant at) {
        return update("UPDATE donations SET status = ?, closed_at = ? WHERE id = ? AND status = ?",
                to, to.isOpen() ? null : at, id, from) == 1;
    }

    @Override
    public boolean acceptBy(long id, long ngoId, Instant at) {
        return update("UPDATE donations SET status = 'ACCEPTED', ngo_id = ?, responded_at = ?"
                + " WHERE id = ? AND status = 'OFFERED'", ngoId, at, id) == 1;
    }

    @Override
    public boolean answer(long offerId, Donation.Answer answer, Instant at) {
        return update("UPDATE donation_offers SET answer = ?, answered_at = ? WHERE id = ? AND answer = 'WAITING'",
                answer, at, offerId) == 1;
    }

    @Override
    public long countWaiting(long donationId) {
        return queryLong("SELECT COUNT(*) FROM donation_offers WHERE donation_id = ? AND answer = 'WAITING'", donationId);
    }

    @Override
    public void openAll(long donationId, Instant now) {
        update("UPDATE donation_offers SET opens_at = ? WHERE donation_id = ? AND answer = 'WAITING' AND opens_at > ?",
                now, donationId, now);
    }

    @Override
    public List<Long> findDueOffers(Instant now) {
        return query("SELECT o.id FROM donation_offers o JOIN donations d ON d.id = o.donation_id"
                + " WHERE o.sent = FALSE AND o.opens_at <= ? AND o.answer = 'WAITING' AND d.status = 'OFFERED'"
                + " AND d.respond_by > ?", rs -> rs.getLong(1), now, now);
    }

    @Override
    public boolean markSent(long offerId) {
        return update("UPDATE donation_offers SET sent = TRUE WHERE id = ? AND sent = FALSE", offerId) == 1;
    }

    @Override
    public Map<Long, Long> collectedByNgo() {
        Map<Long, Long> counts = new HashMap<>();
        query("SELECT ngo_id, COUNT(*) AS n FROM donations WHERE status = 'COLLECTED' GROUP BY ngo_id",
                rs -> counts.put(rs.getLong("ngo_id"), rs.getLong("n")));
        return counts;
    }

    @Override
    public Totals totals() {
        return queryOne("""
                SELECT COUNT(*) AS n, COALESCE(SUM(quantity), 0) AS items,
                       COALESCE(SUM(quantity * unit_value), 0) AS total
                FROM donations WHERE status = 'COLLECTED'""",
                rs -> new Totals(rs.getLong("n"), rs.getLong("items"), money(rs, "total")))
                .orElseGet(() -> new Totals(0, 0, Money.of("0")));
    }

    @Override
    public List<Ngo> findNgos() {
        return query(NGO + " ORDER BY n.active DESC, n.name", JdbcDonationRepository::mapNgo);
    }

    @Override
    public Optional<Ngo> findNgo(long id) {
        return queryOne(NGO + " WHERE n.id = ?", JdbcDonationRepository::mapNgo, id);
    }

    @Override
    public boolean ngoEmailTaken(String email, long exceptId) {
        return queryLong("SELECT COUNT(*) FROM ngos WHERE email = ? AND id <> ?", email, exceptId) > 0;
    }

    @Override
    public long insertNgo(Ngo n, Instant at) {
        return insert("""
                        INSERT INTO ngos (name, kind, about, address, contact, email, mobile, zone_id, lang, active, demo, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                n.name(), n.kind(), n.about(), n.address(), n.contact(), n.email(), n.mobile(), n.zoneId(), n.lang(), n.active(), n.demo(), at);
    }

    @Override
    public void updateNgo(Ngo n) {
        update("UPDATE ngos SET name = ?, kind = ?, about = ?, address = ?, contact = ?, email = ?, mobile = ?, zone_id = ?,"
                        + " lang = ?, demo = ? WHERE id = ?",
                n.name(), n.kind(), n.about(), n.address(), n.contact(), n.email(), n.mobile(), n.zoneId(), n.lang(), n.demo(), n.id());
    }

    @Override
    public void setNgoActive(long id, boolean active) {
        update("UPDATE ngos SET active = ? WHERE id = ?", active, id);
    }

    private static Ngo mapNgo(ResultSet rs) throws SQLException {
        return new Ngo(rs.getLong("n_id"), rs.getString("n_name"), enumOf(NgoKind.class, rs, "n_kind"),
                rs.getString("n_about"), rs.getString("n_address"), rs.getString("n_contact"), rs.getString("n_email"),
                rs.getString("n_mobile"), rs.getLong("n_zone"), rs.getString("n_zone_name"),
                new GeoPoint(rs.getDouble("n_lat"), rs.getDouble("n_lon")), rs.getString("n_lang"),
                rs.getBoolean("n_active"), rs.getBoolean("n_demo"));
    }

    private static Donation map(ResultSet rs) throws SQLException {
        Donation d = new Donation();
        d.setId(rs.getLong("id"));
        d.setShopId(rs.getLong("shop_id"));
        d.setListingId(rs.getLong("listing_id"));
        d.setBatchId(nullableLong(rs, "batch_id"));
        d.setNgo(nullableLong(rs, "ngo_id") == null ? null : mapNgo(rs));
        d.setTitle(rs.getString("title"));
        d.setQuantity(rs.getInt("quantity"));
        d.setUnitValue(money(rs, "unit_value"));
        d.setNote(rs.getString("note"));
        d.setLang(rs.getString("lang"));
        d.setFood(!"NON_FOOD".equals(rs.getString("l_type")));
        d.setStatus(enumOf(DonationStatus.class, rs, "status"));
        d.setPickupCode(rs.getString("pickup_code"));
        d.setRespondBy(instant(rs, "respond_by"));
        d.setCollectBy(instant(rs, "collect_by"));
        d.setCreatedAt(instant(rs, "created_at"));
        d.setExpiryAt(instant(rs, "b_expiry"));
        d.setDietaryTags(DietaryTags.fromDb(rs.getString("l_tags")));
        Shop s = new Shop();
        s.setId(d.getShopId());
        s.setSellerId(rs.getLong("s_seller"));
        s.setName(rs.getString("s_name"));
        s.setAddress(rs.getString("s_address"));
        s.setArea(rs.getString("s_area"));
        s.setDistrict(rs.getString("s_district"));
        s.setLocation(new GeoPoint(rs.getDouble("s_lat"), rs.getDouble("s_lon")));
        d.setShop(s);
        d.setSellerMobile(rs.getString("s_mobile"));
        return d;
    }
}
