package com.sheshbazar.model;

/**
 * How reliable a shop is, 0 to 100, from its last six months (value object).
 *
 * <p>60% ratings: a Bayesian average, i.e. the shop's ratings plus 5 imaginary ratings of
 * 4, so one perfect or one bad rating never decides the score.<br>
 * 40% solved problems: only cases decided against the shop count (as on other marketplaces), by different customers.
 * A problem the shop solved costs nothing. No score is shown before 5 collected orders.
 */
public record TrustScore(int completedOrders, int ratingCount, double ratingAverage, int unsolvedProblems, int solvedProblems) {
    static final double PRIOR_RATING = 4.0;
    static final int PRIOR_COUNT = 5;
    static final int MIN_ORDERS = 5;
    private static final double RATING_WEIGHT = 0.6;

    public enum Level {
        EXCELLENT, GOOD, FAIR, LOW
    }

    /** True when there are enough collected orders to say something fair. */
    public boolean isKnown() {
        return completedOrders >= MIN_ORDERS;
    }

    /** Rating part, 0 to 100. */
    public int getRatingPart() {
        double average = (ratingAverage * ratingCount + PRIOR_RATING * PRIOR_COUNT) / (ratingCount + PRIOR_COUNT);
        return (int) Math.round(average / 5 * 100);
    }

    /** Problem part, 0 to 100: one unsolved problem weighs less for a shop with many collected orders. */
    public int getProblemPart() {
        double loss = 10.0 * unsolvedProblems / (completedOrders + 20);
        return (int) Math.round(100 * (1 - Math.min(1, loss)));
    }

    public int getScore() {
        return (int) Math.round(RATING_WEIGHT * getRatingPart() + (1 - RATING_WEIGHT) * getProblemPart());
    }

    public Level getLevel() {
        int s = getScore();
        return s >= 90 ? Level.EXCELLENT : s >= 75 ? Level.GOOD : s >= 60 ? Level.FAIR : Level.LOW;
    }

    public int getCompletedOrders() {
        return completedOrders;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    public int getUnsolvedProblems() {
        return unsolvedProblems;
    }

    public int getSolvedProblems() {
        return solvedProblems;
    }

    public int getMinOrders() {
        return MIN_ORDERS;
    }
}
