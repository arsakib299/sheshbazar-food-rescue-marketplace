package com.sheshbazar.service;

import com.sheshbazar.repository.GrowthRepository;
import com.sheshbazar.util.TimeUtil;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The admin's growth page: weekly new customers, new shops, orders and food rescued over the last
 * {@link #WEEKS} weeks (Monday to Sunday, Bangladesh time; this week so far is the last bar), and the real shops
 * that have not published a deal for {@link #QUIET} so the admin can call them. Demo accounts are left out.
 */
public class GrowthService {
    public static final int WEEKS = 12;
    public static final Duration QUIET = Duration.ofDays(14);

    private final GrowthRepository repo;
    private final Clock clock;

    public GrowthService(GrowthRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    /** One week's bar: Monday's date, the value and its height relative to the series' highest week. */
    public record Point(LocalDate weekStart, long value, int heightPercent, boolean current) {
        public LocalDate getWeekStart() {
            return weekStart;
        }

        public long getValue() {
            return value;
        }

        public int getHeightPercent() {
            return heightPercent;
        }

        public boolean isCurrent() {
            return current;
        }

        public String getLabel() {
            return weekStart.getDayOfMonth() + "/" + weekStart.getMonthValue();
        }
    }

    public record Series(String key, List<Point> points, long max, long total) {
        public String getKey() {
            return key;
        }

        public List<Point> getPoints() {
            return points;
        }

        public long getMax() {
            return max;
        }

        public long getTotal() {
            return total;
        }

        public long getThisWeek() {
            return points.get(points.size() - 1).value();
        }

        public long getLastWeek() {
            return points.get(points.size() - 2).value();
        }
    }

    public record Growth(List<Series> series, List<GrowthRepository.QuietShop> quietShops, LocalDate firstWeek) {
        public List<Series> getSeries() {
            return series;
        }

        public List<GrowthRepository.QuietShop> getQuietShops() {
            return quietShops;
        }

        public LocalDate getFirstWeek() {
            return firstWeek;
        }
    }

    public Growth growth() {
        Instant now = clock.instant();
        LocalDate thisWeek = now.atZone(TimeUtil.DHAKA).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate first = thisWeek.minusWeeks(WEEKS - 1);
        Instant since = first.atStartOfDay(TimeUtil.DHAKA).toInstant();
        List<Series> series = List.of(
                series("customers", repo.newCustomersByDay(since), first),
                series("shops", repo.newShopsByDay(since), first),
                series("orders", repo.ordersByDay(since), first),
                series("rescued", repo.itemsRescuedByDay(since), first));
        return new Growth(series, repo.quietShops(now.minus(QUIET)), first);
    }

    /** Sums daily counts into {@link #WEEKS} Monday-based weeks starting at {@code first}. */
    static Series series(String key, Map<LocalDate, Long> byDay, LocalDate first) {
        long[] weeks = new long[WEEKS];
        byDay.forEach((day, n) -> {
            long index = Math.floorDiv(Duration.between(first.atStartOfDay(), day.atStartOfDay()).toDays(), 7);
            if (index >= 0 && index < WEEKS) {
                weeks[(int) index] += n;
            }
        });
        long max = 0;
        long total = 0;
        for (long w : weeks) {
            max = Math.max(max, w);
            total += w;
        }
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < WEEKS; i++) {
            int height = max == 0 ? 0 : (int) Math.round(100.0 * weeks[i] / max);
            points.add(new Point(first.plusWeeks(i), weeks[i], height, i == WEEKS - 1));
        }
        return new Series(key, points, max, total);
    }
}
