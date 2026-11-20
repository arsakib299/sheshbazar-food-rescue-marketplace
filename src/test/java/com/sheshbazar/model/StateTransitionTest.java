package com.sheshbazar.model;

import com.sheshbazar.exception.InvalidStateTransitionException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StateTransitionTest {

    @Test
    void orderFollowsHoldConfirmCompleteLifecycle() {
        Order order = new Order();
        order.changeStatus(OrderStatus.CONFIRMED);
        order.changeStatus(OrderStatus.COMPLETED);
        assertEquals(OrderStatus.COMPLETED, order.getStatus());
    }

    @Test
    void completedOrderCannotGoBackToHeld() {
        Order order = new Order();
        order.setStatus(OrderStatus.COMPLETED);
        InvalidStateTransitionException e = assertThrows(InvalidStateTransitionException.class,
                () -> order.changeStatus(OrderStatus.HELD));
        assertEquals("COMPLETED", e.getFrom());
        assertEquals("HELD", e.getTo());
    }

    @Test
    void heldOrderCannotBeCompletedWithoutConfirmation() {
        assertFalse(OrderStatus.HELD.canTransitionTo(OrderStatus.COMPLETED));
        assertFalse(OrderStatus.HELD.canTransitionTo(OrderStatus.NO_SHOW));
        assertTrue(OrderStatus.HELD.canTransitionTo(OrderStatus.EXPIRED));
    }

    @Test
    void sellerVerificationTransitions() {
        Seller seller = new Seller();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        seller.changeStatus(SellerStatus.VERIFIED, "ok", now);
        assertTrue(seller.canPublish());
        seller.changeStatus(SellerStatus.SUSPENDED, "complaints", now);
        assertFalse(seller.canPublish());
        seller.changeStatus(SellerStatus.VERIFIED, "resolved", now);
        assertTrue(seller.canPublish());
    }

    @Test
    void pendingSellerCannotBeSuspendedAndRejectedCannotBeVerifiedDirectly() {
        Seller seller = new Seller();
        Instant now = Instant.now();
        assertThrows(InvalidStateTransitionException.class, () -> seller.changeStatus(SellerStatus.SUSPENDED, null, now));
        seller.changeStatus(SellerStatus.REJECTED, "blurry address", now);
        assertThrows(InvalidStateTransitionException.class, () -> seller.changeStatus(SellerStatus.VERIFIED, null, now));
        seller.changeStatus(SellerStatus.PENDING, "resubmitted", now);
        assertEquals(SellerStatus.PENDING, seller.getStatus());
    }

    @Test
    void unverifiedSellerCannotPublish() {
        Seller seller = new Seller();
        assertThrows(com.sheshbazar.exception.SellerNotVerifiedException.class, seller::requireVerified);
    }

    @Test
    void expiredBatchIsTerminal() {
        Batch batch = new Batch();
        batch.changeStatus(BatchStatus.EXPIRED);
        assertThrows(InvalidStateTransitionException.class, () -> batch.changeStatus(BatchStatus.ACTIVE));
        assertTrue(BatchStatus.PAUSED.canTransitionTo(BatchStatus.ACTIVE));
    }

    @Test
    void removedListingIsTerminal() {
        assertFalse(ListingStatus.REMOVED.canTransitionTo(ListingStatus.ACTIVE));
        assertTrue(ListingStatus.PAUSED.canTransitionTo(ListingStatus.ACTIVE));
    }
}
