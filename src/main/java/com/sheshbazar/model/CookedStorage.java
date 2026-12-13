package com.sheshbazar.model;

import java.time.Duration;
import java.time.Instant;

/**
 * How a cooked item is kept, and so how long after cooking it may still be eaten. Cooked food has no printed date, so
 * the shop gives the cooking time and the site works out the rest. Sources: the 4-hour limit between 5 and 60 °C
 * (2-hour/4-hour rule, NSW Food Authority) and 24 hours for cooked rice in the fridge (Food Standards Scotland), used
 * here for every dish in the fridge. No authority sets a limit for fried snacks; 6 hours is this site's own choice.
 * The shop knows its food best, so it may move the result by up to {@link #MAX_ADJUST_MINUTES} either way.
 */
public enum CookedStorage {
    ROOM(4), FRIED(6), FRIDGE(24);

    /** The fewest hours a shop can type in itself: selling stops one hour before the end. */
    public static final int FEWEST_HOURS = 2;

    /** The latest expiry a shop can type in itself, counted from now. */
    public static final Duration LONGEST = Duration.ofHours(72);

    /** How far the shop may shorten or extend the worked-out time. */
    public static final int MAX_ADJUST_MINUTES = 120;

    private final int hours;

    CookedStorage(int hours) {
        this.hours = hours;
    }

    public int getHours() {
        return hours;
    }

    public Instant safeUntil(Instant cookedAt) {
        return cookedAt.plus(Duration.ofHours(hours));
    }
}
