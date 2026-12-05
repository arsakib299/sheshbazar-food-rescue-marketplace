package com.sheshbazar.repository;

import com.sheshbazar.model.Money;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** A Rescue Box a seller repeats every day at the same pickup time. */
public interface BoxScheduleRepository {

    record Schedule(long id, long shopId, String title, String description, String category, String foodType,
                    Money boxPrice, Money minValue, int count, LocalTime pickupStart, LocalTime pickupEnd,
                    boolean active, LocalDate lastListedOn, String dietaryTags) {
        public long getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public Money getBoxPrice() {
            return boxPrice;
        }

        public int getCount() {
            return count;
        }

        public LocalTime getPickupStart() {
            return pickupStart;
        }

        public LocalTime getPickupEnd() {
            return pickupEnd;
        }

        public boolean isActive() {
            return active;
        }

        public LocalDate getLastListedOn() {
            return lastListedOn;
        }
    }

    long insert(Schedule s, Instant at);

    Optional<Schedule> findById(long id);

    List<Schedule> findByShop(long shopId);

    List<Schedule> findActive();

    void setActive(long id, boolean active);

    void delete(long id);

    void markListed(long id, LocalDate on);
}
