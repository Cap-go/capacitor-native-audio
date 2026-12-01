package ee.forgr.audio;

import android.util.Log;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;

/**
 * Serial background queue for blocking preload work, with lifecycle invalidation.
 *
 * <p>Every accepted task captures the current generation. {@link #shutdown(boolean)} bumps the generation,
 * so work that is already running can detect that it is stale through {@link #runIfCurrent(long, Runnable)}.
 * Tasks still waiting in the queue are drained and their cancellation callbacks run, so no caller is left pending.
 * A permanent shutdown (activity destroyed) refuses later submissions instead of creating a new executor.
 */
final class PreloadWorkQueue {

    private static final String TAG = "NativeAudio";

    interface Work {
        void run(long generation);
    }

    private final Object lock = new Object();
    private ExecutorService executor;
    private boolean destroyed;
    private long generation;

    private final class Task implements Runnable {

        private final Work work;
        private final Runnable onCancelled;
        private final long taskGeneration;

        Task(Work work, Runnable onCancelled, long taskGeneration) {
            this.work = work;
            this.onCancelled = onCancelled;
            this.taskGeneration = taskGeneration;
        }

        @Override
        public void run() {
            work.run(taskGeneration);
        }

        void cancel() {
            if (onCancelled == null) {
                return;
            }
            try {
                onCancelled.run();
            } catch (Exception e) {
                Log.e(TAG, "Error rejecting cancelled preload task", e);
            }
        }
    }

    /**
     * Queues work on the preload thread.
     *
     * @return false when the queue was permanently shut down or the executor refused the task; the caller must settle its call.
     */
    boolean submit(Work work, Runnable onCancelled) {
        synchronized (lock) {
            if (destroyed) {
                return false;
            }
            if (executor == null || executor.isShutdown()) {
                executor = PreloadWorkExecutor.newExecutor();
            }
            try {
                executor.execute(new Task(work, onCancelled, generation));
                return true;
            } catch (RejectedExecutionException e) {
                Log.e(TAG, "Preload executor rejected task", e);
                return false;
            }
        }
    }

    /** True when no shutdown happened since {@code taskGeneration} was captured. */
    boolean isCurrent(long taskGeneration) {
        synchronized (lock) {
            return !destroyed && taskGeneration == generation;
        }
    }

    /**
     * Runs {@code action} only if no shutdown happened since {@code taskGeneration} was captured.
     * The check and the action are serialized with {@link #shutdown(boolean)}.
     */
    boolean runIfCurrent(long taskGeneration, Runnable action) {
        synchronized (lock) {
            if (destroyed || taskGeneration != generation) {
                return false;
            }
            action.run();
            return true;
        }
    }

    /**
     * Invalidates running work, stops the executor and runs the cancellation callback of every queued task.
     *
     * @param permanent true when the plugin is destroyed and must not accept new work.
     */
    void shutdown(boolean permanent) {
        List<Runnable> drained = Collections.emptyList();
        synchronized (lock) {
            generation++;
            if (permanent) {
                destroyed = true;
            }
            if (executor != null) {
                drained = executor.shutdownNow();
                executor = null;
            }
        }
        for (Runnable runnable : drained) {
            if (runnable instanceof Task) {
                ((Task) runnable).cancel();
            }
        }
    }
}
