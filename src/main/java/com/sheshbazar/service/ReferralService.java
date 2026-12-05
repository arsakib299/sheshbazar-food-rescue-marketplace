package com.sheshbazar.service;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.Shop;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.ReferralRepository;
import com.sheshbazar.repository.ReferralRepository.Invite;
import com.sheshbazar.repository.ReferralRepository.Referrer;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.TimeUtil;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Invite a friend. Every customer and seller has a personal link (/r/CODE). A new account opened from it remembers
 * who invited it. When a shop invited by another shop completes its first pickup, both shops get a commission-free
 * month: the first coming month (from next month on) that is not free already, so a reward never changes orders
 * already completed. Customers' invites are counted but not rewarded (there is no online payment to pay a reward).
 * A reward is given once per invited account, only after a real pickup handed over with the customer's code.
 */
public class ReferralService {
    private static final Logger LOG = Logger.getLogger(ReferralService.class.getName());
    /** No 0/O, 1/I/L: easy to read aloud and type. */
    private static final char[] ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();
    static final int CODE_LENGTH = 7;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ReferralRepository referrals;
    private final ShopService shopService;
    private final AuditLogRepository audit;
    private final Notifier notifier;
    private final Clock clock;

    public ReferralService(ReferralRepository referrals, ShopService shopService, AuditLogRepository audit,
                           Notifier notifier, Clock clock) {
        this.referrals = referrals;
        this.shopService = shopService;
        this.audit = audit;
        this.notifier = notifier;
        this.clock = clock;
    }

    /** The user's invite code, created on first use. */
    public String codeFor(long userId) {
        Optional<String> existing = referrals.codeOf(userId);
        if (existing.isPresent()) {
            return existing.get();
        }
        for (int attempt = 0; attempt < 10; attempt++) {
            if (referrals.assignCode(userId, newCode())) {
                return referrals.codeOf(userId).orElseThrow();
            }
            Optional<String> raced = referrals.codeOf(userId);
            if (raced.isPresent()) {
                return raced.get();
            }
        }
        throw new IllegalStateException("Could not create an invite code");
    }

    static String newCode() {
        char[] c = new char[CODE_LENGTH];
        for (int i = 0; i < c.length; i++) {
            c[i] = ALPHABET[RANDOM.nextInt(ALPHABET.length)];
        }
        return new String(c);
    }

    /** A code as typed or linked (case and spaces ignored), or null when it cannot be a code. */
    public static String normalize(String code) {
        if (code == null) {
            return null;
        }
        String c = code.replaceAll("[\\s-]", "").toUpperCase(java.util.Locale.ROOT);
        if (c.length() != CODE_LENGTH) {
            return null;
        }
        for (char ch : c.toCharArray()) {
            if (new String(ALPHABET).indexOf(ch) < 0) {
                return null;
            }
        }
        return c;
    }

    public Optional<Referrer> referrer(String code) {
        String c = normalize(code);
        return c == null ? Optional.empty() : referrals.referrerByCode(c);
    }

    /** Called right after an account is opened from an invite link. Never fails the sign-up. */
    public void recordSignup(long newUserId, String code) {
        try {
            referrer(code).filter(r -> r.userId() != newUserId)
                    .ifPresent(r -> referrals.setReferredBy(newUserId, r.userId()));
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Invite for user " + newUserId + " was not recorded", e);
        }
    }

    /** True when orders the shop completes at this moment are commission-free (a reward month). */
    public boolean commissionFree(long shopId, Instant at) {
        return referrals.isWaived(shopId, month(at));
    }

    /**
     * After a shop hands over an order: if it was invited by another shop and has not earned the reward yet, both
     * shops get a commission-free month. Never fails the pickup; errors are logged.
     */
    public void afterPickup(long sellerId) {
        try {
            Optional<Long> referrerId = referrals.referredBy(sellerId);
            if (referrerId.isEmpty()) {
                return;
            }
            Seller invitedShop = shopService.seller(sellerId);
            Seller referrer;
            try {
                referrer = shopService.seller(referrerId.get());
            } catch (NotFoundException e) {
                return; // invited by a customer: counted, no shop reward
            }
            if (!invitedShop.canPublish() || !referrer.canPublish()) {
                return;
            }
            Instant now = clock.instant();
            if (!referrals.insertReward(sellerId, referrer.getId(), now)) {
                return; // already rewarded
            }
            YearMonth forInvited = grant(invitedShop.getShop(), sellerId, now);
            YearMonth forReferrer = grant(referrer.getShop(), sellerId, now);
            audit.insert(referrer.getId(), "REFERRAL_REWARD", "SHOP", invitedShop.getShop().getId(),
                    invitedShop.getShop().getName() + " (invited by " + referrer.getShop().getName() + "): "
                            + forInvited + " / " + forReferrer, now);
            notifier.send(sellerId, "notify.referralInvited", "/seller/earnings", referrer.getShop().getName(), forInvited.toString());
            notifier.send(referrer.getId(), "notify.referralReferrer", "/seller/earnings", invitedShop.getShop().getName(), forReferrer.toString());
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Invite reward check for seller " + sellerId + " failed", e);
        }
    }

    /** Gives the shop its first free month from next month on and returns it. */
    private YearMonth grant(Shop shop, long referredUserId, Instant now) {
        YearMonth m = month(now).plusMonths(1);
        while (!referrals.insertWaiver(shop.getId(), m, referredUserId, now)) {
            m = m.plusMonths(1);
        }
        return m;
    }

    private static YearMonth month(Instant at) {
        return YearMonth.from(at.atZone(TimeUtil.DHAKA));
    }

    /** What the invite card shows: link code, people who joined, how many are active, and free months ahead. */
    public InviteSummary summary(long userId, Long shopIdOrNull) {
        List<YearMonth> free = shopIdOrNull == null ? List.of() : referrals.waiversFrom(shopIdOrNull, month(clock.instant()));
        return new InviteSummary(codeFor(userId), referrals.countInvited(userId), referrals.countActive(userId), free,
                !free.isEmpty() && free.get(0).equals(month(clock.instant())));
    }

    public List<Invite> recentInvites() {
        return referrals.recentInvites(100);
    }

    public record InviteSummary(String code, long invited, long active, List<YearMonth> freeMonths, boolean freeNow) {
        public String getCode() {
            return code;
        }

        public long getInvited() {
            return invited;
        }

        public long getActive() {
            return active;
        }

        public List<YearMonth> getFreeMonths() {
            return freeMonths;
        }

        public boolean isFreeNow() {
            return freeNow;
        }
    }
}
