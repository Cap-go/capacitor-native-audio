package ee.forgr.audio;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

final class PlayerThread {

    private PlayerThread() {}

    static void run(PlayerRunnable runnable) throws Exception {
        call(() -> {
            runnable.run();
            return null;
        });
    }

    @SuppressWarnings("unchecked")
    static <T> T call(PlayerCallable<T> callable) throws Exception {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return callable.call();
        }

        final CountDownLatch latch = new CountDownLatch(1);
        final Object[] result = new Object[1];
        final Exception[] error = new Exception[1];

        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                result[0] = callable.call();
            } catch (Exception e) {
                error[0] = e;
            } finally {
                latch.countDown();
            }
        });

        try {
            if (!latch.await(2, TimeUnit.SECONDS)) {
                throw new Exception("Timed out waiting for ExoPlayer operation on main thread");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Exception("Interrupted waiting for ExoPlayer operation on main thread", e);
        }

        if (error[0] != null) {
            throw error[0];
        }

        return (T) result[0];
    }

    /**
     * Runs {@code callable} on the main looper and waits up to {@code timeoutMs} for its result.
     * If the wait times out, the result produced later on the main thread is passed to {@code releaser}
     * so it is not leaked.
     */
    @SuppressWarnings("unchecked")
    static <T> T callOrRelease(PlayerCallable<T> callable, long timeoutMs, ResultReleaser<T> releaser) throws Exception {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return callable.call();
        }

        final CountDownLatch latch = new CountDownLatch(1);
        final Object[] result = new Object[1];
        final Exception[] error = new Exception[1];
        final AtomicBoolean abandoned = new AtomicBoolean(false);

        new Handler(Looper.getMainLooper()).post(() -> {
            if (abandoned.get()) {
                // The waiter already gave up before this ran: do not build a player nobody will use.
                return;
            }
            T value = null;
            try {
                value = callable.call();
            } catch (Exception e) {
                error[0] = e;
            }
            synchronized (abandoned) {
                if (abandoned.get()) {
                    if (value != null && releaser != null) {
                        try {
                            releaser.release(value);
                        } catch (Exception e) {
                            Log.w("NativeAudio", "Failed to release abandoned main thread result", e);
                        }
                    }
                    return;
                }
                result[0] = value;
                latch.countDown();
            }
        });

        boolean completed;
        try {
            completed = latch.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            completed = false;
        }
        synchronized (abandoned) {
            if (!completed && latch.getCount() > 0) {
                abandoned.set(true);
                throw new Exception("Timed out waiting for player creation on main thread");
            }
        }

        if (error[0] != null) {
            throw error[0];
        }
        return (T) result[0];
    }

    interface ResultReleaser<T> {
        void release(T value) throws Exception;
    }

    interface PlayerRunnable {
        void run() throws Exception;
    }

    interface PlayerCallable<T> {
        T call() throws Exception;
    }
}
