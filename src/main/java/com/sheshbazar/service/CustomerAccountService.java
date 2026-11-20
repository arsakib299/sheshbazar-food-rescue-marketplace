package com.sheshbazar.service;

import com.sheshbazar.model.Customer;
import com.sheshbazar.model.LocationLabel;
import com.sheshbazar.model.SavedLocation;
import com.sheshbazar.model.SavingsSummary;
import com.sheshbazar.model.Zone;

import java.util.List;

/** Facade for the customer account page: savings tracker, saved places and profile. */
public class CustomerAccountService {
    private final OrderService orders;
    private final LocationService locations;

    public CustomerAccountService(OrderService orders, LocationService locations) {
        this.orders = orders;
        this.locations = locations;
    }

    public Account account(long customerId) {
        return new Account(orders.customer(customerId), orders.savings(customerId),
                locations.savedLocations(customerId), locations.zones(), LocationLabel.values());
    }

    public void saveLocation(long customerId, LocationLabel label, long zoneId) {
        locations.saveLocation(customerId, label, zoneId);
    }

    public void deleteLocation(long customerId, LocationLabel label) {
        locations.deleteLocation(customerId, label);
    }

    /** Everything the account page shows. Savings count COMPLETED pickups only. */
    public record Account(Customer customer, SavingsSummary savings, List<SavedLocation> savedLocations,
                          List<Zone> zones, LocationLabel[] labels) {
        public Customer getCustomer() {
            return customer;
        }

        public SavingsSummary getSavings() {
            return savings;
        }

        public List<SavedLocation> getSavedLocations() {
            return savedLocations;
        }

        public List<Zone> getZones() {
            return zones;
        }

        public LocationLabel[] getLabels() {
            return labels;
        }
    }
}
