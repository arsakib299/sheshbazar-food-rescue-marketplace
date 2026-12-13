package com.sheshbazar.service;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.IssueStatus;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderIssue;
import com.sheshbazar.model.OrderStatus;
import com.sheshbazar.model.TrustScore;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.IssueRepository;
import com.sheshbazar.service.notification.EmailSender;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.FormValidator;
import com.sheshbazar.util.ImageProcessor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * "Something was wrong with my order." The shop gets the first chance to put it right; only when that fails does the
 * admin decide. A case the shop solves never hurts its {@link TrustScore}; one decided against it does.
 */
public class IssueService {
    private static final Logger LOG = Logger.getLogger(IssueService.class.getName());
    /** Problems with fresh items show quickly; later reports cannot be judged fairly. */
    public static final Duration REPORT_WITHIN = Duration.ofHours(48);
    static final Duration TRUST_PERIOD = Duration.ofDays(180);
    private static final int MAX_TEXT = 500;

    private final IssueRepository issues;
    private final OrderService orders;
    private final ShopService shopService;
    private final AuditLogRepository audit;
    private final Notifier notifier;
    private final EmailSender email;
    private final String siteUrl;
    private final Clock clock;
    private Instant lastRun;

    public IssueService(IssueRepository issues, OrderService orders, ShopService shopService, AuditLogRepository audit,
                        Notifier notifier, EmailSender email, String siteUrl, Clock clock) {
        this.issues = issues;
        this.orders = orders;
        this.shopService = shopService;
        this.audit = audit;
        this.notifier = notifier;
        this.email = email;
        this.siteUrl = siteUrl;
        this.clock = clock;
    }

    // ---- Trust score -------------------------------------------------------------------------------------------------

    public TrustScore trust(long shopId) {
        return issues.trust(shopId, clock.instant().minus(TRUST_PERIOD));
    }

    // ---- Customer ----------------------------------------------------------------------------------------------------

    public Optional<OrderIssue> ofOrder(long orderId) {
        return issues.findByOrder(orderId);
    }

    public boolean canReport(Order order) {
        return eligible(order, clock.instant()) && issues.findByOrder(order.getId()).isEmpty();
    }

    static boolean eligible(Order order, Instant now) {
        return order.getStatus() == OrderStatus.COMPLETED && order.getCompletedAt() != null
                && !now.isAfter(order.getCompletedAt().plus(REPORT_WITHIN));
    }

    public void report(long customerId, long orderId, Map<String, String> form, byte[] photo) {
        Order order = orders.ownOrder(customerId, orderId);
        Instant now = clock.instant();
        if (!eligible(order, now)) {
            throw new BusinessException("issue.tooLate");
        }
        if (issues.findByOrder(orderId).isPresent()) {
            throw new BusinessException("issue.already");
        }
        FormValidator v = new FormValidator();
        OrderIssue.Kind kind = v.enumValue("kind", OrderIssue.Kind.class, form.get("kind"));
        String details = v.required("details", form.get("details"), MAX_TEXT);
        v.throwIfInvalid();
        IssueRepository.Photo picture = null;
        if (photo != null) {
            ImageProcessor.Result r = ImageProcessor.process(photo, ImageProcessor.PRODUCT);
            picture = new IssueRepository.Photo(r.data(), r.contentType());
        }
        issues.insert(orderId, order.getShopId(), customerId, kind, details, picture, now);
        long sellerId = shopService.shopById(order.getShopId()).getSellerId();
        tell(sellerId, "notify.issueNew", "/seller/issues", orderId);
        mailSeller(sellerId, orderId);
    }

    /** The customer is happy: closed, and nothing counts against the shop. */
    public void solved(long customerId, long issueId) {
        OrderIssue i = own(customerId, issueId);
        move(i, IssueStatus.RESOLVED, null);
        tell(i.sellerId(), "notify.issueSolved", "/seller/issues", i.orderId());
    }

    /** The shop's answer did not help: the admin decides. */
    public void escalate(long customerId, long issueId) {
        OrderIssue i = own(customerId, issueId);
        if (i.status() != IssueStatus.ANSWERED) {
            throw new BusinessException("issue.closed"); // the shop always gets its 24 hours first
        }
        move(i, IssueStatus.ESCALATED, null);
        tell(i.sellerId(), "notify.issueEscalated", "/seller/issues", i.orderId());
    }

    private OrderIssue own(long customerId, long issueId) {
        return issues.findById(issueId).filter(i -> i.customerId() == customerId).orElseThrow(NotFoundException::new);
    }

    // ---- Seller ------------------------------------------------------------------------------------------------------

    public List<OrderIssue> forSeller(long sellerId) {
        return issues.findByShop(shopService.shopOf(sellerId).getId());
    }

    public long waitingForSeller(long sellerId) {
        return issues.countOpenByShop(shopService.shopOf(sellerId).getId());
    }

    public void answer(long sellerId, long issueId, Map<String, String> form) {
        OrderIssue i = issues.findById(issueId).filter(x -> x.sellerId() == sellerId).orElseThrow(NotFoundException::new);
        FormValidator v = new FormValidator();
        OrderIssue.Offer offer = v.enumValue("offer", OrderIssue.Offer.class, form.get("offer"));
        String reply = v.required("reply", form.get("reply"), MAX_TEXT);
        v.throwIfInvalid();
        if (!issues.answer(issueId, offer, reply, clock.instant())) {
            throw new BusinessException("issue.closed");
        }
        tell(i.customerId(), "notify.issueAnswered", "/customer/order?id=" + i.orderId() + "#issue", i.shopName(), i.orderId());
    }

