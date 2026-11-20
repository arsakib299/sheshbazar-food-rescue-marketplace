package com.sheshbazar.repository;

import com.sheshbazar.model.Report;
import com.sheshbazar.model.ReportStatus;

import java.util.List;

public interface ReportRepository {

    /** Returns false if this customer already reported this listing. */
    boolean insertIfAbsent(Report report);

    List<Report> findOpenByListing(long listingId);

    void closeAllForListing(long listingId, ReportStatus status);
}
