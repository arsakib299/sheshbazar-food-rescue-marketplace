package com.sheshbazar.repository;

import com.sheshbazar.model.LocationLabel;
import com.sheshbazar.model.SavedLocation;

import java.util.List;

public interface SavedLocationRepository {

    List<SavedLocation> findByCustomer(long customerId);

    /** Insert or replace the location stored under this label. */
    void upsert(long customerId, LocationLabel label, long zoneId);

    void delete(long customerId, LocationLabel label);
}
