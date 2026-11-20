package com.sheshbazar.policy;

/** Business policy: a listing auto-pauses for admin review once it collects {@code threshold} reports. */
public class ReportPausePolicy {
    private final int threshold;

    public ReportPausePolicy(int threshold) {
        if (threshold < 1) {
            throw new IllegalArgumentException("Threshold must be at least 1");
        }
        this.threshold = threshold;
    }

    public boolean shouldPause(int reportCount) {
        return reportCount >= threshold;
    }
}
