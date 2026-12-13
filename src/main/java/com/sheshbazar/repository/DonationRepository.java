package com.sheshbazar.repository;

import com.sheshbazar.model.Donation;
import com.sheshbazar.model.DonationStatus;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Ngo;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Partner organisations and the food offered to them. */
public interface DonationRepository {

    /** Saves the donation and one offer for each organisation that was asked. */
    long insert(Donation donation);

    Optional<Donation> findById(long id);

    Optional<Donation> findByOffer(long offerId);

    List<Donation> findByShop(long shopId);

    List<Donation> findRecent(int limit);

    /** Offers nobody answered in time, and accepted donations nobody collected in time. */
    List<Donation> findOverdue(Instant respondBy, Instant collectBy);

    long countOpen(long shopId);

    /** Atomic: changes the status only if it is still {@code from}; false when someone else was faster. */
    boolean move(long id, DonationStatus from, DonationStatus to, Instant at);

    /** Atomic: the first organisation to accept gets the donation; false when it is no longer open. */
    boolean acceptBy(long id, long ngoId, Instant at);

    /** Records an organisation's answer; false when it had already answered. */
    boolean answer(long offerId, Donation.Answer answer, Instant at);

    long countWaiting(long donationId);

    /** Asks everyone who is still waiting for their turn now. */
    void openAll(long donationId, Instant now);

    /** Offers whose turn has come and whose e-mail has not been sent, for donations nobody has accepted yet. */
    List<Long> findDueOffers(Instant now);

    /** Atomic: true for exactly one caller, so an offer e-mail is never sent twice. */
    boolean markSent(long offerId);

    /** How many donations each organisation has collected. */
    java.util.Map<Long, Long> collectedByNgo();

    Totals totals();

    List<Ngo> findNgos();

    Optional<Ngo> findNgo(long id);

    boolean ngoEmailTaken(String email, long exceptId);

    long insertNgo(Ngo ngo, Instant at);

    void updateNgo(Ngo ngo);

    void setNgoActive(long id, boolean active);

    /** Collected donations: how many, how many items, and their regular value. */
    record Totals(long donations, long items, Money value) {
        public long getDonations() {
            return donations;
        }

        public long getItems() {
            return items;
        }

        public Money getValue() {
            return value;
        }
    }
}
