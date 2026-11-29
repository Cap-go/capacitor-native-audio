package ee.forgr.audio;

import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single-thread executor used for blocking local audio prepare work (MediaPlayer.prepare).
 */
final class PreloadWorkExecutor {

    static final String THREAD_NAME = "NativeAudio-preload";

    private PreloadWorkExecutor() {}

    static ExecutorService newExecutor() {
        return Executors.newSingleThreadExecutor(
            runnable -> {
                Thread thread = new Thread(runnable, THREAD_NAME);
                thread.setDaemon(true);
                return thread;
            }
        );
    }

    static boolean isMainLooperThread() {
        Looper main = Looper.getMainLooper();
        return main != null && main == Looper.myLooper();
    }
}