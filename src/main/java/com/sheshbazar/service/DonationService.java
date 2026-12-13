package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.Donation;
import com.sheshbazar.model.DonationStatus;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.Ngo;
import com.sheshbazar.model.NgoKind;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.model.Zone;
import com.sheshbazar.policy.FoodSafetyPolicyFactory;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.DonationRepository;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.FormValidator;
import com.sheshbazar.util.SecureCodes;
import com.sheshbazar.util.TimeUtil;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Donating unsold food. Offering takes the food off sale at once (the same atomic stock update as an order), so it can
 * never be sold and donated. The seller's first choice is asked first; when it declines or stays silent, the others are
 * asked and the first to accept gets the items. If nobody accepts, or the one that did does not come, the items go back on sale exactly once. Collection always closes before the food-safety limit.
 */
public class DonationService {
    private static final Logger LOG = Logger.getLogger(DonationService.class.getName());
    /** The partner needs at least this long: half to answer, half to travel. */
    static final Duration MIN_NOTICE = Duration.ofMinutes(60);
    /** Suggested in the form: an hour to answer and an hour to come. */
    private static final Duration USUAL_NOTICE = Duration.ofHours(2);
    /** Accepted items cannot be sold, so they are not kept longer than a day. */
    static final Duration MAX_AHEAD = Duration.ofHours(24);
    /** Cooked food may have been out of the fridge: the 4-hour food-safety limit. */
    static final Duration COOKED_MAX_AHEAD = Duration.ofHours(4);
    /** An accepted donation is kept this long after the agreed time before it counts as missed. */
    static final Duration GRACE = Duration.ofMinutes(15);
    static final int MAX_OPEN = 10;
    /** The first choice plus this many others are asked at most. */
    static final int MAX_OTHERS = 4;
    private static final String SELLER_PAGE = "/seller/donations";

    private final DonationRepository donations;
    private final ListingService listingService;
    private final ShopService shopService;
    private final StockReserver stock;
    private final SettingsService settings;
    private final AuditLogRepository audit;
    private final Notifier notifier;
    private final DonationMailer mailer;
    private final TransactionManager tx;
    private final Clock clock;
    private Instant lastRun;

    public DonationService(DonationRepository donations, ListingService listingService, ShopService shopService,
                           StockReserver stock, SettingsService settings, AuditLogRepository audit, Notifier notifier,
                           DonationMailer mailer, TransactionManager tx, Clock clock) {
        this.donations = donations;
        this.listingService = listingService;
        this.shopService = shopService;
        this.stock = stock;
        this.settings = settings;
        this.audit = audit;
        this.notifier = notifier;
        this.mailer = mailer;
        this.tx = tx;
        this.clock = clock;
    }

    // ---- Seller ------------------------------------------------------------------------------------------------

    /** What can be donated from one listing right now; {@code blockedKey} explains why not. */
    public record Plan(Listing listing, Instant latest, Instant suggested, String blockedKey) {
        public Listing getListing() {
            return listing;
        }

        public Instant getLatest() {
            return latest;
        }

        public Instant getSuggested() {
            return suggested;
        }

        public String getBlockedKey() {
            return blockedKey;
        }

        public boolean isPossible() {
            return blockedKey == null;
        }
    }

    /** A partner and how far its area is from the shop. */
    public record Partner(Ngo ngo, double km, long collected) {
        public Ngo getNgo() {
            return ngo;
        }

        /** Donations it has collected so far. */
        public long getCollected() {
            return collected;
        }

        public Double getKm() {
            return km;
        }
    }

    public Plan plan(long sellerId, long listingId) {
        return plan(listingService.ownedListing(sellerId, listingId), clock.instant(), settings.stopSellingBuffer(),
                settings.reportThreshold());
    }

    /** Everything the seller could donate right now, the most urgent first. */
    public List<Plan> donatable(long sellerId) {
        Instant now = clock.instant();
        Duration buffer = settings.stopSellingBuffer();
        int threshold = settings.reportThreshold();
        return listingService.listingsForSeller(sellerId).stream()
                .map(l -> plan(l, now, buffer, threshold))
                .filter(Plan::isPossible)
                .sorted(Comparator.comparing(Plan::latest).thenComparing(p -> latestCollection(p.listing(), buffer)))
                .toList();
    }

