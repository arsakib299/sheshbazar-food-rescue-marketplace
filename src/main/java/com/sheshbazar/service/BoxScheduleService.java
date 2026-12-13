package com.sheshbazar.service;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.repository.BoxScheduleRepository;
import com.sheshbazar.repository.BoxScheduleRepository.Schedule;
import com.sheshbazar.util.TimeUtil;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Daily Rescue Boxes: a seller repeats a box every day at the same pickup time, and a background job lists each
 * day's box {@link #LIST_AHEAD} before pickup starts, through the normal {@link ListingService#createRescueBox}
 * (so every validation and food-safety cap applies). If the box cannot be listed (for example the shop was
 * suspended), that day is skipped and the job tries again the next day.
 */
public class BoxScheduleService {
    private static final Logger LOG = Logger.getLogger(BoxScheduleService.class.getName());
    static final Duration LIST_AHEAD = Duration.ofHours(3);
    /** No new box for today once pickup ends within this time. */
    static final Duration TOO_LATE = Duration.ofMinutes(30);

    private final BoxScheduleRepository schedules;
    private final ListingService listingService;
    private final ShopService shopService;
    private final Clock clock;
    private Instant lastRun;

    public BoxScheduleService(BoxScheduleRepository schedules, ListingService listingService, ShopService shopService, Clock clock) {
        this.schedules = schedules;
        this.listingService = listingService;
        this.shopService = shopService;
        this.clock = clock;
    }

    /** Saves the box just created from the form as a daily box; today's box is the one already listed. */
    public void repeatDaily(long sellerId, Map<String, String> form) {
        long shopId = shopService.shopOf(sellerId).getId();
        ZonedDateTime start = TimeUtil.parseLocalInput(form.get("pickupStart")).orElseThrow().atZone(TimeUtil.DHAKA);
        ZonedDateTime end = TimeUtil.parseLocalInput(form.get("pickupEnd")).orElseThrow().atZone(TimeUtil.DHAKA);
        String description = form.get("description") == null || form.get("description").isBlank() ? null : form.get("description").trim();
        schedules.insert(new Schedule(0, shopId, form.get("title").trim(), description, form.get("category"),
                ProductCategory.itemType(ProductCategory.valueOf(form.get("category")), form.get("foodType")),
                Money.of(form.get("boxPrice").trim()), Money.of(form.get("minValue").trim()), Integer.parseInt(form.get("count").trim()),
                start.toLocalTime().withSecond(0).withNano(0), end.toLocalTime().withSecond(0).withNano(0), true,
                start.toLocalDate(), com.sheshbazar.model.DietaryTags.fromParams(
                        form.get("dietaryTags") == null ? null : form.get("dietaryTags").split(",")).toDb()), clock.instant());
    }

    public List<Schedule> list(long sellerId) {
        return schedules.findByShop(shopService.shopOf(sellerId).getId());
    }

    public void setActive(long sellerId, long scheduleId, boolean active) {
        own(sellerId, scheduleId);
        schedules.setActive(scheduleId, active);
    }

    public void delete(long sellerId, long scheduleId) {
        own(sellerId, scheduleId);
        schedules.delete(scheduleId);
    }

    private void own(long sellerId, long scheduleId) {
        long shopId = shopService.shopOf(sellerId).getId();
        schedules.findById(scheduleId).filter(s -> s.shopId() == shopId).orElseThrow(NotFoundException::new);
    }

    /** Background job: at most once a minute, list today's box for every daily box that is due. */
    public void runIfDue() {
        Instant now = clock.instant();
        if (lastRun != null && now.isBefore(lastRun.plusSeconds(60))) {
            return;
        }
        lastRun = now;
        for (Schedule s : schedules.findActive()) {
            Optional<Window> due = dueWindow(s, now);
            if (due.isEmpty()) {
                continue;
            }
            try {
                long sellerId = shopService.shopById(s.shopId()).getSellerId();
                listingService.createRescueBox(sellerId, form(s, due.get()));
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Daily box " + s.id() + " was not listed today: " + e.getMessage());
            }
            schedules.markListed(s.id(), due.get().day());
        }
    }

    /** Today's pickup window (Bangladesh time) when today's box should be listed now, or empty. */
    static Optional<Window> dueWindow(Schedule s, Instant now) {
        ZonedDateTime local = now.atZone(TimeUtil.DHAKA);
        LocalDate today = local.toLocalDate();
        if (s.lastListedOn() != null && !s.lastListedOn().isBefore(today)) {
            return Optional.empty();
        }
        ZonedDateTime start = today.atTime(s.pickupStart()).atZone(TimeUtil.DHAKA);
        ZonedDateTime end = today.atTime(s.pickupEnd()).atZone(TimeUtil.DHAKA);
        if (!end.isAfter(start)) {
            end = end.plusDays(1); // ends after midnight
        }
        if (now.isBefore(start.toInstant().minus(LIST_AHEAD)) || !now.isBefore(end.toInstant().minus(TOO_LATE))) {
            return Optional.empty();
        }
        return Optional.of(new Window(today, start.toInstant(), end.toInstant()));
    }

    static Map<String, String> form(Schedule s, Window w) {
        Map<String, String> f = new HashMap<>();
        f.put("title", s.title());
        f.put("description", s.description() == null ? "" : s.description());
        f.put("category", s.category());
        f.put("foodType", s.foodType());
        f.put("boxPrice", s.boxPrice().getAmount().toPlainString());
        f.put("minValue", s.minValue().getAmount().toPlainString());
        f.put("count", String.valueOf(s.count()));
        f.put("dietaryTags", s.dietaryTags() == null ? "" : s.dietaryTags());
        f.put("pickupStart", TimeUtil.toLocalInput(w.start()));
        f.put("pickupEnd", TimeUtil.toLocalInput(w.end()));
        return f;
    }

    /** One day's pickup window. */
    record Window(LocalDate day, Instant start, Instant end) {
    }
}
