package ee.forgr.audio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class PreloadWorkQueueTest {

    @Test
    public void shutdown_rejectsQueuedCallsAndInvalidatesRunningLoad() throws Exception {
        PreloadWorkQueue queue = new PreloadWorkQueue();
        CountDownLatch loadStarted = new CountDownLatch(1);
        CountDownLatch releaseLoad = new CountDownLatch(1);
        CountDownLatch loadFinished = new CountDownLatch(1);
        AtomicBoolean runningCancelled = new AtomicBoolean(false);
        AtomicBoolean runningPublished = new AtomicBoolean(false);
        AtomicBoolean queuedRan = new AtomicBoolean(false);
        AtomicInteger queuedRejected = new AtomicInteger(0);

        assertTrue(
            queue.submit(
                (generation) -> {
                    loadStarted.countDown();
                    awaitUninterruptibly(releaseLoad);
                    // Simulates the publish step after a blocking prepare finishes.
                    runningPublished.set(queue.runIfCurrent(generation, () -> {}));
                    loadFinished.countDown();
                },
                () -> runningCancelled.set(true)
            )
        );
        assertTrue(loadStarted.await(5, TimeUnit.SECONDS));
        assertTrue(queue.submit((generation) -> queuedRan.set(true), queuedRejected::incrementAndGet));

        queue.shutdown(false);

        assertEquals("queued call must be rejected by shutdown", 1, queuedRejected.get());
        releaseLoad.countDown();
        assertTrue(loadFinished.await(5, TimeUnit.SECONDS));
        assertFalse("running load must not publish after shutdown", runningPublished.get());
        assertFalse("running task settles through its own path", runningCancelled.get());
        assertFalse(queuedRan.get());
    }

    @Test
    public void temporaryShutdown_acceptsLaterWork() throws Exception {
        PreloadWorkQueue queue = new PreloadWorkQueue();
        queue.shutdown(false);
        CountDownLatch ran = new CountDownLatch(1);
        AtomicBoolean current = new AtomicBoolean(false);
        assertTrue(
            queue.submit(
                (generation) -> {
                    current.set(queue.runIfCurrent(generation, () -> {}));
                    ran.countDown();
                },
                null
            )
        );
        assertTrue(ran.await(5, TimeUnit.SECONDS));
        assertTrue(current.get());
    }

    @Test
    public void permanentShutdown_refusesNewWorkWithoutRecreatingExecutor() {
        PreloadWorkQueue queue = new PreloadWorkQueue();
        assertTrue(queue.submit((generation) -> {}, null));
        queue.shutdown(true);
        AtomicBoolean ran = new AtomicBoolean(false);
        assertFalse(queue.submit((generation) -> ran.set(true), null));
        assertFalse(queue.runIfCurrent(0, () -> ran.set(true)));
        assertFalse(ran.get());
    }

    @Test
    public void callOrRelease_runsCallableOnMainLooperFromWorker() throws Exception {
        AtomicReference<Looper> callableLooper = new AtomicReference<>();
        AtomicReference<Object> result = new AtomicReference<>();
        AtomicReference<Exception> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Thread worker = new Thread(
            () -> {
                try {
                    result.set(
                        PlayerThread.callOrRelease(
                            () -> {
                                callableLooper.set(Looper.myLooper());
                                return "player";
                            },
                            5000,
                            null
                        )
                    );
                } catch (Exception e) {
                    error.set(e);
                } finally {
                    done.countDown();
                }
            },
            PreloadWorkExecutor.THREAD_NAME
        );
        worker.start();
        idleMainUntil(done);

        if (error.get() != null) {
            throw error.get();
        }
        assertEquals("player", result.get());
        assertEquals(Looper.getMainLooper(), callableLooper.get());
    }

    @Test
    public void callOrRelease_releasesResultProducedAfterTimeout() throws Exception {
        AtomicReference<Object> released = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Exception> error = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                PlayerThread.callOrRelease(() -> "late-player", 50, released::set);
            } catch (Exception e) {
                error.set(e);
            } finally {
                done.countDown();
            }
        });
        worker.start();
        // Do not run the main looper until the worker gave up.
        assertTrue(done.await(5, TimeUnit.SECONDS));
        if (error.get() == null) {
            fail("expected timeout");
        }
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("late-player", released.get());
    }

    private static void idleMainUntil(CountDownLatch latch) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (latch.getCount() > 0 && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle();
            latch.await(10, TimeUnit.MILLISECONDS);
        }
        assertEquals(0, latch.getCount());
    }

    private static void awaitUninterruptibly(CountDownLatch latch) {
        boolean interrupted = false;
        while (true) {
            try {
                latch.await();
                break;
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
