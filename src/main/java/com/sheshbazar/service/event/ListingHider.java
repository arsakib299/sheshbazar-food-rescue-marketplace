package com.sheshbazar.service.event;

import com.sheshbazar.model.Batch;
import com.sheshbazar.repository.ListingRepository;

/** Observer pattern (concrete observer): hides the listing of an expired batch immediately. */
public class ListingHider implements ExpiryListener {
    private final ListingRepository listings;

    public ListingHider(ListingRepository listings) {
        this.listings = listings;
    }

    @Override
    public void onExpired(Batch batch, long sellerId) {
        listings.expireByBatch(batch.getId());
    }
}
