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
        AtomicBoolean publishActionRan = new AtomicBoolean(false);
        AtomicBoolean publishGateReturned = new AtomicBoolean(true);
        AtomicBoolean queuedRan = new AtomicBoolean(false);
        AtomicInteger queuedRejected = new AtomicInteger(0);

        try {
            assertTrue(
                queue.submit(
                    (generation) -> {
                        loadStarted.countDown();
                        awaitUninterruptibly(releaseLoad);
                        // Simulates the publish step after a blocking prepare finishes.
                        publishGateReturned.set(queue.runIfCurrent(generation, () -> publishActionRan.set(true)));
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
            assertFalse("stale publish action must not run", publishActionRan.get());
            assertFalse("gate must report the generation as stale", publishGateReturned.get());
            assertFalse("running task settles through its own path", runningCancelled.get());
            assertFalse(queuedRan.get());
        } finally {
            releaseLoad.countDown();
            queue.shutdown(true);
        }
    }

    @Test
    public void temporaryShutdown_acceptsLaterWork() throws Exception {
        PreloadWorkQueue queue = new PreloadWorkQueue();
        queue.shutdown(false);
        try {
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
        } finally {
            // The submit above recreated the executor; stop its worker even if an assertion failed.
            queue.shutdown(true);
        }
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
    public void callOrRelease_skipsCallableWhenWaiterGaveUpBeforeItStarted() throws Exception {
        AtomicBoolean called = new AtomicBoolean(false);
        AtomicReference<Object> released = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Exception> error = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                PlayerThread.callOrRelease(
                    () -> {
                        called.set(true);
                        return "player";
                    },
                    50,
                    released::set
                );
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
        assertFalse("callable must not run after the waiter abandoned it", called.get());
        assertEquals(null, released.get());
    }

    @Test
    public void callOrRelease_releasesResultFinishedAfterTimeout() throws Exception {
        AtomicReference<Object> released = new AtomicReference<>();
        AtomicReference<Thread> workerRef = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Exception> error = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                PlayerThread.callOrRelease(
                    () -> {
                        // Construction has started: only now make the waiter give up (interrupt takes the same
                        // abandon path as the timeout), then finish after it did. The long timeout never expires,
                        // so the ordering does not depend on how fast the test thread services the main looper.
                        workerRef.get().interrupt();
                        assertTrue(done.await(5, TimeUnit.SECONDS));
                        return "late-player";
                    },
                    60_000,
                    released::set
                );
            } catch (Exception e) {
                error.set(e);
            } finally {
                done.countDown();
            }
        });
        workerRef.set(worker);
        worker.start();
        long deadline = System.currentTimeMillis() + 5000;
        // Run the posted callable once it is queued; it blocks until the worker has abandoned the call.
        while (released.get() == null && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(5);
        }
        assertEquals(0, done.getCount());
        if (error.get() == null) {
            fail("expected the waiter to abandon the call");
        }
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
