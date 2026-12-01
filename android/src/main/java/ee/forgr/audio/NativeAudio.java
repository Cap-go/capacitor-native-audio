package ee.forgr.audio;

import static ee.forgr.audio.Constant.ASSET_ID;
import static ee.forgr.audio.Constant.ASSET_PATH;
import static ee.forgr.audio.Constant.AUDIO_CHANNEL_NUM;
import static ee.forgr.audio.Constant.DELAY;
import static ee.forgr.audio.Constant.DURATION;
import static ee.forgr.audio.Constant.ERROR_ASSET_NOT_LOADED;
import static ee.forgr.audio.Constant.ERROR_ASSET_PATH_MISSING;
import static ee.forgr.audio.Constant.ERROR_AUDIO_ASSET_MISSING;
import static ee.forgr.audio.Constant.ERROR_AUDIO_EXISTS;
import static ee.forgr.audio.Constant.ERROR_AUDIO_ID_MISSING;
import static ee.forgr.audio.Constant.FADE_IN;
import static ee.forgr.audio.Constant.FADE_IN_DURATION;
import static ee.forgr.audio.Constant.FADE_OUT;
import static ee.forgr.audio.Constant.FADE_OUT_DURATION;
import static ee.forgr.audio.Constant.FADE_OUT_START_TIME;
import static ee.forgr.audio.Constant.LOOP;
import static ee.forgr.audio.Constant.NOTIFICATION_METADATA;
import static ee.forgr.audio.Constant.OPT_FOCUS_AUDIO;
import static ee.forgr.audio.Constant.PLAY;
import static ee.forgr.audio.Constant.RATE;
import static ee.forgr.audio.Constant.SHOW_NOTIFICATION;
import static ee.forgr.audio.Constant.TIME;
import static ee.forgr.audio.Constant.VOLUME;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.util.Log;
import androidx.annotation.RequiresApi;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.media3.common.util.UnstableApi;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@UnstableApi
@CapacitorPlugin(
    name = "NativeAudio",
    permissions = {
        @Permission(strings = { Manifest.permission.MODIFY_AUDIO_SETTINGS }),
        @Permission(strings = { Manifest.permission.WRITE_EXTERNAL_STORAGE }),
        @Permission(strings = { Manifest.permission.READ_PHONE_STATE })
    }
)
public class NativeAudio extends Plugin implements AudioManager.OnAudioFocusChangeListener {

    private final String pluginVersion = "";

    public static final String TAG = "NativeAudio";
    private static final Logger logger = new Logger(TAG);
    public static boolean debugEnabled = false;

    private static ConcurrentHashMap<String, AudioAsset> audioAssetList = new ConcurrentHashMap<>();
    private static CopyOnWriteArrayList<AudioAsset> resumeList;
    private AudioManager audioManager;
    private boolean audioFocusRequested = false;
    private int originalAudioMode = AudioManager.MODE_INVALID;

    private final Map<String, PluginCall> pendingDurationCalls = new ConcurrentHashMap<>();
    private final Map<String, Handler> pendingPlayHandlers = new ConcurrentHashMap<>();
    private final Map<String, Runnable> pendingPlayRunnables = new ConcurrentHashMap<>();
    private final Map<String, JSObject> audioData = new ConcurrentHashMap<>();
    private final Map<String, Integer> playbackStateByAssetId = new ConcurrentHashMap<>();
    private final Object playbackQueueLock = new Object();
    private final List<JSObject> playbackQueueItems = new ArrayList<>();
    private int playbackQueueIndex = -1;
    private String repeatMode = QueuePlayback.REPEAT_NONE;
    private final Set<String> suppressQueueAdvance = ConcurrentHashMap.newKeySet();
    private double configuredProgressIntervalSec = 0.5d;
    private final Map<String, Long> lastProgressEmitMsByAsset = new ConcurrentHashMap<>();

    // Notification center support
    private boolean showNotification = false;
    private Map<String, Map<String, String>> notificationMetadataMap = new ConcurrentHashMap<>();
    private MediaSessionCompat mediaSession;
    private String currentlyPlayingAssetId;
    private static final int MAX_NOTIFICATION_ARTWORK_SIZE = 512;
    private static final int ARTWORK_CONNECT_TIMEOUT_MS = 10000;
    private static final int ARTWORK_READ_TIMEOUT_MS = 15000;
    private static final int MAX_ARTWORK_DOWNLOAD_BYTES = 20 * 1024 * 1024;
    private double seekBackwardSeconds = MediaControlOptions.DEFAULT_SEEK_SECONDS;
    private double seekForwardSeconds = MediaControlOptions.DEFAULT_SEEK_SECONDS;
    private boolean foregroundServiceStarted = false;
    private boolean loggedForegroundPermissionGap = false;

    // Track playOnce assets for automatic cleanup
    private Set<String> playOnceAssets = new HashSet<>();

    // Background playback support
    private boolean backgroundPlayback = false;

    private static final String ERROR_PRELOAD_CANCELLED = "Preload cancelled because the plugin was deinitialized";
    private static final long STREAM_PLAYER_CREATE_TIMEOUT_MS = 10000;

    private final PreloadWorkQueue preloadWorkQueue = new PreloadWorkQueue();
    // Asset IDs whose load is in progress (preload worker or queue preload), so two loaders cannot claim the same ID.
    // Each entry is owned by one loader; a preload reservation from an invalidated generation can be taken over.
    private final ConcurrentHashMap<String, AssetReservation> pendingAssetIds = new ConcurrentHashMap<>();

    private static final class AssetReservation {

        // Queue loads run synchronously on the UI thread and are not invalidated by deinit.
        static final long QUEUE_GENERATION = -1L;

        final long generation;

        AssetReservation(long generation) {
            this.generation = generation;
        }
    }

    /**
     * Initializes plugin runtime state by obtaining the system {@link AudioManager}, preparing the asset map,
     * and recording the device's original audio mode without requesting audio focus.
     */
    @Override
    public void load() {
        super.load();

        this.audioManager = (AudioManager) this.getActivity().getSystemService(Context.AUDIO_SERVICE);

        audioAssetList = new ConcurrentHashMap<>();

        // Store the original audio mode but don't request focus yet
        if (this.audioManager != null) {
            originalAudioMode = this.audioManager.getMode();
        }
    }

