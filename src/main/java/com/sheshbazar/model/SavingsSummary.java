package com.sheshbazar.model;

/** Totals over COMPLETED pickups only: money saved, items rescued and number of pickups. */
public record SavingsSummary(Money savings, long itemsRescued, long completedOrders) {

    public static final SavingsSummary EMPTY = new SavingsSummary(Money.ZERO, 0, 0);

    public Money getSavings() {
        return savings;
    }

    public long getItemsRescued() {
        return itemsRescued;
    }

    public long getCompletedOrders() {
        return completedOrders;
    }
}