    // ---- Admin -------------------------------------------------------------------------------------------------------

    public List<OrderIssue> forAdmin() {
        return issues.findForAdmin();
    }

    public long waitingForAdmin() {
        return issues.countByStatus(IssueStatus.ESCALATED);
    }

    /** {@code upheld}: the customer was right. The note is required and shown to both sides. */
    public void decide(long adminId, long issueId, boolean upheld, String note) {
        OrderIssue i = issues.findById(issueId).orElseThrow(NotFoundException::new);
        String text = note == null ? "" : note.trim();
        if (text.isEmpty() || text.length() > MAX_TEXT) {
            throw ValidationException.of("note", text.isEmpty() ? "validation.reasonRequired" : "validation.tooLong");
        }
        if (i.status() != IssueStatus.ESCALATED) {
            throw new BusinessException("issue.closed");
        }
        move(i, upheld ? IssueStatus.UPHELD : IssueStatus.DISMISSED, text);
        audit.insert(adminId, upheld ? "ISSUE_UPHELD" : "ISSUE_DISMISSED", "ORDER", i.orderId(), text, clock.instant());
        tell(i.customerId(), "notify.issueDecided", "/customer/order?id=" + i.orderId() + "#issue", i.orderId());
        tell(i.sellerId(), "notify.issueDecided", "/seller/issues", i.orderId());
    }

    public Optional<IssueRepository.Photo> photo(long issueId, long userId, boolean admin) {
        return issues.findById(issueId).filter(i -> admin || i.customerId() == userId || i.sellerId() == userId)
                .flatMap(i -> issues.photo(issueId));
    }

    // ---- Background job ----------------------------------------------------------------------------------------------

    /** Every few minutes: no answer from the shop goes to the admin; no word from the customer means solved. */
    public void runIfDue() {
        Instant now = clock.instant();
        if (lastRun != null && !now.isBefore(lastRun) && now.isBefore(lastRun.plus(Duration.ofMinutes(5)))) {
            return;
        }
        lastRun = now;
        for (OrderIssue i : issues.findOverdue(now.minus(OrderIssue.SHOP_ANSWERS_WITHIN),
                now.minus(OrderIssue.CUSTOMER_ANSWERS_WITHIN))) {
            try {
                if (i.status() == IssueStatus.OPEN) {
                    move(i, IssueStatus.ESCALATED, null);
                    tell(i.sellerId(), "notify.issueEscalated", "/seller/issues", i.orderId());
                    tell(i.customerId(), "notify.issueNoAnswer", "/customer/order?id=" + i.orderId() + "#issue", i.shopName());
                } else {
                    move(i, IssueStatus.RESOLVED, null);
                }
            } catch (BusinessException e) {
                LOG.log(Level.FINE, "Case " + i.id() + " changed a moment ago", e);
            }
        }
    }

    // ---- Shared ------------------------------------------------------------------------------------------------------

    private void move(OrderIssue i, IssueStatus next, String note) {
        if (!i.status().canTransitionTo(next) || !issues.move(i.id(), i.status(), next, note, clock.instant())) {
            throw new BusinessException("issue.closed");
        }
    }

    private void tell(long userId, String key, String link, Object... args) {
        try {
            notifier.send(userId, key, link, args);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Could not notify user " + userId + " (" + key + ")", e);
        }
    }

    /** The shop has only a day, so it also gets an e-mail (in both languages: its choice is not stored). */
    private void mailSeller(long sellerId, long orderId) {
        if (!email.isEnabled()) {
            return;
        }
        String to = shopService.seller(sellerId).getEmail();
        String[] m = sellerMail(orderId, siteUrl + "/seller/issues");
        Thread t = new Thread(() -> {
            if (!email.send(to, m[0], m[1], m[2])) {
                LOG.warning("Order " + orderId + ": the problem e-mail to the shop was not sent");
            }
        }, "sheshbazar-issue-mail");
        t.setDaemon(true);
        t.start();
    }

    static String[] sellerMail(long orderId, String url) {
        String en = "A customer has reported a problem with order #" + orderId
                + ". Please answer within 24 hours. If you solve it together, it does not affect your trust score.";
        String bn = "অর্ডার #" + orderId + " নিয়ে একজন ক্রেতা একটি সমস্যা জানিয়েছেন। অনুগ্রহ করে ২৪ ঘণ্টার মধ্যে উত্তর দিন।"
                + " আপনারা মিলে সমাধান করলে আপনার আস্থার স্কোরে কোনো প্রভাব পড়বে না।";
        return new String[] {"Problem reported: order #" + orderId + " / সমস্যা জানানো হয়েছে", en + "\n\n" + bn + "\n\n" + url + "\n",
                MailLayout.open("Problem with order #" + orderId) + MailLayout.p(en) + MailLayout.p(bn)
                        + MailLayout.buttons(MailLayout.button(url, "See and answer / দেখে উত্তর দিন", true))
                        + MailLayout.close("You receive this e-mail because your shop sells on SheshBazar.")};
    }
}
