package com.sheshbazar.service;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Zone;
import com.sheshbazar.repository.ZoneRepository;

import java.util.List;

/** Zones (named pickup areas) are the main location path. */
public class LocationService {
    private final ZoneRepository zones;

    public LocationService(ZoneRepository zones) {
        this.zones = zones;
    }

    public List<Zone> zones() {
        return zones.findAll();
    }

    public Zone zone(long id) {
        return zones.findById(id).orElseThrow(NotFoundException::new);
    }
}
