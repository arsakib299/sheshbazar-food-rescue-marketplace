package com.sheshbazar.model;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Unsold items a shop offers to partner organisations, free of charge: first to the seller's choice, then to others. */
public class Donation {
    /** How long the partners have to answer. The items cannot be sold meanwhile, so it is short. */
    public static final Duration ANSWER_WITHIN = Duration.ofMinutes(60);
    /** The seller's first choice is the only one asked for this long (less when there is little time). */
    public static final Duration FIRST_CHOICE_ALONE = Duration.ofMinutes(20);
    /** Whoever accepts always has at least this long to travel to the shop. */
    private static final Duration ANSWER_MARGIN = Duration.ofMinutes(30);

    private long id;
    private long shopId;
    private long listingId;
    private Long batchId;
    private Ngo ngo; // the organisation that accepted; null until one does
    private List<Offer> offers = List.of();
    private String title;
    private int quantity;
    private Money unitValue;
    private String note;
    private String lang = "bn";
    private boolean food = true;
    private DonationStatus status = DonationStatus.OFFERED;
    private String pickupCode;
    private Instant respondBy;
    private Instant collectBy;
    private Instant createdAt;
    // Read-only details joined for the pages and e-mails.
    private Shop shop;
    private String sellerMobile;
    private Instant expiryAt;
    private DietaryTags dietaryTags = DietaryTags.NONE;

    public static Donation offer(Listing listing, List<Ngo> asked, int quantity, String note, String code,
                                 Instant collectBy, Instant now) {
        Donation d = new Donation();
        d.shopId = listing.getShopId();
        d.listingId = listing.getId();
        d.title = listing.getTitle();
        d.quantity = quantity;
        d.unitValue = listing.getOriginalPrice();
        d.note = note;
        d.pickupCode = code;
        d.collectBy = collectBy;
        Instant usual = now.plus(ANSWER_WITHIN);
        Instant latest = collectBy.minus(ANSWER_MARGIN);
        d.respondBy = usual.isBefore(latest) ? usual : latest;
        d.createdAt = now;
        // The first choice has the offer to itself for a while; then the others may accept too.
        Duration alone = Duration.between(now, d.respondBy).dividedBy(2);
        Instant others = now.plus(alone.compareTo(FIRST_CHOICE_ALONE) < 0 ? alone : FIRST_CHOICE_ALONE);
        List<Offer> offers = new ArrayList<>();
        for (Ngo n : asked) {
            offers.add(new Offer(0, n, Answer.WAITING, offers.isEmpty() ? now : others, false));
        }
        d.offers = List.copyOf(offers);
        d.dietaryTags = listing.getDietaryTags();
        if (listing instanceof SingleItemListing single) {
            d.batchId = single.getBatch().getId();
            d.expiryAt = single.getBatch().getExpiryAt();
        }
        return d;
    }

    public enum Answer {
        WAITING, ACCEPTED, DECLINED
    }

    /** One organisation that was asked, and what it said. */
    public record Offer(long id, Ngo ngo, Answer answer, Instant opensAt, boolean sent) {
        public long getId() {
            return id;
        }

        public Ngo getNgo() {
            return ngo;
        }

        public Answer getAnswer() {
            return answer;
        }

        public Instant getOpensAt() {
            return opensAt;
        }

        public boolean isWaiting() {
            return answer == Answer.WAITING;
        }

        /** True when this organisation has been asked and has not answered yet. */
        public boolean isOpenAt(Instant now) {
            return isWaiting() && !now.isBefore(opensAt);
        }
    }

    /** The organisation that accepted or, before that, everyone who was asked. */
    public String getPartnerNames() {
        return ngo != null ? ngo.name() : offers.stream().map(o -> o.ngo().name()).collect(Collectors.joining(", "));
    }

    /** Nobody took it: the seller may want to ask another organisation. */
    public boolean isUntaken() {
        return status == DonationStatus.DECLINED || status == DonationStatus.EXPIRED || status == DonationStatus.MISSED;
    }

    public boolean isDemo() {
        return offers.stream().anyMatch(o -> o.ngo().isDemo());
    }

    public List<Offer> getOffers() {
        return offers;
    }

    public void setOffers(List<Offer> offers) {
        this.offers = List.copyOf(offers);
    }

    /** True while a partner can still accept or decline. */
    public boolean isAnswerableAt(Instant now) {
        return status == DonationStatus.OFFERED && now.isBefore(respondBy);
    }

    public boolean matchesCode(String code) {
        return pickupCode != null && pickupCode.equals(code);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getShopId() {
        return shopId;
    }

    public void setShopId(long shopId) {
        this.shopId = shopId;
    }

    public long getListingId() {
        return listingId;
    }

    public void setListingId(long listingId) {
        this.listingId = listingId;
    }

    public Long getBatchId() {
        return batchId;
    }

    public void setBatchId(Long batchId) {
        this.batchId = batchId;
    }

    public Ngo getNgo() {
        return ngo;
    }

    public void setNgo(Ngo ngo) {
        this.ngo = ngo;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public Money getUnitValue() {
        return unitValue;
    }

    public void setUnitValue(Money unitValue) {
        this.unitValue = unitValue;
    }

    /** "bn" or "en": the language of the e-mails, the WhatsApp message and the organisation's page. */
    public String getLang() {
        return lang;
    }

    public void setLang(String lang) {
        this.lang = "en".equals(lang) ? "en" : "bn";
    }

    public boolean isFood() {
        return food;
    }

    public void setFood(boolean food) {
        this.food = food;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public DonationStatus getStatus() {
        return status;
    }

    public void setStatus(DonationStatus status) {
        this.status = status;
    }

    public String getPickupCode() {
        return pickupCode;
    }

    public void setPickupCode(String pickupCode) {
        this.pickupCode = pickupCode;
    }

    public Instant getRespondBy() {
        return respondBy;
    }

    public void setRespondBy(Instant respondBy) {
        this.respondBy = respondBy;
    }

    public Instant getCollectBy() {
        return collectBy;
    }

    public void setCollectBy(Instant collectBy) {
        this.collectBy = collectBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Shop getShop() {
        return shop;
    }

    public void setShop(Shop shop) {
        this.shop = shop;
    }

    public String getSellerMobile() {
        return sellerMobile;
    }

    public void setSellerMobile(String sellerMobile) {
        this.sellerMobile = sellerMobile;
    }

    public Instant getExpiryAt() {
        return expiryAt;
    }

    public void setExpiryAt(Instant expiryAt) {
        this.expiryAt = expiryAt;
    }

    public DietaryTags getDietaryTags() {
        return dietaryTags;
    }

    public void setDietaryTags(DietaryTags dietaryTags) {
        this.dietaryTags = dietaryTags;
    }
}
