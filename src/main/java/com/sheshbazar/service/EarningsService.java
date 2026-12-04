package com.sheshbazar.service;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.CommissionPolicy;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Settlement;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.EarningsRepository;
import com.sheshbazar.repository.EarningsRepository.Line;
import com.sheshbazar.repository.EarningsRepository.Sums;
import com.sheshbazar.util.TimeUtil;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Platform commission: the rate (admin setting), each seller's monthly statement and the admin revenue overview.
 * Months and days are Bangladesh time. Every figure comes from completed orders and the commission fixed on each.
 */
public class EarningsService {
    private final EarningsRepository earnings;
    private final SettingsService settings;
    private final ShopService shopService;
    private final AuditLogRepository audit;
    private final Clock clock;

    public EarningsService(EarningsRepository earnings, SettingsService settings, ShopService shopService,
                           AuditLogRepository audit, Clock clock) {
        this.earnings = earnings;
        this.settings = settings;
        this.shopService = shopService;
        this.audit = audit;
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

    public SellerStatement sellerStatement(long sellerId, YearMonth month) {
        long shopId = shopService.shopOf(sellerId).getId();
        List<Line> lines = earnings.lines(shopId, start(month), end(month));
        Money gross = Money.ZERO;
        Money commission = Money.ZERO;
        Money onlineCollected = Money.ZERO;
        Money onlineCommission = Money.ZERO;
        Money cashCollected = Money.ZERO;
        Money cashCommission = Money.ZERO;
        for (Line l : lines) {
            gross = gross.plus(l.getTotal());
            commission = commission.plus(l.getCommission());
            if (l.getPayment() == com.sheshbazar.model.PaymentType.SIMULATED_ONLINE) {
                onlineCollected = onlineCollected.plus(l.getTotal());
                onlineCommission = onlineCommission.plus(l.getCommission());
            } else {
                cashCollected = cashCollected.plus(l.getTotal());
                cashCommission = cashCommission.plus(l.getCommission());
            }
        }
        return new SellerStatement(month, lines, gross, commission,
                new Settlement(onlineCollected, onlineCommission, cashCollected, cashCommission),
                settings.commissionPercent(), recentMonths());
    }

    public AdminRevenue adminRevenue(YearMonth month) {
        LocalDate today = clock.instant().atZone(TimeUtil.DHAKA).toLocalDate();
        Instant dayStart = today.atStartOfDay(TimeUtil.DHAKA).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(TimeUtil.DHAKA).toInstant();
        Sums monthSums = earnings.total(start(month), end(month));
        return new AdminRevenue(month, settings.commissionPercent(),
                earnings.total(dayStart, dayEnd), monthSums, earnings.total(null, null),
                earnings.byShop(start(month), end(month)),
                new Settlement(monthSums.onlineCollected(), monthSums.onlineCommission(),
                        monthSums.cashCollected(), monthSums.cashCommission()),
                recentMonths());
    }

    /** Settlement of one shop's sums (for the per-shop table). */
    public static Settlement settlementOf(Sums s) {
        return new Settlement(s.onlineCollected(), s.onlineCommission(), s.cashCollected(), s.cashCommission());
    }

    /** Everything the seller's Earnings page shows. */
    public record SellerStatement(YearMonth month, List<Line> lines, Money gross, Money commission,
                                  Settlement settlement, BigDecimal currentPercent, List<YearMonth> months) {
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

        public Settlement getSettlement() {
            return settlement;
        }

        public BigDecimal getCurrentPercent() {
            return currentPercent;
        }

        public List<YearMonth> getMonths() {
            return months;
        }
    }

    /** Everything the admin Revenue page shows. */
    public record AdminRevenue(YearMonth month, BigDecimal percent, Sums today, Sums monthTotal, Sums allTime,
                               List<Sums> shops, Settlement monthSettlement, List<YearMonth> months) {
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
            return shops.stream().map(s -> new ShopRow(s, settlementOf(s))).toList();
        }

        public Settlement getMonthSettlement() {
            return monthSettlement;
        }

        public List<YearMonth> getMonths() {
            return months;
        }
    }

    /** One shop's sums with its settlement. */
    public record ShopRow(Sums sums, Settlement settlement) {
        public Sums getSums() {
            return sums;
        }

        public Settlement getSettlement() {
            return settlement;
        }
    }

}
