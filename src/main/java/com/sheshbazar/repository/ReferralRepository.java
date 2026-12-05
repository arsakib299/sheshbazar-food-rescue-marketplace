package com.sheshbazar.repository;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/** Invite codes, who invited whom, rewards given and the commission-free months they earned. */
public interface ReferralRepository {

    /** The person behind an invite code: id, role, and a name to greet with (shop name for a seller). */
    record Referrer(long userId, String role, String displayName) {
        public boolean isSeller() {
            return "SELLER".equals(role);
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean getSeller() {
            return isSeller();
        }
    }

    /** One invited account, for the admin list. */
    record Invite(long userId, String name, String role, Instant joinedAt, String referrerName, boolean rewarded) {
        public String getName() {
            return name;
        }

        public String getRole() {
            return role;
        }

        public Instant getJoinedAt() {
            return joinedAt;
        }

        public String getReferrerName() {
            return referrerName;
        }

        public boolean isRewarded() {
            return rewarded;
        }
    }

    Optional<String> codeOf(long userId);

    /** Sets the user's code only if it has none yet; false when the code is taken or one was already set. */
    boolean assignCode(long userId, String code);

    Optional<Referrer> referrerByCode(String code);

    /** Records who invited a new account (only if not recorded yet). */
    void setReferredBy(long userId, long referrerId);

    Optional<Long> referredBy(long userId);

    long countInvited(long referrerId);

    /** Invited accounts that have collected (customer) or handed over (shop) at least one order. */
    long countActive(long referrerId);

    /** Records the reward for an invited account; false when it was already given. */
    boolean insertReward(long referredUserId, long referrerUserId, Instant at);

    boolean isWaived(long shopId, YearMonth period);

    /** Adds a commission-free month; false when the shop already had that month free. */
    boolean insertWaiver(long shopId, YearMonth period, long referredUserId, Instant at);

    /** The shop's commission-free months from the given month on, oldest first. */
    List<YearMonth> waiversFrom(long shopId, YearMonth from);

    List<Invite> recentInvites(int limit);
}