    static Plan plan(Listing l, Instant now, Duration buffer, int reportThreshold) {
        Instant cap = now.plus(l.getFoodType() == FoodType.COOKED ? COOKED_MAX_AHEAD : MAX_AHEAD);
        Instant safe = latestCollection(l, buffer);
        Instant latest = safe.isBefore(cap) ? safe : cap;
        String blocked = null;
        if (l.getStatus() == ListingStatus.REMOVED
                || (l.getStatus() == ListingStatus.PAUSED && l.getReportCount() >= reportThreshold)) {
            blocked = "donate.blocked.removed"; // food that customers reported is never passed on
        } else if (l.getStock() <= 0) {
            blocked = "donate.blocked.noStock";
        } else if (latest.isBefore(now.plus(MIN_NOTICE))
                || (l instanceof SingleItemListing s && s.getBatch().getStatus() != BatchStatus.ACTIVE)) {
            blocked = "donate.blocked.tooLate";
        }
        Instant usual = now.plus(USUAL_NOTICE);
        return new Plan(l, latest, usual.isBefore(latest) ? usual : latest, blocked);
    }

    /** Last safe collection time: before the batch expires (with the safety buffer), or the end of a box's pickup. */
    static Instant latestCollection(Listing l, Duration buffer) {
        if (l instanceof SingleItemListing s) {
            return s.getBatch().getExpiryAt()
                    .minus(FoodSafetyPolicyFactory.forType(l.getFoodType()).effectiveBuffer(buffer));
        }
        return l.getPickupWindow().getEnd();
    }

    /** Active partners for this shop, nearest first. Demo shops only see demo partners, and real shops only real ones. */
    public List<Partner> partners(long sellerId) {
        Seller seller = shopService.seller(sellerId);
        boolean demo = Ngo.isDemoAddress(seller.getEmail());
        Shop shop = seller.getShop();
        Map<Long, Long> collected = donations.collectedByNgo();
        return donations.findNgos().stream()
                .filter(n -> n.active() && n.isDemo() == demo)
                .map(n -> new Partner(n, shop.getLocation().distanceKm(n.location()), collected.getOrDefault(n.id(), 0L)))
                .sorted(Comparator.comparingDouble(Partner::km))
                .toList();
    }

    /** Organisations that already said no to this listing (or did not come), so the seller can ask someone else. */
    public Map<Long, Boolean> saidNo(long sellerId, long listingId) {
        Map<Long, Boolean> ids = new HashMap<>();
        for (Donation d : forSeller(sellerId)) {
            if (d.getListingId() != listingId) {
                continue;
            }
            for (Donation.Offer o : d.getOffers()) {
                boolean missed = d.getStatus() == DonationStatus.MISSED && o.answer() == Donation.Answer.ACCEPTED;
                if (o.answer() == Donation.Answer.DECLINED || missed) {
                    ids.put(o.ngo().id(), true);
                }
            }
        }
        return ids;
    }

    public List<Donation> forSeller(long sellerId) {
        return donations.findByShop(shopService.shopOf(sellerId).getId());
    }

    public Donation offer(long sellerId, long listingId, Map<String, String> form) {
        shopService.seller(sellerId).requireVerified();
        // Whole milliseconds, as stored: otherwise the first choice's turn would start a fraction after "now".
        Instant now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        Plan plan = plan(sellerId, listingId);
        if (!plan.isPossible()) {
            throw new BusinessException(plan.blockedKey());
        }
        Listing listing = plan.listing();
        FormValidator v = new FormValidator();
        int quantity = v.intRange("quantity", form.get("quantity"), 1, listing.getStock());
        String note = v.optional("note", form.get("note"), 300);
        Instant collectBy = v.dateTime("collectBy", form.get("collectBy"));
        if (collectBy != null) {
            // The form has no seconds, so a time picked as "60 minutes from now" may be up to a minute short.
            if (collectBy.isBefore(now.plus(MIN_NOTICE).minusSeconds(60))) {
                v.reject("collectBy", "validation.donateTooSoon");
            } else if (collectBy.isAfter(plan.latest())) {
                v.reject("collectBy", "validation.donateTooLate");
            }
        }
        String first = form.get("ngoId") == null ? "" : form.get("ngoId").trim();
        List<Ngo> partners = partners(sellerId).stream().map(Partner::ngo).toList();
        List<Ngo> asked = new ArrayList<>(partners.stream().filter(n -> n.getKey().equals(first)).toList());
        if (asked.isEmpty()) {
            v.reject("ngoId", "validation.donateWho");
        } else if ("1".equals(form.get("askOthers"))) {
            Map<Long, Boolean> saidNo = saidNo(sellerId, listingId);
            partners.stream().filter(n -> !n.getKey().equals(first) && !saidNo.containsKey(n.id()))
                    .limit(MAX_OTHERS).forEach(asked::add);
        }
        v.throwIfInvalid();

        Donation donation = Donation.offer(listing, asked, quantity, note, SecureCodes.digits(6), collectBy, now);
        donation.setLang(form.get("lang"));
        tx.run(() -> {
            if (donations.countOpen(donation.getShopId()) >= MAX_OPEN) {
                throw new BusinessException("error.donationLimit", MAX_OPEN);
            }
            stock.reserve(listing, quantity);
            donations.insert(donation);
        });
        Donation saved = byId(donation.getId());
        sendDueOffers(now);
        return saved;
    }

