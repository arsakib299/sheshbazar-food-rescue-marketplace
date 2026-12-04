package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.AuditEntry;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.Shop;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.service.notification.Notifier;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/** Admin side of seller verification. Every decision is written to audit_log (who, what, when, why). */
public class SellerAdminService {
    private final UserRepository users;
    private final ShopRepository shops;
    private final AuditLogRepository audit;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;

    public SellerAdminService(UserRepository users, ShopRepository shops, AuditLogRepository audit, Notifier notifier,
                              TransactionManager tx, Clock clock) {
        this.users = users;
        this.shops = shops;
        this.audit = audit;
        this.notifier = notifier;
        this.tx = tx;
        this.clock = clock;
    }

    public List<Seller> sellers(SellerStatus statusOrNull) {
        return users.findSellers(statusOrNull);
    }

    public SellerDetail detail(long sellerId) {
        Seller seller = loadSeller(sellerId);
        Shop shop = shops.findBySellerId(sellerId).orElse(null);
        seller.setShop(shop);
        return new SellerDetail(seller, audit.findByTarget("SELLER", sellerId));
    }

    public void decide(long adminId, long sellerId, SellerDecision decision, String reason) {
        String note = reason == null ? "" : reason.trim();
        if (decision.isReasonRequired() && note.isEmpty()) {
            throw ValidationException.of("reason", "validation.reasonRequired");
        }
        if (note.length() > 500) {
            throw ValidationException.of("reason", "validation.tooLong");
        }
        tx.run(() -> {
            Seller seller = loadSeller(sellerId);
            Instant now = clock.instant();
            // Both decisions lead to VERIFIED; keep them distinct so the audit log says what really happened.
            if ((decision == SellerDecision.APPROVE && seller.getStatus() != SellerStatus.PENDING)
                    || (decision == SellerDecision.REINSTATE && seller.getStatus() != SellerStatus.SUSPENDED)) {
                throw new BusinessException("error.invalidTransition", seller.getStatus().name(), decision.getTarget().name());
            }
            if (decision == SellerDecision.APPROVE && !seller.isEmailVerified()) {
                throw new BusinessException("error.emailNotVerified");
            }
            if (decision == SellerDecision.REQUEST_INFO) {
                if (seller.getStatus() != SellerStatus.PENDING) {
                    throw new BusinessException("error.invalidTransition", seller.getStatus().name(), "PENDING");
                }
                seller.setAdminNote(note);
                seller.setStatusChangedAt(now);
            } else {
                // State pattern: illegal moves (e.g. suspending a pending seller) throw here.
                seller.changeStatus(decision.getTarget(), note.isEmpty() ? null : note, now);
            }
            users.updateSellerStatus(seller);
            audit.insert(adminId, decision.auditAction(), "SELLER", sellerId, note.isEmpty() ? null : note, now);
            notifier.send(sellerId, "notify.seller." + decision.name(), "/seller/dashboard", note);
        });
    }

    /**
     * Approval from the signed link in the admin's e-mail: the same checks as the admin panel (pending, e-mail
     * verified), recorded in the audit log under the first active admin with a note saying where it came from.
     */
    public void approveFromEmailLink(long sellerId) {
        long adminId = users.findAdminIds().stream().findFirst()
                .orElseThrow(() -> new BusinessException("error.notFound"));
        decide(adminId, sellerId, SellerDecision.APPROVE, "Approved from the e-mail link");
    }

    private Seller loadSeller(long sellerId) {
        return users.findById(sellerId)
                .filter(Seller.class::isInstance)
                .map(Seller.class::cast)
                .orElseThrow(NotFoundException::new);
    }

    /** Seller with shop plus the audit trail of decisions about them. */
    public record SellerDetail(Seller seller, List<AuditEntry> history) {
        public Seller getSeller() {
            return seller;
        }

        public List<AuditEntry> getHistory() {
            return history;
        }
    }
}
