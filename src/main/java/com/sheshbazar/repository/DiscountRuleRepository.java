package com.sheshbazar.repository;

import com.sheshbazar.model.DiscountRule;

import java.util.List;
import java.util.Map;

public interface DiscountRuleRepository {

    long insert(DiscountRule rule);

    List<DiscountRule> findByListing(long listingId);

    /** Highest suggestion percent the seller already responded to, per listing of the shop. */
    Map<Long, Integer> answeredSuggestions(long shopId);
}
