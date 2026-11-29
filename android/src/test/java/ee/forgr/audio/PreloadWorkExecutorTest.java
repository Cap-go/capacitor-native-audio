package ee.forgr.audio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class PreloadWorkExecutorTest {

    @Test
    public void newExecutor_usesNamedDaemonPreloadThread() throws Exception {
        ExecutorService executor = PreloadWorkExecutor.newExecutor();
        try {
            final String[] threadName = new String[1];
            CountDownLatch latch = new CountDownLatch(1);
            executor.execute(
                () -> {
                    Thread current = Thread.currentThread();
                    threadName[0] = current.getName();
                    assertTrue(current.isDaemon());
                    latch.countDown();
                }
            );
            assertTrue(latch.await(5, TimeUnit.SECONDS));
            assertEquals(PreloadWorkExecutor.THREAD_NAME, threadName[0]);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    public void preloadWork_doesNotRunOnMainLooper() throws Exception {
        ExecutorService executor = PreloadWorkExecutor.newExecutor();
        try {
            final boolean[] onMain = new boolean[1];
            CountDownLatch latch = new CountDownLatch(1);
            executor.execute(
                () -> {
                    onMain[0] = PreloadWorkExecutor.isMainLooperThread();
                    latch.countDown();
                }
            );
            assertTrue(latch.await(5, TimeUnit.SECONDS));
            assertFalse(onMain[0]);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    public void preloadWork_preservesFifoOrder() throws Exception {
        ExecutorService executor = PreloadWorkExecutor.newExecutor();
        try {
            List<Integer> order = Collections.synchronizedList(new ArrayList<>());
            CountDownLatch latch = new CountDownLatch(3);
            for (int index = 0; index < 3; index++) {
                final int taskIndex = index;
                executor.execute(
                    () -> {
                        order.add(taskIndex);
                        latch.countDown();
                    }
                );
            }
            assertTrue(latch.await(5, TimeUnit.SECONDS));
            assertEquals(Arrays.asList(0, 1, 2), order);
        } finally {
            executor.shutdownNow();
        }
    }
}