package com.sheshbazar.service;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.Cart;
import com.sheshbazar.model.CartView;
import com.sheshbazar.model.Listing;
import com.sheshbazar.repository.ListingRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Cart operations. The session cart holds only ids and quantities; prices are always recomputed here. */
public class CartService {
    private final ListingRepository listings;
    private final SellabilityChecker sellability;
    private final Clock clock;

    public CartService(ListingRepository listings, SellabilityChecker sellability, Clock clock) {
        this.listings = listings;
        this.sellability = sellability;
        this.clock = clock;
    }

    public CartView view(Cart cart) {
        Instant now = clock.instant();
        CartView view = new CartView();
        for (Map.Entry<Long, Integer> e : new LinkedHashMap<>(cart.getItems()).entrySet()) {
            Optional<Listing> listing = listings.findById(e.getKey());
            if (listing.isEmpty()) {
                cart.remove(e.getKey());
                continue;
            }
            boolean available = sellability.isSellable(listing.get(), now) && listing.get().getStock() >= e.getValue();
            view.add(new CartView.Line(listing.get(), e.getValue(), available));
        }
        return view;
    }

    /** Adds after checking the listing can be sold in that quantity right now. */
    public Listing add(Cart cart, long listingId, int quantity) {
        if (quantity < 1 || quantity > Cart.MAX_PER_ITEM) {
            throw new BusinessException("error.quantity", Cart.MAX_PER_ITEM);
        }
        Listing listing = listings.findById(listingId).orElseThrow(() -> new BusinessException("error.notFound"));
        int inCart = cart.getItems().getOrDefault(listingId, 0);
        sellability.requireSellable(listing, clock.instant(), Math.min(Cart.MAX_PER_ITEM, inCart + quantity));
        cart.add(listingId, quantity);
        return listing;
    }

    public void update(Cart cart, long listingId, int quantity) {
        if (quantity > 0) {
            Listing listing = listings.findById(listingId).orElseThrow(() -> new BusinessException("error.notFound"));
            sellability.requireSellable(listing, clock.instant(), Math.min(Cart.MAX_PER_ITEM, quantity));
        }
        cart.update(listingId, quantity);
    }
}
