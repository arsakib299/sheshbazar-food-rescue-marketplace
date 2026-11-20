package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.Report;
import com.sheshbazar.model.ReportReason;
import com.sheshbazar.model.ReportStatus;
import com.sheshbazar.policy.ReportPausePolicy;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.ReportRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.service.notification.Notifier;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Customer reports about wrong expiry or unsafe food. After the configured number of reports (3) a listing
 * pauses automatically and lands in the admin moderation queue.
 */
public class ReportService {
    /** Admin moderation outcomes. */
    public enum Resolution { RESUME, REMOVE, DISMISS, PAUSE }

    private final ListingRepository listings;
    private final ReportRepository reports;
    private final UserRepository users;
    private final AuditLogRepository audit;
    private final SettingsService settings;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;

    public ReportService(ListingRepository listings, ReportRepository reports, UserRepository users,
                         AuditLogRepository audit, SettingsService settings, Notifier notifier,
                         TransactionManager tx, Clock clock) {
        this.listings = listings;
        this.reports = reports;
        this.users = users;
        this.audit = audit;
        this.settings = settings;
        this.notifier = notifier;
        this.tx = tx;
        this.clock = clock;
    }

    /** Files a report; returns true if this report paused the listing. */
    public boolean report(long customerId, long listingId, ReportReason reason, String details) {
        if (reason == null) {
            throw new BusinessException("validation.choice");
        }
        String cleanDetails = details == null || details.isBlank() ? null : details.trim();
        if (cleanDetails != null && cleanDetails.length() > 500) {
            cleanDetails = cleanDetails.substring(0, 500);
        }
        Report r = new Report();
        r.setListingId(listingId);
        r.setCustomerId(customerId);
        r.setReason(reason);
        r.setDetails(cleanDetails);
        r.setCreatedAt(clock.instant());
        return tx.inTransaction(() -> {
            Listing listing = listings.findById(listingId).orElseThrow(NotFoundException::new);
            if (!reports.insertIfAbsent(r)) {
                throw new BusinessException("error.alreadyReported");
            }
            int count = listings.incrementReportCount(listingId);
            boolean pause = new ReportPausePolicy(settings.reportThreshold()).shouldPause(count)
                    && listing.getStatus() == ListingStatus.ACTIVE;
            if (pause) {
                listing.changeStatus(ListingStatus.PAUSED);
                listings.updateStatus(listingId, ListingStatus.PAUSED);
                notifier.send(listing.getShop().getSellerId(), "notify.listingAutoPaused", "/seller/listing?id=" + listingId,
                        listing.getTitle(), count);
                for (Long adminId : users.findAdminIds()) {
                    notifier.send(adminId, "notify.moderationNeeded", "/admin/listings", listing.getTitle(), count);
                }
            }
            return pause;
        });
    }

    /** Paused or reported listings with their open reports. */
    public Map<Listing, List<Report>> moderationQueue() {
        Map<Listing, List<Report>> queue = new LinkedHashMap<>();
        for (Listing l : listings.findModerationQueue()) {
            queue.put(l, reports.findOpenByListing(l.getId()));
        }
        return queue;
    }

    public void resolve(long adminId, long listingId, Resolution resolution, String note) {
        tx.run(() -> {
            Listing listing = listings.findById(listingId).orElseThrow(NotFoundException::new);
            Instant now = clock.instant();
            switch (resolution) {
                case RESUME, DISMISS -> {
                    if (listing.getStatus() == ListingStatus.PAUSED) {
                        listing.changeStatus(ListingStatus.ACTIVE);
                        listings.updateStatus(listingId, ListingStatus.ACTIVE);
                    }
                    reports.closeAllForListing(listingId,
                            resolution == Resolution.RESUME ? ReportStatus.RESOLVED : ReportStatus.DISMISSED);
                    listings.resetReportCount(listingId);
                }
                case REMOVE -> {
                    listing.changeStatus(ListingStatus.REMOVED);
                    listings.updateStatus(listingId, ListingStatus.REMOVED);
                    reports.closeAllForListing(listingId, ReportStatus.RESOLVED);
                }
                case PAUSE -> {
                    listing.changeStatus(ListingStatus.PAUSED);
                    listings.updateStatus(listingId, ListingStatus.PAUSED);
                }
                default -> throw new IllegalStateException();
            }
            String reason = note == null || note.isBlank() ? null : note.trim();
            audit.insert(adminId, "LISTING_" + resolution.name(), "LISTING", listingId, reason, now);
            notifier.send(listing.getShop().getSellerId(), "notify.listing." + resolution.name(),
                    "/seller/listing?id=" + listingId, listing.getTitle());
        });
    }
}
