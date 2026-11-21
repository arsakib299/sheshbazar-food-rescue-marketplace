package com.sheshbazar.service;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.LocationContext;
import com.sheshbazar.model.LocationLabel;
import com.sheshbazar.model.SavedLocation;
import com.sheshbazar.model.Zone;
import com.sheshbazar.repository.SavedLocationRepository;
import com.sheshbazar.repository.ZoneRepository;

import java.util.Comparator;
import java.util.List;

/** Zones (named pickup areas) are the main location path; GPS and saved places resolve to the same context. */
public class LocationService {
    private final ZoneRepository zones;
    private final SavedLocationRepository saved;

    public LocationService(ZoneRepository zones, SavedLocationRepository saved) {
        this.zones = zones;
        this.saved = saved;
    }

    public List<Zone> zones() {
        return zones.findAll();
    }

    public Zone zone(long id) {
        return zones.findById(id).orElseThrow(NotFoundException::new);
    }

    public LocationContext fromZone(long zoneId) {
        return LocationContext.ofZone(zone(zoneId), LocationContext.Source.ZONE);
    }

    /** Browser GPS: keeps the exact point and labels it with the nearest zone. */
    public LocationContext fromGps(String lat, String lon) {
        GeoPoint point;
        try {
            point = new GeoPoint(Double.parseDouble(lat), Double.parseDouble(lon));
        } catch (RuntimeException e) {
            throw ValidationException.of("location", "validation.location");
        }
        Zone nearest = zones.findAll().stream()
                .min(Comparator.comparingDouble(z -> z.getCenter().distanceKm(point)))
                .orElseThrow(NotFoundException::new);
        return new LocationContext(nearest.getId(), nearest.getName(), nearest.getNameBn(), point, LocationContext.Source.GPS);
    }

    /**
     * A point picked on the map. The label is the place name shown to the customer (escaped on output,
     * length-limited here); distances still use the exact point and the nearest zone is kept as context.
     */
    public LocationContext fromMap(String lat, String lon, String label) {
        LocationContext nearest = fromGps(lat, lon);
        String clean = label == null ? "" : label.replaceAll("\\p{Cntrl}", " ").trim();
        if (clean.length() > 80) {
            clean = clean.substring(0, 80);
        }
        if (clean.isEmpty()) {
            return nearest;
        }
        return new LocationContext(nearest.zoneId(), clean, clean, nearest.point(), LocationContext.Source.MAP);
    }

    public List<Zone> popularZones() {
        return zones.findAll().stream().filter(Zone::isPopular).toList();
    }

    public LocationContext fromSaved(long customerId, LocationLabel label) {
        return saved.findByCustomer(customerId).stream().filter(s -> s.label() == label).findFirst()
                .map(s -> LocationContext.ofZone(s.zone(), LocationContext.Source.SAVED))
                .orElseThrow(NotFoundException::new);
    }

    public List<SavedLocation> savedLocations(long customerId) {
        return saved.findByCustomer(customerId);
    }

    public void saveLocation(long customerId, LocationLabel label, long zoneId) {
        zone(zoneId);
        saved.upsert(customerId, label, zoneId);
    }

    public void deleteLocation(long customerId, LocationLabel label) {
        saved.delete(customerId, label);
    }
}
