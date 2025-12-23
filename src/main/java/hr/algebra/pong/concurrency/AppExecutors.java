package hr.algebra.pong.concurrency;

import java.util.concurrent.*;

public final class AppExecutors {

    // IO___:: TCP/RMI/XML read/write (za u pozadini)
    private static final ExecutorService IO_POOL =
            Executors.newFixedThreadPool(4, r -> {
                Thread t = new Thread(r);
                t.setDaemon(true);
                t.setName("pong-io-" + t.getId());
                return t;
            });

    // Scheduler: f-rate polling (bez timeline-a)
    private static final ScheduledExecutorService SCHEDULER =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r);
                t.setDaemon(true);
                t.setName("pong-scheduler");
                return t;
            });

    private AppExecutors() {}

    public static ExecutorService io() {
        return IO_POOL;
    }

    public static ScheduledExecutorService scheduler() {
        return SCHEDULER;
    }

    public static void shutdown() {
        IO_POOL.shutdownNow();
        SCHEDULER.shutdownNow();
    }
}
