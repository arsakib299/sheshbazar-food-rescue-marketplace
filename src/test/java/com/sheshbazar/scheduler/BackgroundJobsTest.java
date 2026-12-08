package com.sheshbazar.scheduler;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** One failing job (even with an Error such as running out of memory) never stops the other jobs or later runs. */
class BackgroundJobsTest {

    @Test
    void failingJobsDoNotStopTheOthers() {
        AtomicInteger ran = new AtomicInteger();
        List<String> failed = new ArrayList<>();
        try (BackgroundJobs jobs = new BackgroundJobs(List.of(
                new BackgroundJobs.NamedJob("boom", () -> { throw new IllegalStateException("x"); }),
                new BackgroundJobs.NamedJob("oom", () -> { throw new OutOfMemoryError("test"); }),
                new BackgroundJobs.NamedJob("ok", ran::incrementAndGet)))) {
            jobs.onFailure((name, e) -> failed.add(name));
            jobs.runNow();
            jobs.runNow();
        }
        assertEquals(2, ran.get(), "the healthy job ran both times");
        assertEquals(List.of("boom", "oom", "boom", "oom"), failed);
    }
}
