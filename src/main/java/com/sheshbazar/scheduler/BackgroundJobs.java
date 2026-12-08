package com.sheshbazar.scheduler;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Multithreading: the application's single ScheduledExecutorService. It runs the expiry scan, alert
 * creation and reservation-hold release on one background thread, so jobs never overlap each other.
 */
public class BackgroundJobs implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(BackgroundJobs.class.getName());

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "sheshbazar-scheduler");
        t.setDaemon(true);
        return t;
    });
    private final List<NamedJob> jobs;

    private volatile java.util.function.BiConsumer<String, RuntimeException> onFailure = (name, e) -> { };

    public BackgroundJobs(List<NamedJob> jobs) {
        this.jobs = List.copyOf(jobs);
    }

    /** Called when a job throws (e.g. to e-mail the admin); must not throw itself. */
    public void onFailure(java.util.function.BiConsumer<String, RuntimeException> handler) {
        this.onFailure = handler;
    }

    public void start(int intervalSeconds) {
        executor.scheduleWithFixedDelay(this::runAll, 5, intervalSeconds, TimeUnit.SECONDS);
    }

    /** Runs every job now on the scheduler thread and waits (used after the demo clock jumps). */
    public void runNow() {
        try {
            executor.submit(this::runAll).get(60, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            LOG.log(Level.WARNING, "Immediate job run failed", e);
        }
    }

    private void runAll() {
        for (NamedJob job : jobs) {
            try {
                job.task().run();
            } catch (RuntimeException | Error e) {
                // A failing job must never kill the scheduler thread: an exception (or an Error such as running out of
                // memory) escaping here would silently cancel every future run, e.g. expired food would stay on sale.
                LOG.log(Level.WARNING, "Background job failed: " + job.name(), e);
                try {
                    onFailure.accept(job.name(), e instanceof RuntimeException r ? r : new IllegalStateException(e));
                } catch (RuntimeException ignored) {
                    // alerting must never stop the jobs
                }
            }
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
        try {
            executor.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** A job with a name for logging. */
    public record NamedJob(String name, Runnable task) {
    }
}
