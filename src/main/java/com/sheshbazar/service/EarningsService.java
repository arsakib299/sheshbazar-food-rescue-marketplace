package com.sheshbazar.service;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.CommissionPolicy;
import com.sheshbazar.model.Money;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.CommissionPaymentRepository;
import com.sheshbazar.repository.CommissionPaymentRepository.Payment;
import com.sheshbazar.repository.EarningsRepository;
import com.sheshbazar.repository.EarningsRepository.Line;
import com.sheshbazar.repository.EarningsRepository.Sums;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.TimeUtil;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Platform commission: the rate (admin setting), each seller's monthly statement and the admin revenue overview.
 * Customers pay the shop, so each month the seller owes the platform the commission on that month's completed
 * orders; they settle it with the admin (bKash, cash, bank...) and the admin records the payment.
 * Months and days are Bangladesh time.
 */
public class EarningsService {
    private final EarningsRepository earnings;
    private final CommissionPaymentRepository payments;
    private final SettingsService settings;
    private final ShopService shopService;
    private final AuditLogRepository audit;
    private final Notifier notifier;
    private final Clock clock;

    public EarningsService(EarningsRepository earnings, CommissionPaymentRepository payments, SettingsService settings,
                           ShopService shopService, AuditLogRepository audit, Notifier notifier, Clock clock) {
        this.earnings = earnings;
        this.payments = payments;
        this.settings = settings;
        this.shopService = shopService;
        this.audit = audit;
        this.notifier = notifier;
        this.clock = clock;
    }

    public BigDecimal commissionPercent() {
        return settings.commissionPercent();
    }

    /** Admin changes the rate; it applies to orders completed from now on. Returns the saved percent. */
    public BigDecimal changeCommission(long adminId, String value) {
        BigDecimal saved = parsePercent(value);
        BigDecimal before = settings.commissionPercent();
        settings.saveCommissionPercent(saved);
        audit.insert(adminId, "SETTINGS_COMMISSION", "SETTINGS", 0,
                before.stripTrailingZeros().toPlainString() + "% -> " + saved.toPlainString() + "%", clock.instant());
        return saved;
    }

    /** A rate typed by the admin: 0 to 30, at most one decimal (e.g. 7.5). */
    static BigDecimal parsePercent(String value) {
        BigDecimal percent;
        try {
            percent = new BigDecimal(value == null ? "" : value.trim());
        } catch (NumberFormatException e) {
            throw ValidationException.of("percent", "revenue.rateRange");
        }
        if (percent.signum() < 0 || percent.compareTo(CommissionPolicy.MAX_PERCENT) > 0
                || percent.stripTrailingZeros().scale() > 1) {
            throw ValidationException.of("percent", "revenue.rateRange");
        }
        return new CommissionPolicy(percent).getPercent();
    }

    /**
     * Admin records that a shop has paid its commission for a month (the amount due at this moment). Recording again
     * replaces the amount, e.g. after more orders were completed that month. The seller is notified.
     */
    public Money markPaid(long adminId, long shopId, YearMonth month, String note) {
        String n = note == null ? "" : note.trim();
        if (n.length() > 200) {
            throw ValidationException.of("note", "validation.tooLong");
        }
        Money due = earnings.byShop(start(month), end(month)).stream()
                .filter(s -> s.shopId() == shopId).map(Sums::commission).findFirst().orElse(Money.ZERO);
        if (due.isZero()) {
            throw new BusinessException("revenue.nothingDue");
        }
        Instant now = clock.instant();
        payments.save(shopId, month, due, now, adminId, n.isEmpty() ? null : n);
        audit.insert(adminId, "COMMISSION_PAID", "SHOP", shopId, month + ": " + due.format() + (n.isEmpty() ? "" : " (" + n + ")"), now);
        long sellerId = shopService.shopById(shopId).getSellerId();
        notifier.send(sellerId, "notify.commissionPaid", "/seller/earnings?month=" + month, due.format(), month.toString());
        return due;
    }

    /** The month asked for (yyyy-MM), or the current month in Bangladesh time when missing or invalid. */
    public YearMonth month(String value) {
        YearMonth now = YearMonth.from(clock.instant().atZone(TimeUtil.DHAKA));
        if (value == null || value.isBlank()) {
            return now;
        }
        try {
            YearMonth m = YearMonth.parse(value.trim());
            return m.isAfter(now) ? now : m;
        } catch (DateTimeParseException e) {
            return now;
        }
    }

