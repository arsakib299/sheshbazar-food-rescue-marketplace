package com.sheshbazar.service;

import com.sheshbazar.exception.InsufficientStockException;
import com.sheshbazar.model.Donation;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.OrderItem;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.repository.BatchRepository;
import com.sheshbazar.repository.ListingRepository;

/**
 * Takes and returns stock with atomic conditional updates. Two buyers racing for the last unit:
 * exactly one UPDATE affects a row, the other gets {@link InsufficientStockException}.
 */
public class StockReserver {
    private final BatchRepository batches;
    private final ListingRepository listings;

    public StockReserver(BatchRepository batches, ListingRepository listings) {
        this.batches = batches;
        this.listings = listings;
    }

    public void reserve(Listing listing, int quantity) {
        // Polymorphism: single items draw from the batch, boxes from the listing's own counter.
        boolean ok = listing instanceof SingleItemListing single
                ? batches.decrementStock(single.getBatch().getId(), quantity)
                : listings.decrementBoxes(listing.getId(), quantity);
        if (!ok) {
            throw new InsufficientStockException(listing.getTitle());
        }
    }

    public void release(OrderItem item) {
        if (item.getBatchId() != null) {
            batches.restoreStock(item.getBatchId(), item.getQuantity());
        } else {
            listings.restoreBoxes(item.getListingId(), item.getQuantity());
        }
    }

    /** A donation that was not collected returns to where it came from. */
    public void release(Donation donation) {
        if (donation.getBatchId() != null) {
            batches.restoreStock(donation.getBatchId(), donation.getQuantity());
        } else {
            listings.restoreBoxes(donation.getListingId(), donation.getQuantity());
        }
    }
}