    public void cancel(long sellerId, long donationId) {
        Donation d = own(sellerId, donationId);
        close(d, DonationStatus.CANCELLED);
        mailer.cancelled(d);
    }

    /** The partner is at the counter: the code proves it, and the food is handed over. */
    public Donation confirmCollected(long sellerId, long donationId, String code) {
        Donation d = own(sellerId, donationId);
        if (d.getStatus() != DonationStatus.ACCEPTED) {
            throw new BusinessException("error.donationClosed");
        }
        if (!d.matchesCode(code == null ? "" : code.replaceAll("\\s", ""))) {
            throw new BusinessException("error.donationCode");
        }
        move(d, DonationStatus.COLLECTED);
        return d;
    }

    private Donation own(long sellerId, long donationId) {
        long shopId = shopService.shopOf(sellerId).getId();
        return donations.findById(donationId).filter(d -> d.getShopId() == shopId).orElseThrow(NotFoundException::new);
    }

    // ---- Partner (from the signed link in the e-mail) ------------------------------------------------------------

    public Donation byId(long donationId) {
        return donations.findById(donationId).orElseThrow(NotFoundException::new);
    }

    /** The first organisation to accept gets the items; for the others the offer is closed from then on. */
    public Donation accept(long offerId) {
        Donation d = answerable(offerId);
        Ngo ngo = offerOf(d, offerId).ngo();
        Instant now = clock.instant();
        tx.run(() -> {
            if (!donations.acceptBy(d.getId(), ngo.id(), now) || !donations.answer(offerId, Donation.Answer.ACCEPTED, now)) {
                throw new BusinessException("error.donationClosed");
            }
        });
        d.setStatus(DonationStatus.ACCEPTED);
        d.setNgo(ngo);
        tell(d, "notify.donationAccepted", d.getNgo().name(), d.getQuantity(), d.getTitle(),
                TimeUtil.formatDateTime(d.getCollectBy()));
        mailer.accepted(d);
        return d;
    }

    /** Only when everyone who was asked has declined do the items go back on sale. */
    public Donation decline(long offerId) {
        Donation d = answerable(offerId);
        tx.run(() -> {
            if (!donations.answer(offerId, Donation.Answer.DECLINED, clock.instant())) {
                throw new BusinessException("error.donationClosed");
            }
            if (donations.countWaiting(d.getId()) == 0) {
                close(d, DonationStatus.DECLINED);
            } else {
                donations.openAll(d.getId(), clock.instant());
            }
        });
        if (d.getStatus() == DonationStatus.DECLINED) {
            tell(d, "notify.donationDeclined", d.getPartnerNames(), d.getQuantity(), d.getTitle());
        } else if (d.getOffers().get(0).id() == offerId) {
            tell(d, "notify.donationNext", offerOf(d, offerId).ngo().name(), d.getQuantity(), d.getTitle());
        }
        sendDueOffers(clock.instant());
        return d;
    }

    public Donation byOffer(long offerId) {
        return donations.findByOffer(offerId).orElseThrow(NotFoundException::new);
    }

    public static Donation.Offer offerOf(Donation d, long offerId) {
        return d.getOffers().stream().filter(o -> o.id() == offerId).findFirst().orElseThrow(NotFoundException::new);
    }

    private Donation answerable(long offerId) {
        Donation d = byOffer(offerId);
        if (!d.isAnswerableAt(clock.instant()) || !offerOf(d, offerId).isOpenAt(clock.instant())) {
            throw new BusinessException("error.donationClosed");
        }
        return d;
    }

    // ---- Background job --------------------------------------------------------------------------------------------