    /** This month and the eleven before it, newest first (for the month picker). */
    public List<YearMonth> recentMonths() {
        YearMonth now = month(null);
        List<YearMonth> months = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            months.add(now.minusMonths(i));
        }
        return months;
    }

    static Instant start(YearMonth m) {
        return m.atDay(1).atStartOfDay(TimeUtil.DHAKA).toInstant();
    }

    static Instant end(YearMonth m) {
        return start(m.plusMonths(1));
    }

    /** What is still owed after a recorded payment (never negative). */
    static Money remaining(Money due, Payment paid) {
        return paid == null ? due : due.minusOrZero(paid.amount());
    }

    public SellerStatement sellerStatement(long sellerId, YearMonth month) {
        long shopId = shopService.shopOf(sellerId).getId();
        List<Line> lines = earnings.lines(shopId, start(month), end(month));
        Money gross = Money.ZERO;
        Money commission = Money.ZERO;
        for (Line l : lines) {
            gross = gross.plus(l.getTotal());
            commission = commission.plus(l.getCommission());
        }
        Payment paid = payments.find(shopId, month).orElse(null);
        return new SellerStatement(month, lines, gross, commission, paid, remaining(commission, paid),
                settings.commissionPercent(), recentMonths(), month.equals(month(null)));
    }

    public AdminRevenue adminRevenue(YearMonth month) {
        LocalDate today = clock.instant().atZone(TimeUtil.DHAKA).toLocalDate();
        Instant dayStart = today.atStartOfDay(TimeUtil.DHAKA).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(TimeUtil.DHAKA).toInstant();
        Map<Long, Payment> paid = payments.findByPeriod(month);
        List<ShopRow> rows = new ArrayList<>();
        Money outstanding = Money.ZERO;
        Money received = Money.ZERO;
        for (Sums s : earnings.byShop(start(month), end(month))) {
            Payment p = paid.get(s.shopId());
            Money left = remaining(s.commission(), p);
            outstanding = outstanding.plus(left);
            received = received.plus(p == null ? Money.ZERO : p.amount());
            rows.add(new ShopRow(s, p, left));
        }
        return new AdminRevenue(month, settings.commissionPercent(), earnings.total(dayStart, dayEnd),
                earnings.total(start(month), end(month)), earnings.total(null, null), rows, received, outstanding,
                recentMonths());
    }

    /** Sales of the seller's shop for each of the last 30 days (Bangladesh time), oldest first, days without sales as 0. */
    public List<DayBar> last30Days(long sellerId) {
        long shopId = shopService.shopOf(sellerId).getId();
        LocalDate today = clock.instant().atZone(TimeUtil.DHAKA).toLocalDate();
        LocalDate first = today.minusDays(29);
        Map<LocalDate, EarningsRepository.Day> byDate = new java.util.HashMap<>();
        for (EarningsRepository.Day d : earnings.daily(shopId, first.atStartOfDay(TimeUtil.DHAKA).toInstant())) {
            byDate.put(d.date(), d);
        }
        return bars(first, today, byDate);
    }

    /** Fills every day between first and last, and scales each bar to the busiest day (0-100). */
    static List<DayBar> bars(LocalDate first, LocalDate last, Map<LocalDate, EarningsRepository.Day> byDate) {
        java.math.BigDecimal max = java.math.BigDecimal.ZERO;
        for (EarningsRepository.Day d : byDate.values()) {
            max = max.max(d.gross().getAmount());
        }
        List<DayBar> bars = new ArrayList<>();
        for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
            EarningsRepository.Day d = byDate.get(day);
            Money gross = d == null ? Money.ZERO : d.gross();
            int percent = max.signum() == 0 ? 0 : gross.getAmount().multiply(java.math.BigDecimal.valueOf(100))
                    .divide(max, 0, java.math.RoundingMode.HALF_UP).intValue();
            bars.add(new DayBar(day, d == null ? 0 : d.orders(), gross, percent));
        }
        return bars;
    }

    /** One day's bar: date, completed orders, sales and height (percent of the busiest day). */
    public record DayBar(LocalDate date, long orders, Money gross, int percent) {
        public LocalDate getDate() {
            return date;
        }

        public long getOrders() {
            return orders;
        }

        public Money getGross() {
            return gross;
        }

        public int getPercent() {
            return percent;
        }

        public String getLabel() {
            return date.getDayOfMonth() + "/" + date.getMonthValue();
        }

        /** Height rounded to 5% steps (5-100) for the CSS classes h5 ... h100; inline styles are blocked by the CSP. */
        public int getStep() {
            return Math.max(5, Math.min(100, (int) Math.round(percent / 5.0) * 5));
        }
    }

    /** Everything the seller's Earnings page shows. */
    public record SellerStatement(YearMonth month, List<Line> lines, Money gross, Money commission, Payment paid,
                                  Money due, BigDecimal currentPercent, List<YearMonth> months, boolean currentMonth) {
        public YearMonth getMonth() {
            return month;
        }

        public List<Line> getLines() {
            return lines;
        }

        public Money getGross() {
            return gross;
        }

        public Money getCommission() {
            return commission;
        }

        public Money getNet() {
            return gross.minusOrZero(commission);
        }

        public Payment getPaid() {
            return paid;
        }

        public Money getDue() {
            return due;
        }

        public BigDecimal getCurrentPercent() {
            return currentPercent;
        }

        public List<YearMonth> getMonths() {
            return months;
        }

        public boolean isCurrentMonth() {
            return currentMonth;
        }
    }

    /** Everything the admin Revenue page shows. */
    public record AdminRevenue(YearMonth month, BigDecimal percent, Sums today, Sums monthTotal, Sums allTime,
                               List<ShopRow> shops, Money received, Money outstanding, List<YearMonth> months) {
        public YearMonth getMonth() {
            return month;
        }

        public BigDecimal getPercent() {
            return percent;
        }

        public Sums getToday() {
            return today;
        }

        public Sums getMonthTotal() {
            return monthTotal;
        }

        public Sums getAllTime() {
            return allTime;
        }

        public List<ShopRow> getShops() {
            return shops;
        }

        public Money getReceived() {
            return received;
        }

        public Money getOutstanding() {
            return outstanding;
        }

        public List<YearMonth> getMonths() {
            return months;
        }
    }

    /** One shop's month: sums, the payment recorded (or null) and what is still owed. */
    public record ShopRow(Sums sums, Payment paid, Money due) {
        public Sums getSums() {
            return sums;
        }

        public Payment getPaid() {
            return paid;
        }

        public Money getDue() {
            return due;
        }
    }
}
