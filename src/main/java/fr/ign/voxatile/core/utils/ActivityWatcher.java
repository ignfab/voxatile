package fr.ign.voxatile.core.utils;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public class ActivityWatcher implements AutoCloseable {
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final Duration warnAfterDuration;
    private final Duration checkInterval;
    private final Supplier<String> inactivityWarning;

    private ScheduledFuture<?> task;
    private Instant lastActivity;
    private String lastWarning;

    public ActivityWatcher(Duration warnAfterDuration, Duration checkInterval, Supplier<String> inactivityWarning) {
        this.warnAfterDuration = warnAfterDuration;
        this.checkInterval = checkInterval;
        this.inactivityWarning = inactivityWarning;
    }

    public void start() {
        stop();
        activity();
        task = executor.scheduleAtFixedRate(this::check, warnAfterDuration.toMillis(), checkInterval.toMillis(), TimeUnit.MILLISECONDS);
    }

    private void check() {
        if (lastActivity != null && Duration.between(lastActivity, Instant.now()).compareTo(warnAfterDuration) > 0)
            warn();
    }

    private void warn() {
        String warning = inactivityWarning.get();
        if (lastWarning == null || !lastWarning.equals(warning)) {
            lastWarning = warning;
            log(warning);
        }
    }

    public void stop() {
        if (task != null) {
            task.cancel(true);
            task = null;
        }
        lastActivity = null;
        lastWarning = null;
    }

    public void activity() {
        lastActivity = Instant.now();
        lastWarning = null;
    }

    public void log(String message) {
        System.out.println(message);
    }

    public void activityLog(String message) {
        activity();
        log(message);
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}