    /** At most once a minute: unanswered offers and uncollected donations go back on sale. */
    public void runIfDue() {
        Instant now = clock.instant();
        if (lastRun != null && !now.isBefore(lastRun) && now.isBefore(lastRun.plusSeconds(60))) {
            return;
        }
        lastRun = now;
        sendDueOffers(now);
        for (Donation d : donations.findOverdue(now, now.minus(GRACE))) {
            try {
                boolean accepted = d.getStatus() == DonationStatus.ACCEPTED;
                close(d, accepted ? DonationStatus.MISSED : DonationStatus.EXPIRED);
                tell(d, accepted ? "notify.donationMissed" : "notify.donationExpired",
                        d.getPartnerNames(), d.getQuantity(), d.getTitle());
            } catch (BusinessException e) {
                LOG.log(Level.FINE, "Donation " + d.getId() + " was already closed", e);
            }
        }
    }

    /** E-mails every organisation whose turn has come, once. */
    private void sendDueOffers(Instant now) {
        for (long offerId : donations.findDueOffers(now)) {
            if (donations.markSent(offerId)) {
                Donation d = byOffer(offerId);
                mailer.offered(d, offerOf(d, offerId));
            }
        }
    }

    // ---- Admin -----------------------------------------------------------------------------------------------------

    public List<Ngo> ngos() {
        return donations.findNgos();
    }

    public Ngo ngo(long id) {
        return donations.findNgo(id).orElseThrow(NotFoundException::new);
    }

    public List<Donation> recent() {
        return donations.findRecent(50);
    }

    public DonationRepository.Totals totals() {
        return donations.totals();
    }

    public List<Zone> zones() {
        return shopService.zones();
    }

    /** Adds a partner ({@code id} 0) or saves changes to one. */
    public void saveNgo(long adminId, long id, Map<String, String> form) {
        boolean active = id == 0 || ngo(id).active();
        FormValidator v = new FormValidator();
        String name = v.required("name", form.get("name"), 120);
        NgoKind kind = v.enumValue("kind", NgoKind.class, form.get("kind"));
        String about = v.required("about", form.get("about"), 200);
        String address = v.required("address", form.get("address"), 255);
        String contact = v.required("contact", form.get("contact"), 100);
        String email = v.email("email", form.get("email"));
        String mobile = v.mobile("mobile", form.get("mobile"));
        String lang = "en".equals(form.get("lang")) ? "en" : "bn";
        String zone = form.get("zoneId") == null ? "" : form.get("zoneId").trim();
        long zoneId = zones().stream().map(Zone::getId).filter(z -> String.valueOf(z).equals(zone)).findFirst().orElse(0L);
        if (zoneId == 0) {
            v.reject("zoneId", "validation.choice");
        }
        if (!v.hasErrors() && donations.ngoEmailTaken(email, id)) {
            v.reject("email", "validation.ngoEmailTaken");
        }
        v.throwIfInvalid();
        Ngo ngo = new Ngo(id, name, kind, about, address, contact, email, mobile, zoneId, null, null, lang, active, "1".equals(form.get("demo")));
        tx.run(() -> {
            long saved = id;
            if (id == 0) {
                saved = donations.insertNgo(ngo, clock.instant());
            } else {
                donations.updateNgo(ngo);
            }
            audit.insert(adminId, id == 0 ? "NGO_ADD" : "NGO_EDIT", "NGO", saved, name, clock.instant());
        });
    }

    public void setNgoActive(long adminId, long id, boolean active) {
        Ngo ngo = ngo(id);
        tx.run(() -> {
            donations.setNgoActive(id, active);
            audit.insert(adminId, active ? "NGO_ENABLE" : "NGO_DISABLE", "NGO", id, ngo.name(), clock.instant());
        });
    }

    // ---- Shared ----------------------------------------------------------------------------------------------------

    /** Ends a donation without a collection and returns the food to the listing: both happen, or neither. */
    private void close(Donation d, DonationStatus next) {
        tx.run(() -> {
            move(d, next);
            stock.release(d);
        });
    }

    private void move(Donation d, DonationStatus next) {
        DonationStatus before = d.getStatus();
        if (!before.canTransitionTo(next) || !donations.move(d.getId(), before, next, clock.instant())) {
            throw new BusinessException("error.donationClosed"); // answered, cancelled or expired a moment ago
        }
        d.setStatus(next);
    }

    private void tell(Donation d, String key, Object... args) {
        // When nobody took it, the notification opens the form to ask another organisation.
        String link = d.isUntaken() ? "/seller/donate?listing=" + d.getListingId() : SELLER_PAGE;
        try {
            notifier.send(d.getShop().getSellerId(), key, link, args);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Donation " + d.getId() + ": the seller was not notified", e);
        }
    }
}
