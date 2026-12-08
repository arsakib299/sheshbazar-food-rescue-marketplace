package com.sheshbazar.repository;

import java.time.Instant;

/** What a new shop has already set up (the getting-started checklist on the seller dashboard). */
public interface OnboardingRepository {

    record Progress(boolean logo, boolean hours, boolean product, boolean deal, boolean phone, boolean poster) {
    }

    Progress progress(long shopId, long sellerId);

    /** Records the first time the seller opened the QR poster; later visits change nothing. */
    void markPosterOpened(long shopId, Instant at);
}
