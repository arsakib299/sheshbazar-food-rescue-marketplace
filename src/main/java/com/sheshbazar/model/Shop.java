package com.sheshbazar.model;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;

/** A seller's physical shop where customers pick up their orders. */
public class Shop {
    private long id;
    private long sellerId;
    private String name;
    private ShopCategory category;
    private String address;
    private String division;
    private String district;
    private String area;
    private long zoneId;
    private String zoneName;
    private GeoPoint location;
    private Instant createdAt;
    /** Read-only view field: whether the owning seller is verified. */
    private boolean verified;
    /** A demo shop (its seller uses a reserved .test address): for trying the site; no real food is handed over. */
    private boolean demo;
    private LocalTime opensAt;
    private LocalTime closesAt;
    /** Last-change time (epoch ms) of the logo / cover photo, 0 when there is none. Used as a cache-busting key. */
    private long logoVersion;
    private long coverVersion;
    /** View fields: average customer rating (0 when none) and the number of reviews. */
    private double ratingAverage;
    private int ratingCount;

    private static final ZoneId DHAKA = ZoneId.of("Asia/Dhaka");

    public boolean hasHours() {
        return opensAt != null && closesAt != null;
    }

    /**
     * Whether the shop is open at the given instant (Bangladesh time). Supports hours that cross midnight,
     * e.g. 18:00-02:00. Returns null when no hours are set.
     */
    public Boolean isOpenAt(Instant now) {
        if (!hasHours()) {
            return null;
        }
        LocalTime t = now.atZone(DHAKA).toLocalTime();
        return opensAt.isBefore(closesAt)
                ? !t.isBefore(opensAt) && t.isBefore(closesAt)
                : !t.isBefore(opensAt) || t.isBefore(closesAt);
    }

    public boolean isOvernight() {
        return hasHours() && closesAt.isBefore(opensAt);
    }

    public LocalTime getOpensAt() {
        return opensAt;
    }

    public void setOpensAt(LocalTime opensAt) {
        this.opensAt = opensAt;
    }

    public LocalTime getClosesAt() {
        return closesAt;
    }

    public void setClosesAt(LocalTime closesAt) {
        this.closesAt = closesAt;
    }

    public boolean isHasLogo() {
        return logoVersion > 0;
    }

    public boolean isHasCover() {
        return coverVersion > 0;
    }

    public long getLogoVersion() {
        return logoVersion;
    }

    public void setLogoVersion(long logoVersion) {
        this.logoVersion = logoVersion;
    }

    public long getCoverVersion() {
        return coverVersion;
    }

    public void setCoverVersion(long coverVersion) {
        this.coverVersion = coverVersion;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getSellerId() {
        return sellerId;
    }

    public void setSellerId(long sellerId) {
        this.sellerId = sellerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ShopCategory getCategory() {
        return category;
    }

    public void setCategory(ShopCategory category) {
        this.category = category;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getDivision() {
        return division;
    }

    public void setDivision(String division) {
        this.division = division;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public long getZoneId() {
        return zoneId;
    }

    public void setZoneId(long zoneId) {
        this.zoneId = zoneId;
    }

    public String getZoneName() {
        return zoneName;
    }

    public void setZoneName(String zoneName) {
        this.zoneName = zoneName;
    }

    public GeoPoint getLocation() {
        return location;
    }

    public void setLocation(GeoPoint location) {
        this.location = location;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public void setRating(double average, int count) {
        this.ratingAverage = average;
        this.ratingCount = count;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    /** Average rating rounded to one decimal, e.g. "4.6" (empty when there are no reviews). */
    public String getRatingText() {
        return ratingCount == 0 ? "" : String.format(java.util.Locale.ROOT, "%.1f", ratingAverage);
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }
}