    @Override
    public void onAudioFocusChange(int focusChange) {
        try {
            if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                // Pause playback - temporary loss
                for (AudioAsset audio : audioAssetList.values()) {
                    if (audio.isPlaying()) {
                        audio.pause();
                        updateTrackedPlaybackState(audio.getAssetId(), PlaybackStateCompat.STATE_PAUSED);
                        resumeList.add(audio);
                    }
                }
                syncCurrentPlaybackState("audioFocusLossTransient");
            } else if (focusChange == AudioManager.AUDIOFOCUS_GAIN) {
                // Resume playback
                if (resumeList != null) {
                    while (!resumeList.isEmpty()) {
                        AudioAsset audio = resumeList.remove(0);
                        audio.resume();
                        updateTrackedPlaybackState(audio.getAssetId(), PlaybackStateCompat.STATE_PLAYING);
                    }
                }
                syncCurrentPlaybackState("audioFocusGain");
            } else if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
                // Stop playback - permanent loss
                String stoppedAssetId = currentlyPlayingAssetId;
                for (AudioAsset audio : audioAssetList.values()) {
                    audio.stop();
                    updateTrackedPlaybackState(audio.getAssetId(), PlaybackStateCompat.STATE_STOPPED);
                }
                audioManager.abandonAudioFocus(this);
                if (isStringValid(stoppedAssetId)) {
                    clearNotification();
                    currentlyPlayingAssetId = null;
                    notifyPlaybackState(stoppedAssetId, "audioFocusLoss");
                }
            }
        } catch (Exception ex) {
            Log.e(TAG, "Error handling audio focus change", ex);
        }
    }

    @Override
    protected void handleOnDestroy() {
        preloadWorkQueue.shutdown(true);
        super.handleOnDestroy();
    }

    @Override
    protected void handleOnPause() {
        super.handleOnPause();

        // Skip automatic pause when background playback is enabled
        if (backgroundPlayback) {
            Log.d(TAG, "Background playback enabled - skipping automatic pause");
            return;
        }

        try {
            if (audioAssetList != null) {
                for (Map.Entry<String, AudioAsset> entry : audioAssetList.entrySet()) {
                    AudioAsset audio = entry.getValue();

                    if (audio != null) {
                        boolean wasPlaying = audio.pause();

                        if (wasPlaying) {
                            updateTrackedPlaybackState(entry.getKey(), PlaybackStateCompat.STATE_PAUSED);
                            resumeList.add(audio);
                        }
                    }
                }
            }
            syncCurrentPlaybackState("appPause");
        } catch (Exception ex) {
            Log.d(TAG, "Exception caught while listening for handleOnPause: " + ex.getLocalizedMessage());
        }
    }

    @Override
    protected void handleOnResume() {
        super.handleOnResume();

        // Skip automatic resume when background playback is enabled
        if (backgroundPlayback) {
            Log.d(TAG, "Background playback enabled - skipping automatic resume");
            return;
        }

        try {
            if (resumeList != null) {
                while (!resumeList.isEmpty()) {
                    AudioAsset audio = resumeList.remove(0);

                    if (audio != null) {
                        audio.resume();
                        updateTrackedPlaybackState(audio.getAssetId(), PlaybackStateCompat.STATE_PLAYING);
                    }
                }
            }
            syncCurrentPlaybackState("appResume");
        } catch (Exception ex) {
            Log.d(TAG, "Exception caught while listening for handleOnResume: " + ex.getLocalizedMessage());
        }
    }

    @PluginMethod
    public void setDebugMode(PluginCall call) {
        boolean enabled = Boolean.TRUE.equals(call.getBoolean("enabled", false));
        debugEnabled = enabled;
        if (enabled) {
            logger.info("Debug mode enabled");
        }
        call.resolve();
    }

    @PluginMethod
    public void configure(PluginCall call) {
        initSoundPool();

        if (this.audioManager == null) {
            call.resolve();
            return;
        }

        // Save original audio mode if not already saved
        if (originalAudioMode == AudioManager.MODE_INVALID) {
            originalAudioMode = this.audioManager.getMode();
        }

        boolean focus = call.getBoolean(OPT_FOCUS_AUDIO, false);
        boolean background = call.getBoolean("background", false);
        this.showNotification = call.getBoolean(SHOW_NOTIFICATION, false);
        this.backgroundPlayback = call.getBoolean("backgroundPlayback", false);
        if (call.getData().has("seekBackwardSeconds")) {
            this.seekBackwardSeconds = MediaControlOptions.normalizeSeekSeconds(call.getDouble("seekBackwardSeconds"));
        }
        if (call.getData().has("seekForwardSeconds")) {
            this.seekForwardSeconds = MediaControlOptions.normalizeSeekSeconds(call.getDouble("seekForwardSeconds"));
        }
        Double progressInterval = call.getDouble("progressInterval");
        if (progressInterval != null && progressInterval > 0) {
            configuredProgressIntervalSec = progressInterval;
        }

        try {
            if (focus) {
                // Request audio focus for playback with ducking
                int result = this.audioManager.requestAudioFocus(
                    this,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                ); // Allow other audio to play quietly
                audioFocusRequested = true;
            } else if (audioFocusRequested) {
                this.audioManager.abandonAudioFocus(this);
                audioFocusRequested = false;
            }

            if (background) {
                // Set playback to continue in background
                this.audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
            } else {
                this.audioManager.setMode(AudioManager.MODE_NORMAL);
            }

            if (this.showNotification) {
                setupMediaSession();
                createNotificationChannel();
            }
        } catch (Exception ex) {
            Log.e(TAG, "Error configuring audio", ex);
        }

        if (!this.backgroundPlayback && foregroundServiceStarted && getContext() != null) {
            AudioPlaybackService.stop(getContext());
            foregroundServiceStarted = false;
            if (this.showNotification && isStringValid(currentlyPlayingAssetId)) {
                updateNotification(currentlyPlayingAssetId);
            }
        }

        call.resolve();
    }

    @PluginMethod
    public void isPreloaded(final PluginCall call) {
        new Thread(
            new Runnable() {
                @Override
                public void run() {
                    initSoundPool();

                    String audioId = call.getString(ASSET_ID);

                    if (!isStringValid(audioId)) {
                        call.reject(ERROR_AUDIO_ID_MISSING + " - " + audioId);
                        return;
                    }
                    call.resolve(new JSObject().put("found", audioAssetList.containsKey(audioId)));
                }
            }
        )
            .start();
    }

    /**
     * Initiates preloading of an audio asset described by the plugin call.
     *
     * @param call the PluginCall containing preload options (for example `assetId`, `assetPath`, `isUrl`, `isComplex`, headers, and optional notification metadata); the call will be resolved or rejected when the preload operation completes.
     */
    @PluginMethod
    public void preload(final PluginCall call) {
        submitPreloadWork(call, (generation) -> {
            try {
                preloadAsset(call, generation);
            } catch (Exception ex) {
                Log.e(TAG, "Unexpected error in preload background task", ex);
                call.reject("Preload failed: " + ex.getMessage());
            }
        });
    }

    /**
     * Play an audio asset a single time and automatically remove its resources when finished.
     *
     * <p>Preloads the specified asset, optionally starts playback immediately, and ensures the
     * asset is unloaded and any associated notification metadata are cleared after completion or on
     * error. Supports local file paths and remote URLs, HLS streams when available, custom HTTP
     * headers for remote requests, and optional deletion of local source files after playback.
     *
     * @param call Capacitor PluginCall containing options:
     * <ul>
     *   <li><code>assetPath</code> (required): path or URL to the audio file;</li>
     *   <li><code>volume</code> (optional): playback volume (0.1–1.0), default 1.0;</li>
     *   <li><code>isUrl</code> (optional): treat <code>assetPath</code> as a URL when true, default false;</li>
     *   <li><code>autoPlay</code> (optional): start playback immediately when true, default true;</li>
     *   <li><code>deleteAfterPlay</code> (optional): delete the local file after playback when true, default false;</li>
     *   <li><code>headers</code> (optional): JS object of HTTP headers for remote requests;</li>
     *   <li><code>notificationMetadata</code> (optional): object with <code>title</code>, <code>artist</code>,
     *       <code>album</code>, <code>artworkUrl</code> for notification display.</li>
     * </ul>
     */
    @PluginMethod
    public void playOnce(final PluginCall call) {
        submitPreloadWork(call, (generation) -> runPlayOnce(call, generation));
    }

    private void runPlayOnce(final PluginCall call, final long generation) {
        try {
            initSoundPool();

            final String assetId = "playOnce_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);

            String assetPath = call.getString("assetPath");
            if (!isStringValid(assetPath)) {
                call.reject("Asset Path is missing - " + assetPath);
                return;
            }

            final boolean autoPlay = call.getBoolean("autoPlay", true);
            final boolean deleteAfterPlay = call.getBoolean("deleteAfterPlay", false);
            float volume = call.getFloat(VOLUME, 1F);
            boolean isLocalUrl = call.getBoolean("isUrl", false);
            int audioChannelNum = 1;

            playOnceAssets.add(assetId);

            JSObject metadata = call.getObject(NOTIFICATION_METADATA);
            if (metadata != null) {
                Map<String, String> metadataMap = new HashMap<>();
                if (metadata.has("title")) metadataMap.put("title", metadata.getString("title"));
                if (metadata.has("artist")) metadataMap.put("artist", metadata.getString("artist"));
                if (metadata.has("album")) metadataMap.put("album", metadata.getString("album"));
                if (metadata.has("artworkUrl")) metadataMap.put("artworkUrl", metadata.getString("artworkUrl"));
                if (!metadataMap.isEmpty()) {
                    notificationMetadataMap.put(assetId, metadataMap);
                }
            }

            try {
                if (audioAssetList.containsKey(assetId)) {
                    call.reject(ERROR_AUDIO_EXISTS + " - " + assetId);
                    return;
                }

                JSObject headersObj = call.getObject("headers");
                final AudioAsset asset = loadAudioAsset(assetId, assetPath, isLocalUrl, volume, audioChannelNum, headersObj);
                // Published only in the generation-gated UI continuation below, so the deinit stop loop never sees
                // (and never emits complete for) a one-shot whose playOnce() is about to be rejected as cancelled.
                if (!preloadWorkQueue.isCurrent(generation)) {
                    // deinitPlugin() or onDestroy ran while this asset was preparing: drop it instead of publishing it.
                    releaseCancelledPlayOnce(assetId, asset);
                    call.reject(ERROR_PRELOAD_CANCELLED);
                    return;
                }

                final String filePathToDelete = (deleteAfterPlay && assetPath.startsWith("file://")) ? assetPath : null;

                asset.setCompletionListener(
                    new AudioCompletionListener() {
                        @Override
                        public void onCompletion(String completedAssetId) {
                            dispatchComplete(completedAssetId);

                            getActivity().runOnUiThread(() -> {
                                try {
                                    AudioAsset assetToUnload = audioAssetList.get(assetId);
                                    if (assetToUnload != null) {
                                        assetToUnload.unload();
                                        audioAssetList.remove(assetId);
                                    }
                                    clearTrackedPlaybackState(assetId);
                                    playOnceAssets.remove(assetId);
                                    notificationMetadataMap.remove(assetId);

                                    if (assetId.equals(currentlyPlayingAssetId)) {
                                        clearNotification();
                                        currentlyPlayingAssetId = null;
                                    }

                                    if (filePathToDelete != null) {
                                        try {
                                            File fileToDelete = new File(URI.create(filePathToDelete));
                                            if (fileToDelete.exists() && fileToDelete.delete()) {
                                                Log.d(TAG, "Deleted file after playOnce: " + filePathToDelete);
                                            }
                                        } catch (Exception e) {
                                            Log.e(TAG, "Error deleting file after playOnce: " + filePathToDelete, e);
                                        }
                                    }
                                } catch (Exception e) {
                                    Log.e(TAG, "Error during playOnce cleanup: " + e.getMessage());
                                }
                            });
                        }
                    }
                );

                getActivity().runOnUiThread(() -> {
                    try {
                        final Exception[] startError = new Exception[1];
                        // Serialized with deinit/destroy: a stale continuation never starts playback after teardown.
                        boolean current = preloadWorkQueue.runIfCurrent(generation, () -> {
                            audioAssetList.put(assetId, asset);
                            if (!autoPlay) {
                                return;
                            }
                            try {
                                asset.play(0.0);
                                updateTrackedPlaybackState(assetId, PlaybackStateCompat.STATE_PLAYING);
                                if (showNotification) {
                                    currentlyPlayingAssetId = assetId;
                                    updateNotification(assetId);
                                }
                                notifyPlaybackState(assetId, "playOnce");
                            } catch (Exception ex) {
                                startError[0] = ex;
                            }
                        });
                        if (!current) {
                            releaseCancelledPlayOnce(assetId, asset);
                            call.reject(ERROR_PRELOAD_CANCELLED);
                            return;
                        }
                        if (startError[0] != null) {
                            throw startError[0];
                        }

                        JSObject result = new JSObject();
                        result.put(ASSET_ID, assetId);
                        call.resolve(result);
                    } catch (Exception ex) {
                        playOnceAssets.remove(assetId);
                        notificationMetadataMap.remove(assetId);
                        AudioAsset failedAsset = audioAssetList.get(assetId);
                        if (failedAsset != null) {
                            try {
                                failedAsset.unload();
                            } catch (Exception unloadEx) {
                                Log.e(TAG, "Failed to unload playOnce asset after playback error", unloadEx);
                            }
                            audioAssetList.remove(assetId);
                        }
                        clearTrackedPlaybackState(assetId);
                        call.reject("Failed to start playOnce playback: " + ex.getMessage());
                    }
                });
            } catch (Exception ex) {
                playOnceAssets.remove(assetId);
                notificationMetadataMap.remove(assetId);
                AudioAsset failedAsset = audioAssetList.get(assetId);
                if (failedAsset != null) {
                    failedAsset.unload();
                    audioAssetList.remove(assetId);
                }
                clearTrackedPlaybackState(assetId);
                if (!preloadWorkQueue.isCurrent(generation)) {
                    call.reject(ERROR_PRELOAD_CANCELLED);
                } else {
                    call.reject("Failed to load asset for playOnce: " + ex.getMessage());
                }
            }
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    private void releaseCancelledPlayOnce(String assetId, AudioAsset asset) {
        audioAssetList.remove(assetId, asset);
        playOnceAssets.remove(assetId);
        notificationMetadataMap.remove(assetId);
        clearTrackedPlaybackState(assetId);
        releaseAssetQuietly(asset);
    }

    /** Claims {@code assetId} for one loader. Returns false when another live load owns it. */
    private boolean reserveAssetId(String assetId, AssetReservation mine) {
        AssetReservation owner = pendingAssetIds.compute(assetId, (key, current) -> {
            if (current == null) {
                return mine;
            }
            boolean staleOwner = current.generation != AssetReservation.QUEUE_GENERATION && !preloadWorkQueue.isCurrent(current.generation);
            return staleOwner ? mine : current;
        });
        return owner == mine;
    }

    private void releaseAssetId(String assetId, AssetReservation mine) {
        pendingAssetIds.remove(assetId, mine);
    }

    private void releaseAssetQuietly(AudioAsset asset) {
        if (asset == null) {
            return;
        }
        try {
            // Never played or published: free resources without emitting complete for a same-ID replacement.
            asset.releaseWithoutComplete();
        } catch (Exception e) {
            Log.w(TAG, "Failed to release cancelled asset", e);
        }
    }

    /**
     * Starts playback of a preloaded audio asset on the main (UI) thread.
     *
     * The PluginCall must include:
     * - "assetId" (String): identifier of the preloaded asset to play.
     * - Optional "time" (number): start position in seconds.
     *
     * @param call the PluginCall containing playback parameters
     */
    @PluginMethod
    public void play(final PluginCall call) {
        this.getActivity().runOnUiThread(
            new Runnable() {
                @Override
                public void run() {
                    try {
                        final String audioId = call.getString(ASSET_ID);
                        if (!isStringValid(audioId)) {
                            call.reject(ERROR_AUDIO_ID_MISSING + " - " + audioId);
                            return;
                        }

                        final double time = call.getDouble(TIME, 0.0);
                        final double delaySecs = call.getDouble(DELAY, 0.0);
                        final float volume = call.getFloat(VOLUME, 1F);
                        final boolean fadeIn = call.getBoolean(FADE_IN, false);
                        final double fadeInDurationMs =
                            call.getDouble(FADE_IN_DURATION, AudioAsset.DEFAULT_FADE_DURATION_MS / 1000.0) * 1000.0;
                        final boolean fadeOut = call.getBoolean(FADE_OUT, false);
                        final double fadeOutDurationMs =
                            call.getDouble(FADE_OUT_DURATION, AudioAsset.DEFAULT_FADE_DURATION_MS / 1000.0) * 1000.0;
                        final double fadeOutStartTimeSecs = call.getDouble(FADE_OUT_START_TIME, 0.0);

                        cancelPendingPlay(audioId);
                        clearFadeOutToStopTimer(audioId);

                        if (delaySecs > 0) {
                            final Handler handler = new Handler(Looper.getMainLooper());
                            final Runnable runnable = new Runnable() {
                                @Override
                                public void run() {
                                    pendingPlayHandlers.remove(audioId);
                                    pendingPlayRunnables.remove(audioId);
                                    executePlay(
                                        call,
                                        audioId,
                                        time,
                                        volume,
                                        fadeIn,
                                        fadeInDurationMs,
                                        fadeOut,
                                        fadeOutDurationMs,
                                        fadeOutStartTimeSecs
                                    );
                                }
                            };
                            pendingPlayHandlers.put(audioId, handler);
                            pendingPlayRunnables.put(audioId, runnable);
                            handler.postDelayed(runnable, Math.max(0L, (long) (delaySecs * 1000)));
                            return;
                        }

                        executePlay(
                            call,
                            audioId,
                            time,
                            volume,
                            fadeIn,
                            fadeInDurationMs,
                            fadeOut,
                            fadeOutDurationMs,
                            fadeOutStartTimeSecs
                        );
                    } catch (Exception ex) {
                        call.reject(ex.getMessage());
                    }
                }
            }
        );
    }

    private void executePlay(
        PluginCall call,
        String audioId,
        double time,
        float volume,
        boolean fadeIn,
        double fadeInDurationMs,
        boolean fadeOut,
        double fadeOutDurationMs,
        double fadeOutStartTimeSecs
    ) {
        try {
            if (!audioAssetList.containsKey(audioId)) {
                call.reject(ERROR_ASSET_NOT_LOADED + " - " + audioId);
                return;
            }

            AudioAsset asset = audioAssetList.get(audioId);
            suppressQueueAdvance.remove(audioId);
            if (asset == null) {
                call.reject(ERROR_AUDIO_ASSET_MISSING + " - " + audioId);
                return;
            }

            if (fadeIn) {
                asset.playWithFadeIn(time, volume, fadeInDurationMs);
            } else {
                asset.play(time, volume);
            }

            if (fadeOut) {
                handleFadeOut(asset, audioId, fadeOutDurationMs, fadeOutStartTimeSecs);
            }

            updateTrackedPlaybackState(audioId, PlaybackStateCompat.STATE_PLAYING);

            if (showNotification) {
                currentlyPlayingAssetId = audioId;
                updateNotification(audioId);
            }
            notifyPlaybackState(audioId, "play");

            call.resolve();
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    private void cancelPendingPlay(String audioId) {
        if (audioId == null) return;
        Handler handler = pendingPlayHandlers.remove(audioId);
        Runnable runnable = pendingPlayRunnables.remove(audioId);
        if (handler != null && runnable != null) {
            handler.removeCallbacks(runnable);
        }
    }

    @PluginMethod
    public void getCurrentTime(final PluginCall call) {
        try {
            initSoundPool();

            String audioId = call.getString(ASSET_ID);

            if (!isStringValid(audioId)) {
                call.reject(ERROR_AUDIO_ID_MISSING + " - " + audioId);
                return;
            }

            if (audioAssetList.containsKey(audioId)) {
                AudioAsset asset = audioAssetList.get(audioId);
                if (asset != null) {
                    call.resolve(new JSObject().put("currentTime", asset.getCurrentPosition()));
                }
            } else {
                call.reject(ERROR_AUDIO_ASSET_MISSING + " - " + audioId);
            }
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    @PluginMethod
    public void getDuration(PluginCall call) {
        try {
            String audioId = call.getString(ASSET_ID);
            if (!isStringValid(audioId)) {
                call.reject(ERROR_AUDIO_ID_MISSING + " - " + audioId);
                return;
            }
            AudioAsset asset = audioAssetList.get(audioId);
            if (asset != null) {
                double duration = asset.getDuration();
                if (duration > 0) {
                    JSObject ret = new JSObject();
                    ret.put("duration", duration);
                    call.resolve(ret);
                } else {
                    saveDurationCall(audioId, call);
                }
            } else {
                call.reject(ERROR_ASSET_NOT_LOADED + " - " + audioId);
            }
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    @PluginMethod
    public void loop(final PluginCall call) {
        this.getActivity().runOnUiThread(
            new Runnable() {
                @Override
                public void run() {
                    String audioId = call.getString(ASSET_ID);
                    cancelPendingPlay(audioId);
                    clearFadeOutToStopTimer(audioId);
                    playOrLoop("loop", call);
                }
            }
        );
    }

    @PluginMethod
    public void pause(PluginCall call) {
        try {
            initSoundPool();
            String audioId = call.getString(ASSET_ID);
            final boolean fadeOut = call.getBoolean(FADE_OUT, false);
            final double fadeOutDurationMs = call.getDouble(FADE_OUT_DURATION, AudioAsset.DEFAULT_FADE_DURATION_MS / 1000.0) * 1000.0;

            cancelPendingPlay(audioId);

            if (audioAssetList.containsKey(audioId)) {
                AudioAsset asset = audioAssetList.get(audioId);
                if (asset != null) {
                    JSObject data = getAudioAssetData(audioId);
                    data.put("volumeBeforePause", asset.getVolume());
                    setAudioAssetData(audioId, data);

                    if (fadeOut) {
                        asset.stopWithFade(fadeOutDurationMs, true);
                    } else {
                        asset.pause();
                    }

                    resumeList.removeIf((candidate) -> candidate == asset);

                    updateTrackedPlaybackState(audioId, PlaybackStateCompat.STATE_PAUSED);

                    // Update notification when paused
                    if (showNotification) {
                        updatePlaybackState(PlaybackStateCompat.STATE_PAUSED);
                        updateNotification(audioId);
                    }

                    notifyPlaybackState(audioId, "pause");

                    call.resolve();
                } else {
                    call.reject(ERROR_ASSET_NOT_LOADED + " - " + audioId);
                }
            } else {
                call.reject(ERROR_ASSET_NOT_LOADED + " - " + audioId);
            }
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    @PluginMethod
    public void resume(PluginCall call) {
        try {
            initSoundPool();
            String audioId = call.getString(ASSET_ID);
            final boolean fadeIn = call.getBoolean(FADE_IN, false);
            final double fadeInDurationMs = call.getDouble(FADE_IN_DURATION, AudioAsset.DEFAULT_FADE_DURATION_MS / 1000.0) * 1000.0;

            if (audioAssetList.containsKey(audioId)) {
                AudioAsset asset = audioAssetList.get(audioId);
                if (asset != null) {
                    JSObject data = getAudioAssetData(audioId);
                    float volumeBeforePause = (float) data.optDouble("volumeBeforePause", asset.getVolume());

                    if (fadeIn) {
                        asset.setVolume(0f, 0);
                        asset.resume();
                        asset.setVolume(volumeBeforePause, fadeInDurationMs);
                    } else {
                        asset.setVolume(volumeBeforePause, 0);
                        asset.resume();
                    }

                    data.remove("volumeBeforePause");
                    setAudioAssetData(audioId, data);
                    resumeList.removeIf((candidate) -> candidate == asset);
                    updateTrackedPlaybackState(audioId, PlaybackStateCompat.STATE_PLAYING);

                    // Update notification when resumed
                    if (showNotification) {
                        currentlyPlayingAssetId = audioId;
                        updatePlaybackState(PlaybackStateCompat.STATE_PLAYING);
                        updateNotification(audioId);
                    }

                    notifyPlaybackState(audioId, "resume");

                    call.resolve();
                } else {
                    call.reject(ERROR_ASSET_NOT_LOADED + " - " + audioId);
                }
            } else {
                call.reject(ERROR_ASSET_NOT_LOADED + " - " + audioId);
            }
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    @PluginMethod
    public void stop(final PluginCall call) {
        this.getActivity().runOnUiThread(
            new Runnable() {
                @Override
                public void run() {
                    try {
                        String audioId = call.getString(ASSET_ID);
                        boolean fadeOut = call.getBoolean(FADE_OUT, false);
                        double fadeOutDurationMs = call.getDouble(FADE_OUT_DURATION, AudioAsset.DEFAULT_FADE_DURATION_MS / 1000.0) * 1000.0;

                        if (!isStringValid(audioId)) {
                            call.reject(ERROR_AUDIO_ID_MISSING + " - " + audioId);
                            return;
                        }

                        cancelPendingPlay(audioId);
                        clearFadeOutToStopTimer(audioId);
                        stopAudio(audioId, fadeOut, fadeOutDurationMs);
                        audioData.remove(audioId);
                        updateTrackedPlaybackState(audioId, PlaybackStateCompat.STATE_STOPPED);

                        // Clear notification when stopped
                        if (showNotification) {
                            clearNotification();
                            currentlyPlayingAssetId = null;
                        }

                        notifyPlaybackState(audioId, "stop");

                        call.resolve();
                    } catch (Exception ex) {
                        call.reject(ex.getMessage());
                    }
                }
            }
        );
    }

    @PluginMethod
    public void unload(PluginCall call) {
        try {
            initSoundPool();
            new JSObject();
            JSObject status;
            if (isStringValid(call.getString(ASSET_ID))) {
                String audioId = call.getString(ASSET_ID);
                cancelPendingPlay(audioId);
                pendingPlayHandlers.remove(audioId);
                pendingPlayRunnables.remove(audioId);
                audioData.remove(audioId);
                AudioAsset asset = audioAssetList.get(audioId);
                if (asset != null) {
                    clearFadeOutToStopTimer(audioId);
                    asset.unload();
                    audioAssetList.remove(audioId);
                    clearTrackedPlaybackState(audioId);
                    call.resolve();
                } else {
                    call.reject(ERROR_AUDIO_ASSET_MISSING + " - " + audioId);
                }
            } else {
                call.reject(ERROR_AUDIO_ID_MISSING);
            }
        } catch (Exception ex) {
            String audioId = call.getString(ASSET_ID);
            if (audioId != null) {
                pendingPlayHandlers.remove(audioId);
                pendingPlayRunnables.remove(audioId);
                audioData.remove(audioId);
            }
            call.reject(ex.getMessage());
        }
    }

    @PluginMethod
    public void setVolume(PluginCall call) {
        try {
            initSoundPool();

            String audioId = call.getString(ASSET_ID);
            float volume = call.getFloat(VOLUME, 1F);
            double durationSecs = call.getDouble(DURATION, 0.0);

            if (durationSecs > 0) {
                logger.debug("setVolume " + volume + " over duration " + durationSecs + " seconds");
            } else {
                logger.debug("setVolume " + volume);
            }

            if (audioAssetList.containsKey(audioId)) {
                AudioAsset asset = audioAssetList.get(audioId);
                if (asset != null) {
                    double durationMs = durationSecs * 1000;
                    asset.setVolume(volume, durationMs);
                    call.resolve();
                } else {
                    call.reject(ERROR_AUDIO_ASSET_MISSING);
                }
            } else {
                call.reject(ERROR_AUDIO_ASSET_MISSING);
            }
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    @PluginMethod
    public void setRate(PluginCall call) {
        try {
            initSoundPool();

            String audioId = call.getString(ASSET_ID);
            float rate = call.getFloat(RATE, 1F);

            if (audioAssetList.containsKey(audioId)) {
                AudioAsset asset = audioAssetList.get(audioId);
                if (asset != null) {
                    asset.setRate(rate);
                }
                call.resolve();
            } else {
                call.reject(ERROR_AUDIO_ASSET_MISSING);
            }
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    @PluginMethod
    public void isPlaying(final PluginCall call) {
        try {
            initSoundPool();

            String audioId = call.getString(ASSET_ID);

            if (!isStringValid(audioId)) {
                call.reject(ERROR_AUDIO_ID_MISSING + " - " + audioId);
                return;
            }

            if (audioAssetList.containsKey(audioId)) {
                AudioAsset asset = audioAssetList.get(audioId);
                if (asset != null) {
                    call.resolve(new JSObject().put("isPlaying", asset.isPlaying()));
                } else {
                    call.reject(ERROR_AUDIO_ASSET_MISSING + " - " + audioId);
                }
            } else {
                call.reject(ERROR_AUDIO_ASSET_MISSING + " - " + audioId);
            }
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    @PluginMethod
    public void clearCache(PluginCall call) {
        try {
            RemoteAudioAsset.clearCache(getContext());
            call.resolve();
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    @PluginMethod
    public void setCurrentTime(final PluginCall call) {
        try {
            initSoundPool();

            String audioId = call.getString(ASSET_ID);
            clearFadeOutToStopTimer(audioId);
            double time = call.getDouble(TIME, 0.0);

            cancelPendingPlay(audioId);

            if (!isStringValid(audioId)) {
                call.reject(ERROR_AUDIO_ID_MISSING + " - " + audioId);
                return;
            }

            if (audioAssetList.containsKey(audioId)) {
                AudioAsset asset = audioAssetList.get(audioId);
                if (asset != null) {
                    this.getActivity().runOnUiThread(
                        new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    asset.setCurrentTime(time);
                                    call.resolve();
                                } catch (Exception e) {
                                    call.reject("Error setting current time: " + e.getMessage());
                                }
                            }
                        }
                    );
                } else {
                    call.reject(ERROR_ASSET_NOT_LOADED + " - " + audioId);
                }
            } else {
                call.reject(ERROR_ASSET_NOT_LOADED + " - " + audioId);
            }
        } catch (Exception ex) {
            call.reject(ex.getMessage());
        }
    }

    public void dispatchComplete(String assetId) {
        if (assetId != null && suppressQueueAdvance.contains(assetId)) {
            emitComplete(assetId);
            return;
        }
        if (assetId != null && continueQueueAfterComplete(assetId)) {
            return;
        }
        emitComplete(assetId);
    }

    private void emitComplete(String assetId) {
        JSObject ret = new JSObject();
        ret.put("assetId", assetId);
        notifyListeners("complete", ret);

        updateTrackedPlaybackState(assetId, PlaybackStateCompat.STATE_STOPPED);

        if (assetId != null && assetId.equals(currentlyPlayingAssetId)) {
            clearNotification();
            currentlyPlayingAssetId = null;
        }
        notifyPlaybackState(assetId, "complete");
    }

    /**
     * Emits a "currentTime" event for the given asset with the playback position rounded to the nearest 0.1 second.
     *
     * The emitted event payload contains `assetId` and `currentTime` (in seconds, rounded to the nearest 0.1).
     *
     * @param assetId     the identifier of the audio asset
     * @param currentTime the current playback time in seconds (will be rounded to nearest 0.1)
     */
    public void notifyCurrentTime(String assetId, double currentTime) {
        // Round to nearest 100ms
        double roundedTime = Math.round(currentTime * 10.0) / 10.0;
        JSObject ret = new JSObject();
        ret.put("currentTime", roundedTime);
        ret.put("assetId", assetId);
        notifyListeners("currentTime", ret);

        long now = System.currentTimeMillis();
        Long last = lastProgressEmitMsByAsset.get(assetId);
        if (last == null || now - last >= configuredProgressIntervalSec * 1000L) {
            lastProgressEmitMsByAsset.put(assetId, now);
            JSObject progress = new JSObject();
            progress.put("assetId", assetId);
            progress.put("position", roundedTime);
            AudioAsset asset = audioAssetList.get(assetId);
            double duration = asset != null ? asset.getDuration() : 0;
            progress.put("duration", duration);
            notifyListeners("progress", progress);
        }

        JSObject data = getAudioAssetData(assetId);
        if (data.optBoolean("fadeOut", false)) {
            double fadeOutStartTime = data.optDouble("fadeOutStartTime", -1);
            if (fadeOutStartTime >= 0 && currentTime >= fadeOutStartTime) {
                double fadeOutDuration = data.optDouble("fadeOutDuration", AudioAsset.DEFAULT_FADE_DURATION_MS);
                try {
                    AudioAsset asset = audioAssetList.get(assetId);
                    if (asset != null) {
                        asset.stopWithFade(fadeOutDuration, false);
                    }
                } catch (Exception e) {
                    logger.error("Error triggering scheduled fade-out", e);
                }
                clearFadeOutToStopTimer(assetId);
            }
        }
    }

    /**
     * Create an AudioAsset for the given identifier and path, supporting remote URLs (including HLS),
     * local file URIs, and assets in the app's public folder.
     *
     * @param assetId         unique identifier for the asset
     * @param assetPath       file path or URL to the audio resource
     * @param isLocalUrl      true when assetPath is a URL (http/https/file), false when it refers to a public asset path
     * @param volume          initial playback volume (expected range: 0.1 to 1.0)
     * @param audioChannelNum number of audio channels to configure for the asset
     * @param headersObj      optional HTTP headers for remote requests (may be null)
     * @return                an initialized AudioAsset instance for the provided path
     * @throws Exception      if the asset cannot be located or initialized (includes missing file, invalid path, or other load errors)
     */
    private AudioAsset loadAudioAsset(
        String assetId,
        String assetPath,
        boolean isLocalUrl,
        float volume,
        int audioChannelNum,
        JSObject headersObj
    ) throws Exception {
        if (isLocalUrl) {
            Uri uri = Uri.parse(assetPath);
            if (uri.getScheme() != null && (uri.getScheme().equals("http") || uri.getScheme().equals("https"))) {
                // Remote URL
                Map<String, String> requestHeaders = null;
                if (headersObj != null) {
                    requestHeaders = new HashMap<>();
                    for (Iterator<String> it = headersObj.keys(); it.hasNext(); ) {
                        String key = it.next();
                        try {
                            String value = headersObj.getString(key);
                            if (value != null) {
                                requestHeaders.put(key, value);
                            }
                        } catch (Exception e) {
                            Log.w("AudioPlugin", "Skipping non-string header: " + key);
                        }
                    }
                }

                if (isHlsUrl(assetPath)) {
                    // HLS Stream - check if HLS support is available
                    if (!HlsAvailabilityChecker.isHlsAvailable()) {
                        throw new Exception(
                            "HLS streaming (.m3u8) is not available. " + "Set 'hls: true' in capacitor.config.ts and run 'npx cap sync'."
                        );
                    }
                    AudioAsset streamAudioAsset = createStreamAudioAsset(assetId, uri, volume, requestHeaders);
                    if (streamAudioAsset == null) {
                        throw new Exception("Failed to create HLS stream player. HLS may not be configured.");
                    }
                    return streamAudioAsset;
                } else {
                    RemoteAudioAsset remoteAudioAsset = new RemoteAudioAsset(this, assetId, uri, audioChannelNum, volume, requestHeaders);
                    return remoteAudioAsset;
                }
            } else if (uri.getScheme() != null && uri.getScheme().equals("file")) {
                File file = new File(uri.getPath());
                if (!file.exists()) {
                    throw new Exception(ERROR_ASSET_PATH_MISSING + " - " + assetPath);
                }
                ParcelFileDescriptor pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                AssetFileDescriptor afd = new AssetFileDescriptor(pfd, 0, AssetFileDescriptor.UNKNOWN_LENGTH);
                AudioAsset asset = new AudioAsset(this, assetId, afd, audioChannelNum, volume);
                return asset;
            } else {
                // Handle unexpected URI schemes by attempting to treat as local file
                try {
                    File file = new File(uri.getPath());
                    if (!file.exists()) {
                        throw new Exception(ERROR_ASSET_PATH_MISSING + " - " + assetPath);
                    }
                    ParcelFileDescriptor pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                    AssetFileDescriptor afd = new AssetFileDescriptor(pfd, 0, AssetFileDescriptor.UNKNOWN_LENGTH);
                    AudioAsset asset = new AudioAsset(this, assetId, afd, audioChannelNum, volume);
                    Log.w(TAG, "Unexpected URI scheme '" + uri.getScheme() + "' treated as local file: " + assetPath);
                    return asset;
                } catch (Exception e) {
                    throw new Exception(
                        "Failed to load asset with unexpected URI scheme '" +
                            uri.getScheme() +
                            "' (expected 'http', 'https', or 'file'). Asset path: " +
                            assetPath +
                            ". Error: " +
                            e.getMessage()
                    );
                }
            }
        } else {
            // Handle asset in public folder
            String finalAssetPath = assetPath;
            if (!assetPath.startsWith("public/")) {
                finalAssetPath = "public/" + assetPath;
            }
            Context ctx = getContext().getApplicationContext();
            AssetManager am = ctx.getResources().getAssets();
            AssetFileDescriptor assetFileDescriptor = am.openFd(finalAssetPath);
            AudioAsset asset = new AudioAsset(this, assetId, assetFileDescriptor, audioChannelNum, volume);
            return asset;
        }
    }

    /**
     * Preloads an audio asset into the plugin's asset list.
     *
     * <p>The provided PluginCall must include:
     * <ul>
     *   <li>`assetId` (string) — identifier for the asset</li>
     *   <li>`assetPath` (string) — path or URL to the audio resource</li>
     * </ul>
     * Optional keys on the call:
     * <ul>
     *   <li>`isUrl` (boolean) — true when `assetPath` is a remote URL</li>
     *   <li>`isComplex` (boolean) — when true, `volume` and `audioChannelNum` may be provided</li>
     *   <li>`volume` (number) — initial playback volume (default 1.0)</li>
     *   <li>`audioChannelNum` (int) — audio channel count (default 1)</li>
     *   <li>`headers` (object) — HTTP headers for remote requests</li>
     *   <li>`notificationMetadata` (object) — optional metadata (`title`, `artist`, `album`, `artworkUrl`) to attach to the asset</li>
     * </ul>
     *
     * <p>On success the call is resolved with a status indicating success. The method rejects the call
     * when required parameters are missing, when an asset with the same id already exists, or when
     * the asset cannot be loaded.
     *
     * @param call the PluginCall containing asset parameters and options
     */
    private void preloadAsset(PluginCall call, long generation) {
        try {
            initSoundPool();

            String audioId = call.getString(ASSET_ID);
            if (!isStringValid(audioId)) {
                call.reject(ERROR_AUDIO_ID_MISSING + " - " + audioId);
                return;
            }

            String assetPath = call.getString(ASSET_PATH);
            if (!isStringValid(assetPath)) {
                call.reject(ERROR_ASSET_PATH_MISSING + " - " + audioId + " - " + assetPath);
                return;
            }

            boolean isLocalUrl = call.getBoolean("isUrl", false);
            boolean isComplex = call.getBoolean("isComplex", false);

            Log.d(
                TAG,
                "Preloading asset: " + audioId + ", path: " + assetPath + ", isLocalUrl: " + isLocalUrl + ", isComplex: " + isComplex
            );

            final AssetReservation reservation = new AssetReservation(generation);
            if (!reserveAssetId(audioId, reservation)) {
                call.reject(ERROR_AUDIO_EXISTS + " - " + audioId);
                return;
            }
            try {
                // Checked under the reservation: a loader that finished first has already published its asset.
                if (audioAssetList.containsKey(audioId)) {
                    call.reject(ERROR_AUDIO_EXISTS + " - " + audioId);
                    return;
                }
                preloadReservedAsset(call, generation, audioId, assetPath, isLocalUrl, isComplex);
            } finally {
                releaseAssetId(audioId, reservation);
            }
        } catch (Exception ex) {
            Log.e("AudioPlugin", "Error in preloadAsset", ex);
            call.reject("Error in preloadAsset: " + ex.getMessage());
        }
    }

    private void preloadReservedAsset(
        PluginCall call,
        long generation,
        String audioId,
        String assetPath,
        boolean isLocalUrl,
        boolean isComplex
    ) {
        float volume = 1F;
        int audioChannelNum = 1;
        JSObject status = new JSObject();
        status.put("STATUS", "OK");
        try {
            if (isComplex) {
                volume = call.getFloat(VOLUME, 1F);
                audioChannelNum = call.getInt(AUDIO_CHANNEL_NUM, 1);
            }

            // Installed together with the asset under the generation gate below, never earlier.
            final Map<String, String> metadataMap = readNotificationMetadata(call.getObject(NOTIFICATION_METADATA));

            // Use the helper method to load the asset
            JSObject headersObj = call.getObject("headers");
            AudioAsset asset = loadAudioAsset(audioId, assetPath, isLocalUrl, volume, audioChannelNum, headersObj);

            if (asset == null) {
                call.reject(preloadWorkQueue.isCurrent(generation) ? "Failed to load asset" : ERROR_PRELOAD_CANCELLED);
                return;
            }

            // Set completion listener and add to asset list, unless deinit/destroy ran during the load
            asset.setCompletionListener(this::dispatchComplete);
            if (asset instanceof RemoteAudioAsset) {
                // Publish only once the ExoPlayers exist, so queue selection cannot play an asset with no player.
                try {
                    ((RemoteAudioAsset) asset).awaitPlayersInitialized();
                } catch (Exception e) {
                    releaseAssetQuietly(asset);
                    throw e;
                }
            }
            if (!preloadWorkQueue.runIfCurrent(generation, () -> publishAsset(audioId, asset, metadataMap))) {
                releaseAssetQuietly(asset);
                call.reject(ERROR_PRELOAD_CANCELLED);
                return;
            }
            call.resolve(status);
        } catch (Exception ex) {
            if (!preloadWorkQueue.isCurrent(generation)) {
                // Teardown interrupted or invalidated this load; report it as cancelled, not as a load error.
                call.reject(ERROR_PRELOAD_CANCELLED);
                return;
            }
            Log.e("AudioPlugin", "Error in preloadAsset", ex);
            call.reject("Error in preloadAsset: " + ex.getMessage());
        }
    }

    /** Returns the notification metadata of a preload call, or null when none was supplied. */
    private static Map<String, String> readNotificationMetadata(JSObject metadata) {
        if (metadata == null) {
            return null;
        }
        Map<String, String> metadataMap = new HashMap<>();
        if (metadata.has("title")) metadataMap.put("title", metadata.getString("title"));
        if (metadata.has("artist")) metadataMap.put("artist", metadata.getString("artist"));
        if (metadata.has("album")) metadataMap.put("album", metadata.getString("album"));
        if (metadata.has("artworkUrl")) metadataMap.put("artworkUrl", metadata.getString("artworkUrl"));
        return metadataMap.isEmpty() ? null : metadataMap;
    }

    /**
     * Publishes a loaded asset and its notification metadata together. Clears any leftover metadata for the ID
     * (for example from a stale, invalidated load) when the new asset has none.
     */
    private void publishAsset(String assetId, AudioAsset asset, Map<String, String> metadataMap) {
        if (metadataMap != null) {
            notificationMetadataMap.put(assetId, metadataMap);
        } else {
            notificationMetadataMap.remove(assetId);
        }
        audioAssetList.put(assetId, asset);
    }

    private void playOrLoop(String action, final PluginCall call) {
        try {
            final String audioId = call.getString(ASSET_ID);
            final Double time = call.getDouble("time", 0.0);
            Log.d(TAG, "Playing asset: " + audioId + ", action: " + action + ", assets count: " + audioAssetList.size());

            if (audioAssetList.containsKey(audioId)) {
                AudioAsset asset = audioAssetList.get(audioId);
                Log.d(TAG, "Found asset: " + audioId + ", type: " + asset.getClass().getSimpleName());

                if (asset != null) {
                    if (LOOP.equals(action)) {
                        asset.loop();
                    } else {
                        asset.play(time);
                    }

                    updateTrackedPlaybackState(audioId, PlaybackStateCompat.STATE_PLAYING);

                    // Update notification if enabled
                    if (showNotification) {
                        currentlyPlayingAssetId = audioId;
                        updateNotification(audioId);
                    }

                    notifyPlaybackState(audioId, LOOP.equals(action) ? "loop" : "play");

                    call.resolve();
                } else {
                    call.reject("Asset is null: " + audioId);
                }
            } else {
                call.reject("Asset not found: " + audioId);
            }
        } catch (Exception ex) {
            logger.error("Error in playOrLoop", ex);
            call.reject(ex.getMessage());
        }
    }

    private void scheduleFadeOut(AudioAsset asset, double fadeOutDurationMs, double fadeOutStartTimeMs) {
        try {
            double duration = asset.getDuration();
            if (duration > 0) {
                double fadeOutStartTime = duration - (fadeOutDurationMs / 1000.0);
                if (fadeOutStartTimeMs > 0) {
                    fadeOutStartTime = fadeOutStartTimeMs / 1000.0;
                }

                logger.debug("Scheduling fade-out for asset: " + asset.assetId + ", start time: " + fadeOutStartTime + " seconds");

                // Store fade-out parameters in asset data
                JSObject data = getAudioAssetData(asset.assetId);
                data.put("fadeOut", true);
                data.put("fadeOutStartTime", fadeOutStartTime);
                data.put("fadeOutDuration", fadeOutDurationMs);
                setAudioAssetData(asset.assetId, data);
            } else {
                logger.warning("Duration not available, skipping fade-out scheduling");
            }
        } catch (Exception e) {
            logger.error("Error handling fade-out", e);
        }
    }

    private void handleFadeOut(AudioAsset asset, String audioId, double fadeOutDurationMs, double fadeOutStartTimeSecs) {
        try {
            double duration = asset.getDuration();
            if (duration <= 0) {
                logger.warning("Duration not available, skipping fade-out scheduling");
                return;
            }

            double fadeOutStartTime = duration - (fadeOutDurationMs / 1000.0);
            if (fadeOutStartTimeSecs > 0) {
                fadeOutStartTime = fadeOutStartTimeSecs;
            }
            fadeOutStartTime = Math.max(fadeOutStartTime, 0);

            JSObject data = getAudioAssetData(audioId);
            data.put("fadeOut", true);
            data.put("fadeOutStartTime", fadeOutStartTime);
            data.put("fadeOutDuration", fadeOutDurationMs);
            setAudioAssetData(audioId, data);
        } catch (Exception e) {
            logger.error("Error scheduling fade-out", e);
        }
    }

    private void clearFadeOutToStopTimer(String audioId) {
        JSObject data = getAudioAssetData(audioId);
        if (data.has("fadeOut")) {
            logger.debug("Cancelling fade-out for asset: " + audioId);
            data.remove("fadeOut");
            data.remove("fadeOutStartTime");
            data.remove("fadeOutDuration");
            setAudioAssetData(audioId, data);
        }
    }

    private void initSoundPool() {
        if (audioAssetList == null) {
            logger.debug("Initializing audio asset list");
            audioAssetList = new ConcurrentHashMap<>();
        }
        if (resumeList == null) {
            logger.debug("Initializing resume list");
            resumeList = new CopyOnWriteArrayList<>();
        }
    }

    private void submitPreloadWork(final PluginCall call, PreloadWorkQueue.Work work) {
        if (!preloadWorkQueue.submit(work, () -> call.reject(ERROR_PRELOAD_CANCELLED))) {
            call.reject("Preload executor unavailable");
        }
    }

    static boolean isStringValid(String value) {
        return value != null && !value.isEmpty() && !"null".equals(value);
    }

    static boolean queueItemIsValid(String assetId, String assetPath) {
        return isStringValid(assetId) && isStringValid(assetPath);
    }

    static String playbackStateLabel(int playbackState) {
        if (playbackState == PlaybackStateCompat.STATE_PLAYING) {
            return "playing";
        }
        if (playbackState == PlaybackStateCompat.STATE_PAUSED) {
            return "paused";
        }
        return "stopped";
    }

    /**
     * Check if the given URL is an HLS stream by examining the URL path.
     * This handles URLs with query parameters correctly.
     *
     * @param assetPath The URL or path to check
     * @return true if the URL path ends with .m3u8, false otherwise
     */
    private boolean isHlsUrl(String assetPath) {
        if (assetPath == null || assetPath.isEmpty()) {
            return false;
        }

        try {
            Uri uri = Uri.parse(assetPath);
            String path = uri.getPath();
            if (path != null) {
                return path.toLowerCase().endsWith(".m3u8");
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse URL for HLS detection: " + assetPath, e);
        }

        // Fallback: check if the URL contains .m3u8 followed by nothing or query params
        return assetPath.toLowerCase().contains(".m3u8");
    }

    /**
     * Creates a StreamAudioAsset via reflection.
     * This allows the StreamAudioAsset class to be excluded at compile time when HLS is disabled,
     * reducing APK size by ~4MB.
     *
     * @param audioId The unique identifier for the audio asset
     * @param uri The URI of the HLS stream
     * @param volume The initial volume (0.0 to 1.0)
     * @param headers Optional HTTP headers for the request
     * @return The created AudioAsset, or null if creation failed
     */
    /**
     * Returns null only when HLS support is not part of this build. Construction failures (including the
     * main-looper timeout) are thrown so the caller reports the real cause.
     */
    private AudioAsset createStreamAudioAsset(String audioId, Uri uri, float volume, java.util.Map<String, String> headers)
        throws Exception {
        try {
            Class<?> streamAudioAssetClass = Class.forName("ee.forgr.audio.StreamAudioAsset");
            java.lang.reflect.Constructor<?> constructor = streamAudioAssetClass.getConstructor(
                NativeAudio.class,
                String.class,
                Uri.class,
                float.class,
                java.util.Map.class
            );
            // ExoPlayer binds to the creating thread's looper (main when created from the preload worker) and
            // throws on calls from any other thread, so build and initialize the stream player on the main looper.
            return PlayerThread.callOrRelease(
                () -> (AudioAsset) constructor.newInstance(this, audioId, uri, volume, headers),
                STREAM_PLAYER_CREATE_TIMEOUT_MS,
                AudioAsset::unload
            );
        } catch (ClassNotFoundException e) {
            Log.e(TAG, "StreamAudioAsset class not found. HLS support is not included in this build.", e);
            return null;
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            Log.e(TAG, "Failed to create StreamAudioAsset", cause);
            throw new Exception("Failed to create HLS stream player: " + cause.getMessage(), cause);
        } catch (Exception e) {
            Log.e(TAG, "Failed to create StreamAudioAsset", e);
            throw new Exception("Failed to create HLS stream player: " + e.getMessage(), e);
        }
    }

    private void stopAudio(String audioId, boolean fadeOut, double fadeOutDurationMs) throws Exception {
        if (!audioAssetList.containsKey(audioId)) {
            throw new Exception(ERROR_ASSET_NOT_LOADED);
        }

        AudioAsset asset = audioAssetList.get(audioId);
        if (asset != null) {
            suppressQueueAdvance.add(audioId);
            if (fadeOut) {
                asset.stopWithFade(fadeOutDurationMs, false);
            } else {
                asset.stop();
            }
        }
    }

    private void saveDurationCall(String audioId, PluginCall call) {
        logger.debug("Saving duration call for later: " + audioId);
        pendingDurationCalls.put(audioId, call);
    }

    public void notifyDurationAvailable(String assetId, double duration) {
        logger.debug("Duration available for " + assetId + ": " + duration);
        PluginCall savedCall = pendingDurationCalls.remove(assetId);
        if (savedCall != null) {
            JSObject ret = new JSObject();
            ret.put("duration", duration);
            savedCall.resolve(ret);
        }
    }

    private JSObject getAudioAssetData(String audioId) {
        JSObject data = audioData.get(audioId);
        if (data == null) {
            data = new JSObject();
        }
        return data;
    }

    private void setAudioAssetData(String audioId, JSObject data) {
        audioData.put(audioId, data);
    }

    @PluginMethod
    public void getPluginVersion(final PluginCall call) {
        try {
            final JSObject ret = new JSObject();
            ret.put("version", this.pluginVersion);
            call.resolve(ret);
        } catch (final Exception e) {
            call.reject("Could not get plugin version", e);
        }
    }

    @PluginMethod
    public void deinitPlugin(final PluginCall call) {
        // Invalidate in-flight preload/playOnce work and reject queued calls first, so nothing loaded later
        // is published or started after teardown, even if a step below throws.
        preloadWorkQueue.shutdown(false);
        try {
            // Stop all playing audio
            if (audioAssetList != null) {
                for (AudioAsset asset : audioAssetList.values()) {
                    if (asset != null) {
                        asset.stop();
                    }
                }
            }

            // Clear notification and release media session
            if (showNotification) {
                clearNotification();
                if (mediaSession != null) {
                    mediaSession.release();
                    mediaSession = null;
                }
            }

            // Release audio focus if we requested it
            if (audioFocusRequested && this.audioManager != null) {
                this.audioManager.abandonAudioFocus(this);
                audioFocusRequested = false;
            }

            // Restore original audio mode if we changed it
            if (originalAudioMode != AudioManager.MODE_INVALID && this.audioManager != null) {
                this.audioManager.setMode(originalAudioMode);
                originalAudioMode = AudioManager.MODE_INVALID;
            }

            synchronized (playbackQueueLock) {
                playbackQueueItems.clear();
                playbackQueueIndex = -1;
                repeatMode = QueuePlayback.REPEAT_NONE;
            }
            suppressQueueAdvance.clear();
            refreshQueueMediaSessionActions();

            call.resolve();
        } catch (Exception e) {
            Log.e(TAG, "Error in deinitPlugin", e);
            call.reject("Error deinitializing plugin: " + e.getMessage());
        }
    }

    // Notification and MediaSession methods

    static double clampSeekPositionSeconds(double currentPosition, double duration, double deltaSeconds) {
        double targetPosition = currentPosition + deltaSeconds;
        if (duration > 0) {
            return Math.max(0, Math.min(duration, targetPosition));
        }
        return Math.max(0, targetPosition);
    }

    private void setupMediaSession() {
        if (mediaSession != null) return;

        mediaSession = new MediaSessionCompat(getContext(), "NativeAudio");

        mediaSession.setFlags(MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS | MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS);

        PlaybackStateCompat.Builder stateBuilder = new PlaybackStateCompat.Builder().setActions(buildMediaSessionActions());
        mediaSession.setPlaybackState(stateBuilder.build());

        // Set callback for media button events
        mediaSession.setCallback(
            new MediaSessionCompat.Callback() {
                @Override
                public void onPlay() {
                    handleCurrentMediaAction("resuming", (audioId, asset) -> {
                        if (!asset.isPlaying()) {
                            asset.resume();
                        }
                        updateTrackedPlaybackState(audioId, PlaybackStateCompat.STATE_PLAYING);
                        updateNotification(audioId);
                        notifyPlaybackState(audioId, "remotePlay");
                    });
                }

                @Override
                public void onPause() {
                    handleCurrentMediaAction("pausing", (audioId, asset) -> {
                        asset.pause();
                        updateTrackedPlaybackState(audioId, PlaybackStateCompat.STATE_PAUSED);
                        updateNotification(audioId);
                        notifyPlaybackState(audioId, "remotePause");
                    });
                }

                @Override
                public void onStop() {
                    String audioId = currentlyPlayingAssetId;
                    runOnMainThread(() -> {
                        if (!isStringValid(audioId)) {
                            return;
                        }
                        try {
                            stopAudio(audioId, false, 0);
                            updateTrackedPlaybackState(audioId, PlaybackStateCompat.STATE_STOPPED);
                            clearNotification();
                            currentlyPlayingAssetId = null;
                            notifyPlaybackState(audioId, "remoteStop");
                        } catch (Exception e) {
                            Log.e(TAG, "Error stopping audio from media session", e);
                        }
                    });
                }

                @Override
                public void onRewind() {
                    handleCurrentMediaAction("rewinding", (audioId, asset) -> {
                        double currentPosition = asset.getCurrentPosition();
                        double duration = asset.getDuration();
                        double newPosition = clampSeekPositionSeconds(currentPosition, duration, -seekBackwardSeconds);
                        asset.setCurrentPosition(newPosition);
                        updatePlaybackState(resolvePlaybackState(audioId, asset), asset);
                        notifyPlaybackState(audioId, "remoteRewind");
                        Log.d(TAG, "Rewind " + seekBackwardSeconds + "s: " + currentPosition + " -> " + newPosition);
                    });
                }

                @Override
                public void onFastForward() {
                    handleCurrentMediaAction("fast forwarding", (audioId, asset) -> {
                        double currentPosition = asset.getCurrentPosition();
                        double duration = asset.getDuration();
                        double newPosition = clampSeekPositionSeconds(currentPosition, duration, seekForwardSeconds);
                        asset.setCurrentPosition(newPosition);
                        updatePlaybackState(resolvePlaybackState(audioId, asset), asset);
                        notifyPlaybackState(audioId, "remoteFastForward");
                        Log.d(TAG, "Fast forward " + seekForwardSeconds + "s: " + currentPosition + " -> " + newPosition);
                    });
                }

                @Override
                public void onSeekTo(long pos) {
                    handleCurrentMediaAction("seeking", (audioId, asset) -> {
                        double duration = asset.getDuration();
                        double positionInSeconds = clampSeekPositionSeconds(0, duration, pos / 1000.0);
                        asset.setCurrentPosition(positionInSeconds);
                        updatePlaybackState(resolvePlaybackState(audioId, asset), asset);
                        notifyPlaybackState(audioId, "remoteSeek");
                        Log.d(TAG, "Seek to: " + positionInSeconds);
                    });
                }

                @Override
                public void onSkipToNext() {
                    queueNavigate(1, "remoteNext");
                }

                @Override
                public void onSkipToPrevious() {
                    queueNavigate(-1, "remotePrevious");
                }
            }
        );

        mediaSession.setActive(true);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                AudioPlaybackService.CHANNEL_ID,
                "Audio Playback",
                NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Shows currently playing audio");
            NotificationManager notificationManager = getContext().getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void updateNotification(String audioId) {
        if (mediaSession == null || !isStringValid(audioId)) return;

        AudioAsset asset = audioAssetList.get(audioId);
        int playbackState = resolvePlaybackState(audioId, asset);

        Map<String, String> metadata = notificationMetadataMap.get(audioId);
        String title = metadata != null && metadata.containsKey("title") ? metadata.get("title") : "Playing";
        String artist = metadata != null && metadata.containsKey("artist") ? metadata.get("artist") : "";
        String album = metadata != null && metadata.containsKey("album") ? metadata.get("album") : "";
        String artworkUrl = metadata != null ? metadata.get("artworkUrl") : null;

        // Update MediaSession metadata
        MediaMetadataCompat.Builder metadataBuilder = new MediaMetadataCompat.Builder();
        metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_TITLE, title);
        metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist);
        metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_ALBUM, album);
        long durationMs = getPlaybackDurationMs(asset);
        if (durationMs > 0) {
            metadataBuilder.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs);
        }

        updatePlaybackState(playbackState, asset);

        // Load artwork if provided
        if (artworkUrl != null) {
            String targetAudioId = audioId;
            loadArtwork(artworkUrl, (bitmap) -> {
                if (mediaSession == null || !targetAudioId.equals(currentlyPlayingAssetId)) {
                    return;
                }

                AudioAsset currentAsset = audioAssetList.get(targetAudioId);
                int currentPlaybackState = resolvePlaybackState(targetAudioId, currentAsset);
                if (bitmap != null) {
                    metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, bitmap);
                    metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, bitmap);
                }
                mediaSession.setMetadata(metadataBuilder.build());
                showNotification(title, artist, bitmap, currentPlaybackState == PlaybackStateCompat.STATE_PLAYING);
            });
        } else {
            mediaSession.setMetadata(metadataBuilder.build());
            showNotification(title, artist, null, playbackState == PlaybackStateCompat.STATE_PLAYING);
        }
    }

    private void showNotification(String title, String artist, Bitmap artwork, boolean isPlaying) {
        Context context = getContext();
        if (context == null || mediaSession == null) {
            return;
        }

        boolean includeQueueTransport = hasQueueTransport();
        int[] compactActions = MediaControlOptions.compactActionIndices(includeQueueTransport);
        int rewindIcon = resolveNotificationIcon("seekBackwardIcon", android.R.drawable.ic_media_rew);
        int forwardIcon = resolveNotificationIcon("seekForwardIcon", android.R.drawable.ic_media_ff);
        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(context, AudioPlaybackService.CHANNEL_ID)
            .setSmallIcon(resolveNotificationIcon("smallIcon", android.R.drawable.ic_media_play))
            .setContentTitle(title)
            .setContentText(artist)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true);

        if (includeQueueTransport) {
            notificationBuilder.addAction(
                mediaAction(context, android.R.drawable.ic_media_previous, "Previous", PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS)
            );
        }
        notificationBuilder
            .addAction(
                mediaAction(
                    context,
                    rewindIcon,
                    MediaControlOptions.seekActionTitle("Rewind", seekBackwardSeconds),
                    PlaybackStateCompat.ACTION_REWIND
                )
            )
            .addAction(
                mediaAction(
                    context,
                    isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                    isPlaying ? "Pause" : "Play",
                    isPlaying ? PlaybackStateCompat.ACTION_PAUSE : PlaybackStateCompat.ACTION_PLAY
                )
            )
            .addAction(
                mediaAction(
                    context,
                    forwardIcon,
                    MediaControlOptions.seekActionTitle("Fast forward", seekForwardSeconds),
                    PlaybackStateCompat.ACTION_FAST_FORWARD
                )
            );
        if (includeQueueTransport) {
            notificationBuilder.addAction(
                mediaAction(context, android.R.drawable.ic_media_next, "Next", PlaybackStateCompat.ACTION_SKIP_TO_NEXT)
            );
        }

        notificationBuilder.setStyle(
            new androidx.media.app.NotificationCompat.MediaStyle()
                .setMediaSession(mediaSession.getSessionToken())
                .setShowActionsInCompactView(compactActions[0], compactActions[1], compactActions[2])
        );

        if (artwork != null) {
            notificationBuilder.setLargeIcon(artwork);
        }

        PendingIntent contentIntent = getNotificationContentIntent();
        if (contentIntent != null) {
            notificationBuilder.setContentIntent(contentIntent);
        }

        publishNotification(notificationBuilder.build(), isPlaying);
    }

    private NotificationCompat.Action mediaAction(Context context, int icon, String title, long command) {
        return new NotificationCompat.Action.Builder(
            icon,
            title,
            androidx.media.session.MediaButtonReceiver.buildMediaButtonPendingIntent(context, command)
        ).build();
    }

    private int resolveNotificationIcon(String configKey, int fallback) {
        try {
            if (getConfig() == null || getContext() == null) {
                return fallback;
            }
            String name = MediaControlOptions.normalizeDrawableName(getConfig().getString(configKey, null));
            if (name == null) {
                return fallback;
            }
            int id = getContext().getResources().getIdentifier(name, "drawable", getContext().getPackageName());
            if (id == 0) {
                Log.w(TAG, "Notification icon drawable not found: " + name);
                return fallback;
            }
            return id;
        } catch (Exception ex) {
            Log.w(TAG, "Notification icon config ignored", ex);
            return fallback;
        }
    }

    private void publishNotification(Notification notification, boolean isPlaying) {
        Context context = getContext();
        if (context == null) {
            return;
        }
        if (!backgroundPlayback && foregroundServiceStarted) {
            AudioPlaybackService.stop(context);
            foregroundServiceStarted = false;
        }
        if (backgroundPlayback && AudioPlaybackService.canRun(context)) {
            if (AudioPlaybackService.startOrUpdate(context, notification, isPlaying)) {
                foregroundServiceStarted = true;
                return;
            }
        } else if (backgroundPlayback && !loggedForegroundPermissionGap) {
            loggedForegroundPermissionGap = true;
            Log.w(
                TAG,
                "backgroundPlayback is enabled, but FOREGROUND_SERVICE and FOREGROUND_SERVICE_MEDIA_PLAYBACK are missing. Android may stop playback in the background."
            );
        }
        NotificationManagerCompat.from(context).notify(AudioPlaybackService.NOTIFICATION_ID, notification);
    }

    private void clearNotification() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        if (foregroundServiceStarted) {
            AudioPlaybackService.stop(context);
            foregroundServiceStarted = false;
        }
        NotificationManagerCompat.from(context).cancel(AudioPlaybackService.NOTIFICATION_ID);

        if (mediaSession != null) {
            updatePlaybackState(PlaybackStateCompat.STATE_STOPPED, null);
        }
    }

    private void updatePlaybackState(int state) {
        updatePlaybackState(state, getCurrentPlaybackAsset());
    }

    private void updatePlaybackState(int state, AudioAsset asset) {
        if (mediaSession == null) return;

        long positionMs = getPlaybackPositionMs(asset);
        float speed = 0f;
        if (state == PlaybackStateCompat.STATE_PLAYING) {
            speed = 1f;
            if (asset != null) {
                float rate = asset.getPlaybackRate();
                if (rate > 0f) {
                    speed = rate;
                }
            }
        }
        PlaybackStateCompat.Builder stateBuilder = new PlaybackStateCompat.Builder()
            .setState(state, positionMs, speed, SystemClock.elapsedRealtime())
            .setActions(buildMediaSessionActions());
        mediaSession.setPlaybackState(stateBuilder.build());
    }

    private long buildMediaSessionActions() {
        long actions =
            PlaybackStateCompat.ACTION_PLAY |
            PlaybackStateCompat.ACTION_PAUSE |
            PlaybackStateCompat.ACTION_STOP |
            PlaybackStateCompat.ACTION_REWIND |
            PlaybackStateCompat.ACTION_FAST_FORWARD |
            PlaybackStateCompat.ACTION_SEEK_TO;
        synchronized (playbackQueueLock) {
            if (showNotification && playbackQueueItems.size() > 1) {
                actions |= PlaybackStateCompat.ACTION_SKIP_TO_NEXT | PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS;
            }
        }
        return actions;
    }

    private void refreshQueueMediaSessionActions() {
        if (mediaSession == null) {
            return;
        }
        if (showNotification && isStringValid(currentlyPlayingAssetId)) {
            updateNotification(currentlyPlayingAssetId);
            return;
        }
        AudioAsset asset = getCurrentPlaybackAsset();
        int state = resolvePlaybackState(currentlyPlayingAssetId, asset);
        updatePlaybackState(state, asset);
    }

    private boolean hasQueueTransport() {
        synchronized (playbackQueueLock) {
            return showNotification && playbackQueueItems.size() > 1;
        }
    }

    private void syncCurrentPlaybackState(String reason) {
        if (!isStringValid(currentlyPlayingAssetId)) {
            return;
        }
        updateTrackedPlaybackState(currentlyPlayingAssetId, resolvePlaybackState(currentlyPlayingAssetId, getCurrentPlaybackAsset()));
        if (showNotification) {
            updateNotification(currentlyPlayingAssetId);
        }
        notifyPlaybackState(currentlyPlayingAssetId, reason);
    }

    private void handleCurrentMediaAction(String verb, MediaSessionAction action) {
        String audioId = currentlyPlayingAssetId;
        runOnMainThread(() -> {
            if (!isStringValid(audioId) || !audioAssetList.containsKey(audioId)) {
                return;
            }

            AudioAsset asset = audioAssetList.get(audioId);
            if (asset == null) {
                return;
            }

            try {
                action.run(audioId, asset);
            } catch (Exception e) {
                Log.e(TAG, "Error " + verb + " audio from media session", e);
            }
        });
    }

    private void runOnMainThread(Runnable action) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(action);
        } else {
            new Handler(Looper.getMainLooper()).post(action);
        }
    }

    private AudioAsset getCurrentPlaybackAsset() {
        if (!isStringValid(currentlyPlayingAssetId)) {
            return null;
        }
        return audioAssetList.get(currentlyPlayingAssetId);
    }

    private int resolvePlaybackState(String audioId, AudioAsset asset) {
        if (!isStringValid(audioId)) {
            return PlaybackStateCompat.STATE_STOPPED;
        }

        if (asset != null) {
            try {
                if (asset.isPlaying()) {
                    return PlaybackStateCompat.STATE_PLAYING;
                }
            } catch (Exception e) {
                Log.e(TAG, "Error resolving playback state", e);
            }
        }

        Integer trackedState = playbackStateByAssetId.get(audioId);
        if (trackedState != null) {
            return trackedState;
        }

        if (audioId.equals(currentlyPlayingAssetId)) {
            return PlaybackStateCompat.STATE_PAUSED;
        }

        return PlaybackStateCompat.STATE_STOPPED;
    }

    private long getPlaybackPositionMs(AudioAsset asset) {
        if (asset == null) {
            return 0;
        }

        try {
            return Math.max(0, Math.round(asset.getCurrentPosition() * 1000));
        } catch (Exception e) {
            Log.e(TAG, "Error reading playback position", e);
            return 0;
        }
    }

    private long getPlaybackDurationMs(AudioAsset asset) {
        if (asset == null) {
            return 0;
        }

        try {
            return Math.max(0, Math.round(asset.getDuration() * 1000));
        } catch (Exception e) {
            Log.e(TAG, "Error reading playback duration", e);
            return 0;
        }
    }

    private void notifyPlaybackState(String audioId, String reason) {
        if (!isStringValid(audioId)) {
            return;
        }

        AudioAsset asset = audioAssetList.get(audioId);
        int playbackState = resolvePlaybackState(audioId, asset);

        JSObject ret = new JSObject();
        ret.put("assetId", audioId);
        ret.put("state", playbackStateLabel(playbackState));
        ret.put("reason", reason);
        ret.put("isPlaying", playbackState == PlaybackStateCompat.STATE_PLAYING);

        if (asset != null) {
            ret.put("currentTime", getPlaybackPositionMs(asset) / 1000.0);
            ret.put("duration", getPlaybackDurationMs(asset) / 1000.0);
        }

        notifyListeners("playbackState", ret);
    }

    private void updateTrackedPlaybackState(String audioId, int playbackState) {
        if (!isStringValid(audioId)) {
            return;
        }
        playbackStateByAssetId.put(audioId, playbackState);
    }

    private void clearTrackedPlaybackState(String audioId) {
        if (!isStringValid(audioId)) {
            return;
        }
        playbackStateByAssetId.remove(audioId);
    }

    private PendingIntent getNotificationContentIntent() {
        Intent launchIntent = getContext().getPackageManager().getLaunchIntentForPackage(getContext().getPackageName());
        if (launchIntent == null) {
            return null;
        }

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        return PendingIntent.getActivity(getContext(), AudioPlaybackService.NOTIFICATION_ID, launchIntent, flags);
    }

    private void loadArtwork(String urlString, ArtworkCallback callback) {
        new Thread(() -> {
            try {
                Uri uri = Uri.parse(urlString);
                Bitmap bitmap = null;

                if (uri.getScheme() == null || uri.getScheme().equals("file")) {
                    // Local file
                    File file = new File(uri.getPath());
                    if (file.exists()) {
                        bitmap = decodeArtworkFile(file);
                    }
                } else {
                    // Remote URL: read the bytes once so bounds and pixels can be decoded from the same buffer
                    byte[] data = downloadArtwork(urlString);
                    if (data != null && data.length > 0) {
                        bitmap = decodeArtworkBytes(data);
                    }
                }

                // Downsampling only reduces by powers of two, so finish with an exact scale to fit
                // the notification artwork bounds (512px gives a good balance between quality and memory)
                bitmap = scaleArtworkToFit(bitmap);

                Bitmap finalBitmap = bitmap;
                new Handler(Looper.getMainLooper()).post(() -> callback.onArtworkLoaded(finalBitmap));
            } catch (Exception e) {
                Log.e(TAG, "Error loading artwork", e);
                new Handler(Looper.getMainLooper()).post(() -> callback.onArtworkLoaded(null));
            }
        })
            .start();
    }

    private Bitmap decodeArtworkFile(File file) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ArtworkImageDecoder.decodeFile(file);
        }

        BitmapFactory.Options boundsOptions = new BitmapFactory.Options();
        boundsOptions.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), boundsOptions);
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            return null;
        }

        BitmapFactory.Options options = createArtworkDecodeOptions(boundsOptions.outWidth, boundsOptions.outHeight);
        return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }

    private Bitmap decodeArtworkBytes(byte[] data) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ArtworkImageDecoder.decodeBytes(data);
        }

        BitmapFactory.Options boundsOptions = new BitmapFactory.Options();
        boundsOptions.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, boundsOptions);
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            return null;
        }

        BitmapFactory.Options options = createArtworkDecodeOptions(boundsOptions.outWidth, boundsOptions.outHeight);
        return BitmapFactory.decodeByteArray(data, 0, data.length, options);
    }

    /**
     * ImageDecoder (API 28) must stay out of this plugin class's method signatures. Capacitor
     * calls getDeclaredMethods() on every plugin at startup, and on API < 28 ART resolves each
     * declared method's parameter types, so a method (or lambda) taking an ImageDecoder type
     * throws NoClassDefFoundError before any SDK_INT guard runs.
     */
    @RequiresApi(api = Build.VERSION_CODES.P)
    private static final class ArtworkImageDecoder {

        private ArtworkImageDecoder() {}

        static Bitmap decodeFile(File file) throws IOException {
            return decode(ImageDecoder.createSource(file));
        }

        static Bitmap decodeBytes(byte[] data) throws IOException {
            return decode(ImageDecoder.createSource(ByteBuffer.wrap(data)));
        }

        private static Bitmap decode(ImageDecoder.Source source) throws IOException {
            return ImageDecoder.decodeBitmap(source, (decoder, info, src) -> {
                // Software bitmaps can be parceled into the media session and notification
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int width = info.getSize().getWidth();
                int height = info.getSize().getHeight();
                if (width > MAX_NOTIFICATION_ARTWORK_SIZE || height > MAX_NOTIFICATION_ARTWORK_SIZE) {
                    float scale = Math.min((float) MAX_NOTIFICATION_ARTWORK_SIZE / width, (float) MAX_NOTIFICATION_ARTWORK_SIZE / height);
                    decoder.setTargetSize(Math.max(1, Math.round(width * scale)), Math.max(1, Math.round(height * scale)));
                }
            });
        }
    }

    private BitmapFactory.Options createArtworkDecodeOptions(int width, int height) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false; // Disable density-based scaling
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        options.inSampleSize = calculateArtworkSampleSize(width, height);
        return options;
    }

    private static int calculateArtworkSampleSize(int width, int height) {
        int sampleSize = 1;
        // Largest power of two that keeps both dimensions >= the target size
        while (width / (sampleSize * 2) >= MAX_NOTIFICATION_ARTWORK_SIZE && height / (sampleSize * 2) >= MAX_NOTIFICATION_ARTWORK_SIZE) {
            sampleSize *= 2;
        }
        return sampleSize;
    }

    private byte[] downloadArtwork(String urlString) throws IOException {
        URLConnection connection = new URL(urlString).openConnection();
        connection.setConnectTimeout(ARTWORK_CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(ARTWORK_READ_TIMEOUT_MS);
        try {
            if (connection instanceof HttpURLConnection) {
                int responseCode = ((HttpURLConnection) connection).getResponseCode();
                if (responseCode < 200 || responseCode >= 300) {
                    Log.w(TAG, "Artwork request failed with HTTP " + responseCode);
                    return null;
                }
            }

            try (InputStream inputStream = connection.getInputStream(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[16 * 1024];
                int totalBytes = 0;
                int read;
                while ((read = inputStream.read(buffer)) != -1) {
                    totalBytes += read;
                    if (totalBytes > MAX_ARTWORK_DOWNLOAD_BYTES) {
                        Log.w(TAG, "Artwork exceeds " + MAX_ARTWORK_DOWNLOAD_BYTES + " bytes, skipping");
                        return null;
                    }
                    outputStream.write(buffer, 0, read);
                }
                return outputStream.toByteArray();
            }
        } finally {
            if (connection instanceof HttpURLConnection) {
                ((HttpURLConnection) connection).disconnect();
            }
        }
    }

    private static Bitmap scaleArtworkToFit(Bitmap bitmap) {
        if (bitmap == null || bitmap.getWidth() <= 0 || bitmap.getHeight() <= 0) {
            return bitmap;
        }
        if (bitmap.getWidth() <= MAX_NOTIFICATION_ARTWORK_SIZE && bitmap.getHeight() <= MAX_NOTIFICATION_ARTWORK_SIZE) {
            return bitmap;
        }

        float scale = Math.min(
            (float) MAX_NOTIFICATION_ARTWORK_SIZE / bitmap.getWidth(),
            (float) MAX_NOTIFICATION_ARTWORK_SIZE / bitmap.getHeight()
        );
        int newWidth = Math.max(1, Math.round(bitmap.getWidth() * scale));
        int newHeight = Math.max(1, Math.round(bitmap.getHeight() * scale));
        Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
        if (scaledBitmap != null && scaledBitmap != bitmap) {
            bitmap.recycle(); // Free memory from the larger decoded bitmap
            return scaledBitmap;
        }
        return bitmap;
    }

    interface ArtworkCallback {
        void onArtworkLoaded(Bitmap bitmap);
    }

    private interface MediaSessionAction {
        void run(String audioId, AudioAsset asset) throws Exception;
    }

    @PluginMethod
    public void getPlaybackState(PluginCall call) {
        String requestedId = call.getString(ASSET_ID);
        String audioId = requestedId != null ? requestedId : currentlyPlayingAssetId;
        if (!isStringValid(audioId)) {
            synchronized (playbackQueueLock) {
                if (playbackQueueIndex >= 0 && playbackQueueIndex < playbackQueueItems.size()) {
                    audioId = playbackQueueItems.get(playbackQueueIndex).getString(ASSET_ID);
                }
            }
        }

        if (!isStringValid(audioId) || !audioAssetList.containsKey(audioId)) {
            JSObject empty = new JSObject();
            empty.put("assetId", "");
            empty.put("state", "stopped");
            empty.put("reason", "snapshot");
            empty.put("isPlaying", false);
            empty.put("currentTime", 0);
            empty.put("duration", 0);
            call.resolve(empty);
            return;
        }

        try {
            AudioAsset asset = audioAssetList.get(audioId);
            int playbackState = resolvePlaybackState(audioId, asset);
            JSObject ret = new JSObject();
            ret.put("assetId", audioId);
            ret.put("state", playbackStateLabel(playbackState));
            ret.put("reason", "snapshot");
            ret.put("isPlaying", playbackState == PlaybackStateCompat.STATE_PLAYING);
            ret.put("currentTime", asset.getCurrentPosition());
            ret.put("duration", asset.getDuration());
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("Failed to read playback state: " + e.getMessage());
        }
    }

    @PluginMethod
    public void getRate(PluginCall call) {
        String audioId = call.getString(ASSET_ID);
        if (!isStringValid(audioId) || !audioAssetList.containsKey(audioId)) {
            call.reject(ERROR_AUDIO_ASSET_MISSING);
            return;
        }
        try {
            AudioAsset asset = audioAssetList.get(audioId);
            JSObject ret = new JSObject();
            ret.put("rate", asset.getPlaybackRate());
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("Failed to read rate: " + e.getMessage());
        }
    }

    @PluginMethod
    public void setQueue(final PluginCall call) {
        com.getcapacitor.JSArray items = call.getArray("items");
        if (items == null || items.length() == 0) {
            call.reject("Queue must include at least one item");
            return;
        }

        final int startIndex = Math.max(0, call.getInt("startIndex", 0));
        final boolean autoPlay = Boolean.TRUE.equals(call.getBoolean("autoPlay", false));

        try {
            List<JSObject> nextQueue = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                JSObject item = JSObject.fromJSONObject(items.getJSONObject(i));
                if (item != null && queueItemIsValid(item.getString(ASSET_ID), item.getString(ASSET_PATH))) {
                    nextQueue.add(item);
                }
            }

            if (nextQueue.isEmpty()) {
                call.reject("No valid queue items");
                return;
            }

            int cappedStart = Math.min(startIndex, nextQueue.size() - 1);
            JSObject current = nextQueue.get(cappedStart);
            preloadQueueItem(current);

            final int committedIndex = cappedStart;
            synchronized (playbackQueueLock) {
                playbackQueueItems.clear();
                playbackQueueItems.addAll(nextQueue);
                playbackQueueIndex = committedIndex;
            }
            refreshQueueMediaSessionActions();
            String assetId = current.getString(ASSET_ID);
            if (autoPlay) {
                playQueueAsset(assetId, "setQueue");
            } else {
                notifyQueueChange(assetId, playbackQueueIndex, "setQueue");
            }
            call.resolve(buildQueueState());
        } catch (Exception e) {
            call.reject("Failed to set queue: " + e.getMessage());
        }
    }

    @PluginMethod
    public void clearQueue(PluginCall call) {
        synchronized (playbackQueueLock) {
            playbackQueueItems.clear();
            playbackQueueIndex = -1;
        }
        refreshQueueMediaSessionActions();
        call.resolve();
    }

    @PluginMethod
    public void getQueueState(PluginCall call) {
        call.resolve(buildQueueState());
    }

    @PluginMethod
    public void queueNext(PluginCall call) {
        queueNavigateWithCall(1, "next", call);
    }

    @PluginMethod
    public void queuePrevious(PluginCall call) {
        queueNavigateWithCall(-1, "previous", call);
    }

    @PluginMethod
    public void queueSelect(PluginCall call) {
        String assetId = call.getString(ASSET_ID);
        if (!isStringValid(assetId)) {
            call.reject(ERROR_AUDIO_ID_MISSING);
            return;
        }
        int index = -1;
        synchronized (playbackQueueLock) {
            for (int i = 0; i < playbackQueueItems.size(); i++) {
                if (assetId.equals(playbackQueueItems.get(i).getString(ASSET_ID))) {
                    index = i;
                    break;
                }
            }
        }
        if (index < 0) {
            call.reject("Asset is not in the queue");
            return;
        }
        selectQueueIndex(index, "select", call);
    }

    @PluginMethod
    public void setSpeaker(PluginCall call) {
        if (audioManager != null) {
            audioManager.setSpeakerphoneOn(true);
            audioManager.setMode(AudioManager.MODE_NORMAL);
        }
        notifyAudioRouteChange(resolveAudioRoute());
        call.resolve();
    }

    @PluginMethod
    public void setEarpiece(PluginCall call) {
        if (audioManager != null) {
            audioManager.setSpeakerphoneOn(false);
            audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
        }
        notifyAudioRouteChange(resolveAudioRoute());
        call.resolve();
    }

    @PluginMethod
    public void getAudioRoute(PluginCall call) {
        JSObject ret = new JSObject();
        ret.put("route", resolveAudioRoute());
        call.resolve(ret);
    }

    private void queueNavigateWithCall(int delta, String reason, PluginCall call) {
        final int nextIndex;
        synchronized (playbackQueueLock) {
            if (playbackQueueItems.isEmpty()) {
                call.reject("Queue is empty");
                return;
            }
            nextIndex = QueuePlayback.indexAfterStep(playbackQueueIndex, playbackQueueItems.size(), delta, repeatMode);
            if (nextIndex < 0) {
                call.reject("Queue boundary reached");
                return;
            }
        }
        selectQueueIndex(nextIndex, reason, call);
    }

    private void queueNavigate(int delta, String reason) {
        final int nextIndex;
        synchronized (playbackQueueLock) {
            if (playbackQueueItems.isEmpty()) {
                return;
            }
            nextIndex = QueuePlayback.indexAfterStep(playbackQueueIndex, playbackQueueItems.size(), delta, repeatMode);
            if (nextIndex < 0) {
                return;
            }
        }
        selectQueueIndex(nextIndex, reason, null);
    }

    private boolean continueQueueAfterComplete(String assetId) {
        final int nextIndex;
        synchronized (playbackQueueLock) {
            if (playbackQueueItems.isEmpty() || playbackQueueIndex < 0 || playbackQueueIndex >= playbackQueueItems.size()) {
                return false;
            }
            if (!assetId.equals(playbackQueueItems.get(playbackQueueIndex).getString(ASSET_ID))) {
                return false;
            }
            nextIndex = QueuePlayback.indexAfterComplete(playbackQueueIndex, playbackQueueItems.size(), repeatMode);
        }
        if (nextIndex < 0) {
            return false;
        }
        Runnable task = () -> selectQueueIndex(nextIndex, "repeat", null);
        if (getActivity() != null) {
            getActivity().runOnUiThread(task);
        } else {
            new Handler(Looper.getMainLooper()).post(task);
        }
        return true;
    }

    @PluginMethod
    public void setRepeatMode(PluginCall call) {
        String requested = call.getString("mode");
        String mode = QueuePlayback.normalizeRepeatMode(requested);
        if (requested == null || !mode.equals(requested)) {
            call.reject("Repeat mode must be none, one, or all");
            return;
        }
        synchronized (playbackQueueLock) {
            repeatMode = mode;
        }
        call.resolve();
    }

    @PluginMethod
    public void queueAdd(PluginCall call) {
        com.getcapacitor.JSArray items = call.getArray("items");
        if (items == null || items.length() == 0) {
            call.reject("Queue add requires at least one item");
            return;
        }
        try {
            List<JSObject> incoming = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                JSObject item = JSObject.fromJSONObject(items.getJSONObject(i));
                if (item != null && queueItemIsValid(item.getString(ASSET_ID), item.getString(ASSET_PATH))) {
                    incoming.add(item);
                }
            }
            if (incoming.isEmpty()) {
                call.reject("No valid queue items");
                return;
            }
            synchronized (playbackQueueLock) {
                if (playbackQueueItems.isEmpty()) {
                    call.reject("Queue is empty");
                    return;
                }
                int insertAt = playbackQueueItems.size();
                if (call.getData() != null && call.getData().has("index")) {
                    insertAt = call.getInt("index", insertAt);
                }
                if (insertAt < 0) {
                    insertAt = 0;
                }
                if (insertAt > playbackQueueItems.size()) {
                    insertAt = playbackQueueItems.size();
                }
                playbackQueueItems.addAll(insertAt, incoming);
                if (playbackQueueIndex >= insertAt) {
                    playbackQueueIndex += incoming.size();
                }
            }
            refreshQueueMediaSessionActions();
            call.resolve(buildQueueState());
        } catch (Exception e) {
            call.reject("Failed to add queue items: " + e.getMessage());
        }
    }

    @PluginMethod
    public void queueRemove(PluginCall call) {
        String assetId = call.getString(ASSET_ID);
        int requestedIndex = call.getData() != null && call.getData().has("index") ? call.getInt("index", -1) : -1;
        JSObject removed;
        int removedIndex;
        boolean removedCurrent;
        synchronized (playbackQueueLock) {
            if (playbackQueueItems.isEmpty()) {
                call.reject("Queue is empty");
                return;
            }
            removedIndex = requestedIndex;
            if (removedIndex < 0 && isStringValid(assetId)) {
                for (int i = 0; i < playbackQueueItems.size(); i++) {
                    if (assetId.equals(playbackQueueItems.get(i).getString(ASSET_ID))) {
                        removedIndex = i;
                        break;
                    }
                }
            }
            if (removedIndex < 0 || removedIndex >= playbackQueueItems.size()) {
                call.reject("Queue item was not found");
                return;
            }
            removed = playbackQueueItems.remove(removedIndex);
            removedCurrent = removedIndex == playbackQueueIndex;
            if (playbackQueueIndex > removedIndex) {
                playbackQueueIndex -= 1;
            }
            if (playbackQueueItems.isEmpty()) {
                playbackQueueIndex = -1;
            } else if (removedCurrent && playbackQueueIndex >= playbackQueueItems.size()) {
                playbackQueueIndex = playbackQueueItems.size() - 1;
            }
        }
        refreshQueueMediaSessionActions();
        if (playbackQueueItems.isEmpty()) {
            if (removedCurrent && removed != null) {
                try {
                    stopAudio(removed.getString(ASSET_ID), false, 0);
                } catch (Exception e) {
                    Log.w(TAG, "Failed to stop removed queue item", e);
                }
            }
            call.resolve(buildQueueState());
            return;
        }
        if (removedCurrent) {
            int nextIndex;
            synchronized (playbackQueueLock) {
                nextIndex = playbackQueueIndex;
            }
            selectQueueIndex(nextIndex, "remove", call);
            return;
        }
        call.resolve(buildQueueState());
    }

    private void selectQueueIndex(int index, String reason, PluginCall call) {
        try {
            JSObject item;
            synchronized (playbackQueueLock) {
                item = playbackQueueItems.get(index);
            }
            preloadQueueItem(item);
            synchronized (playbackQueueLock) {
                playbackQueueIndex = index;
            }
            String assetId = item.getString(ASSET_ID);
            playQueueAsset(assetId, reason);
            if (call != null) {
                call.resolve(buildQueueState());
            }
        } catch (Exception e) {
            if (call != null) {
                call.reject("Failed to move queue: " + e.getMessage());
            } else {
                // Automatic advance has no caller to reject: the queue stays on its current index.
                Log.w(TAG, "Queue advance (" + reason + ") failed, staying on current item: " + e.getMessage());
            }
        }
    }

    private void playQueueAsset(String assetId, String reason) throws Exception {
        if (!audioAssetList.containsKey(assetId)) {
            throw new Exception("Queue asset is not loaded");
        }
        suppressQueueAdvance.remove(assetId);
        if (isStringValid(currentlyPlayingAssetId) && !currentlyPlayingAssetId.equals(assetId)) {
            stopAudio(currentlyPlayingAssetId, false, 0);
        }
        AudioAsset asset = audioAssetList.get(assetId);
        currentlyPlayingAssetId = assetId;
        asset.play(0);
        updateTrackedPlaybackState(assetId, PlaybackStateCompat.STATE_PLAYING);
        notifyPlaybackState(assetId, reason);
        notifyQueueChange(assetId, playbackQueueIndex, reason);
        updateNotification(assetId);
    }

    private void preloadQueueItem(JSObject item) throws Exception {
        initSoundPool();

        String assetId = item.getString(ASSET_ID);
        String assetPath = item.getString(ASSET_PATH);
        if (!isStringValid(assetId) || !isStringValid(assetPath) || audioAssetList.containsKey(assetId)) {
            return;
        }
        // A preload() for the same ID is still loading on the worker: fail before the caller changes queue state.
        final AssetReservation reservation = new AssetReservation(AssetReservation.QUEUE_GENERATION);
        if (!reserveAssetId(assetId, reservation)) {
            if (audioAssetList.containsKey(assetId)) {
                // Published meanwhile; the reservation holder is a duplicate preload that will be rejected.
                return;
            }
            throw new Exception("Queue asset is still loading: " + assetId);
        }
        try {
            // Checked under the reservation so a preload that published first is reused, not replaced and leaked.
            if (audioAssetList.containsKey(assetId)) {
                return;
            }
            preloadReservedQueueItem(item, assetId, assetPath);
        } finally {
            releaseAssetId(assetId, reservation);
        }
    }

    private void preloadReservedQueueItem(JSObject item, String assetId, String assetPath) throws Exception {
        boolean isLocalUrl = item.optBoolean("isUrl", false);
        float volume = (float) item.optDouble(VOLUME, 1.0);
        int audioChannelNum = item.optInt(AUDIO_CHANNEL_NUM, 1);
        JSObject headersObj = item.getJSObject("headers");
        Map<String, String> metadataMap = readNotificationMetadata(item.getJSObject(NOTIFICATION_METADATA));

        AudioAsset asset = loadAudioAsset(assetId, assetPath, isLocalUrl, volume, audioChannelNum, headersObj);
        if (asset == null) {
            throw new Exception("Failed to load queue asset");
        }
        if (asset instanceof RemoteAudioAsset) {
            ((RemoteAudioAsset) asset).awaitPlayersInitialized();
        }
        asset.setCompletionListener(this::dispatchComplete);
        // Metadata is installed only together with the loaded asset.
        publishAsset(assetId, asset, metadataMap);
    }

    private JSObject buildQueueState() {
        synchronized (playbackQueueLock) {
            JSObject state = new JSObject();
            state.put("count", playbackQueueItems.size());
            state.put("index", playbackQueueIndex);
            com.getcapacitor.JSArray ids = new com.getcapacitor.JSArray();
            for (JSObject item : playbackQueueItems) {
                ids.put(item.getString(ASSET_ID));
            }
            state.put("assetIds", ids);
            if (playbackQueueIndex >= 0 && playbackQueueIndex < playbackQueueItems.size()) {
                state.put("assetId", playbackQueueItems.get(playbackQueueIndex).getString(ASSET_ID));
            } else {
                state.put("assetId", "");
            }
            return state;
        }
    }

    private void notifyQueueChange(String assetId, int index, String reason) {
        JSObject event = new JSObject();
        event.put("assetId", assetId);
        event.put("index", index);
        event.put("reason", reason);
        notifyListeners("queueChange", event);
    }

    private String resolveAudioRoute() {
        if (audioManager == null) {
            return "speaker";
        }
        if (audioManager.isBluetoothA2dpOn() || audioManager.isWiredHeadsetOn()) {
            return "external";
        }
        if (audioManager.isSpeakerphoneOn()) {
            return "speaker";
        }
        if (audioManager.getMode() == AudioManager.MODE_IN_COMMUNICATION) {
            return "earpiece";
        }
        return "speaker";
    }

    private void notifyAudioRouteChange(String route) {
        JSObject event = new JSObject();
        event.put("route", route);
        notifyListeners("audioRouteChange", event);
    }
}
