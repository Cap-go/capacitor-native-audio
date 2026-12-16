<a id="native-audio"></a>

# Capacitor Native Audio Plugin

Play sound effects, music and streams with native audio engines in your Capacitor app: low latency playback, background audio, lock screen controls and HLS streams on iOS and Android.

`@capgo/capacitor-native-audio` is a Capacitor plugin for iOS (AVFoundation), Android (Media3 ExoPlayer) and Web (HTMLAudio plus Media Session for queues), usable in Ionic and plain Capacitor apps.

<a href="https://capgo.app/?ref=plugin_native_audio"><img src="https://capgo.app/readme-banner.svg?repo=Cap-go/capacitor-native-audio" alt="Capgo - Build Capacitor apps with AI, ship updates instantly" /></a>

<div align="center">
  <p><b>Capgo</b>: push fixes to your Capacitor users in minutes, build signed iOS and Android apps without a Mac, and roll back in one click.</p>
  <h2><a href="https://capgo.app/register/?ref=plugin_native_audio">➡️ Get started for free</a></h2>
  <p>14-day free trial</p>
</div>

> 🤖 **Building with an AI coding agent?** Install [Capgo skills](https://capgo.app/skills/?ref=plugin_native_audio) so Claude Code, Codex, Cursor, Copilot, or Gemini CLI know how to install and use `@capgo/capacitor-native-audio` in your Capacitor app: `npx skills add Cap-go/capgo-skills`. Then ask your agent: *"Add @capgo/capacitor-native-audio to my Capacitor app and wire it up."* [Agent setup guides](https://capgo.app/agents/?ref=plugin_native_audio) · [Hosted MCP](https://capgo.app/docs/ai/mcp/?ref=plugin_native_audio)

<p align="center">
  <img src="https://raw.githubusercontent.com/Cap-go/capacitor-native-audio/main/assets/github-social-preview.png" alt="@capgo/capacitor-native-audio for Capacitor apps" width="300" />
</p>

## Built and maintained with AI

We build, improve and fix our plugins with heavy use of AI, so issues usually get fixed in under a day and pull requests get feedback the same day. A human still reviews, tests and merges 50+ pull requests daily.

- Most plugin issues get a fix pull request the same day, often within a couple of hours, and are usually resolved in one to two days.
- Every pull request goes through our AI review system, usually within minutes.
- Our AI pre-checks tests, code review, conventions and security, then a human reviews, tests and merges.
- A human, Martin, reviews, tests and merges 50+ pull requests every day.
- In the last 90 days, 95% of plugin issues were resolved.

[Learn more about how we build with AI](https://capgo.app/docs/plugins/ai-engineering/)

<a id="why-pick-native-audio"></a>

## Why use the Capacitor Native Audio plugin?

**`@capgo/capacitor-native-audio`** is the free, native Capacitor 9 audio stack for sound effects, music, podcasts, and guided audio in one plugin. Keep your existing `preload` / `play` workflow and add lock screen playback, queues, and UI sync without switching packages.

Full reference: [Capacitor Native Audio plugin documentation](https://capgo.app/docs/plugins/native-audio/)

### Playlist queue with lock screen skip

`setQueue()`, `queueNext()`, `queuePrevious()`, and `queueSelect()` drive multi-track sessions. iOS and Android wire skip actions to the lock screen and media notification. See the [Capacitor Native Audio playlist queue guide](https://capgo.app/docs/plugins/native-audio/playlist-queue/) and repo `docs/PLAYLIST.md`.

### Playback snapshot

`getPlaybackState()` returns asset id, play/pause/stop, position, and duration when a screen mounts after playback already started. Pairs with `playbackState` events from transport and lock screen controls.

### Progress events

`configure({ progressInterval })` sets how often `progress` fires for scrubbers and chapters. `currentTime` still updates about every 100ms for precise UI.

### Audio routing

`setSpeaker()`, `setEarpiece()`, and `getAudioRoute()` on iOS and Android for voice-heavy apps. `audioRouteChange` fires when those APIs change routing (not when headphones or Bluetooth connect on their own). On Android it tracks speakerphone mode from `setSpeaker()` / `setEarpiece()`.

## Key features

- **Preload and play**: `preload()`, `play()`, `playOnce()`, `pause()`, `resume()`, `loop()` and `stop()`.
- **Playlist queue**: `setQueue()`, `queueNext()`, `queuePrevious()`, `queueSelect()`, `getQueueState()` with lock screen skip on iOS and Android.
- **Sources**: local files, `file://` paths, remote `https://` URLs and M3U8 HLS streams.
- **Controls**: `setVolume()`, `setRate()` (0.25x to 4x), `setCurrentTime()`, `getPlaybackState()`, `getRate()`.
- **Background and focus**: `configure()` sets audio focus, background playback, progress interval, and Now Playing controls on iOS and Android.
- **Events**: `complete`, `currentTime`, `progress`, `playbackState`, `queueChange`, and `audioRouteChange` (native routing).
- **Routing**: `setSpeaker()` and `setEarpiece()` on iOS and Android for voice-style apps.
- **Platforms**: iOS (AVFoundation), Android (Media3 ExoPlayer), and Web (HTMLAudio plus Media Session for queues).

<h3 align="center">Native Audio</h3>
<p align="center">
  <strong>
    <code>@capgo/capacitor-native-audio</code>
  </strong>
</p>
<p align="center">Capacitor plugin for playing sounds.</p>

<p align="center">
  <img src="https://img.shields.io/maintenance/yes/2023?style=flat-square" alt="Maintenance status badge" />
  <a href="https://github.com/Cap-go/capacitor-native-audio/actions?query=workflow%3A%22Test+and+Build+Plugin%22"><img src="https://img.shields.io/github/workflow/status/Cap-go/capacitor-native-audio/Test%20and%20Build%20Plugin?style=flat-square" alt="CI status badge" /></a>
  <a href="https://www.npmjs.com/package/@capgo/capacitor-native-audio"><img src="https://img.shields.io/npm/l/@capgo/capacitor-native-audio?style=flat-square" alt="NPM license badge" /></a>
<br>
  <a href="https://www.npmjs.com/package/@capgo/capacitor-native-audio"><img src="https://img.shields.io/npm/dw/@capgo/capacitor-native-audio?style=flat-square" alt="NPM weekly downloads badge" /></a>
  <a href="https://www.npmjs.com/package/@capgo/capacitor-native-audio"><img src="https://img.shields.io/npm/v/@capgo/capacitor-native-audio?style=flat-square" alt="NPM version badge" /></a>
<!-- ALL-CONTRIBUTORS-BADGE:START - Do not remove or modify this section -->
<a href="#contributors-"><img src="https://img.shields.io/badge/all%20contributors-6-orange?style=flat-square" alt="All contributors badge" /></a>
<!-- ALL-CONTRIBUTORS-BADGE:END -->
</p>

## About the Capacitor Native Audio plugin

Capacitor plugin for native audio engine.
Capacitor V8 - ✅ Support!

Support local file, remote URL, and m3u8 stream

Click on video to see example 💥

<a href="https://www.youtube.com/watch?v=XpUGlWWtwHs"><img src="https://img.youtube.com/vi/XpUGlWWtwHs/0.jpg" alt="YouTube video: Capacitor Native Audio plugin example" width="300" /></a>

## Why Native Audio?

Pick `@capgo/capacitor-native-audio` when you need one **free**, **native** audio stack for Capacitor 9: sound effects, long-form music, podcasts, and guided audio in the same plugin. You keep your existing `preload`/`play` flow, and you can add queues, lock screen controls, and UI sync helpers without switching plugins.

### New in 8.5: playlist and UI sync

- **Queue API** for multi-track sessions with `queueChange` events and notification skip controls.
- **`getPlaybackState()`** snapshots for screens that mount after playback already started.
- **`progress` events** on a configurable interval for scrubbers and chapter markers.
- **Speaker and earpiece routing** on native platforms for voice-heavy apps.

The only **free**, **full-featured** audio playback plugin for Capacitor:

- **HLS/M3U8 streaming** - Play live audio streams and adaptive bitrate content
- **Remote URLs** - Stream from HTTP/HTTPS sources with built-in caching
- **Low-latency playback** - Optimized native audio engine for sound effects and music
- **Full control** - Play, pause, resume, loop, seek, volume, playback rate
- **Multiple channels** - Play multiple audio files simultaneously
- **Background playback** - Continue playing when app is backgrounded
- **Notification center display** - Show audio metadata in iOS Control Center and Android notifications
- **Position tracking** - Real-time currentTime events (100ms intervals)
- **Modern package management** - Supports both Swift Package Manager (SPM) and CocoaPods (SPM-ready for Capacitor 9)
- **Same JavaScript API** - Compatible interface with paid alternatives
- **Support player notification center** - Play, pause, show cover for your user when long playing audio.

Perfect for music players, podcast apps, games, meditation apps, and any audio-heavy application.

## Maintainers

| Maintainer      | GitHub                              | Social                                  |
| --------------- | ----------------------------------- | --------------------------------------- |
| Martin Donadieu | [riderx](https://github.com/riderx) | [Telegram](https://t.me/martindonadieu) |

Mainteinance Status: Actively Maintained

## Preparation

All audio files must be with the rest of your source files.

First make your sound file end up in your built code folder, example in folder `BUILDFOLDER/assets/sounds/FILENAME.mp3`
Then use it in preload like that `assets/sounds/FILENAME.mp3`

## Documentation

Read the full [Capacitor Native Audio plugin documentation](https://capgo.app/docs/plugins/native-audio/) on the Capgo docs.

<a id="compatibility"></a>

## Capacitor version compatibility

| Plugin version | Capacitor compatibility | Maintained |
| -------------- | ----------------------- | ---------- |
| v9.\*.\* | v9.\*.\* | ✅ |
| v8.\*.\* | v8.\*.\* | On demand |
| v7.\*.\*       | v7.\*.\*                | On demand   |
| v6.\*.\*       | v6.\*.\*                | ❌          |
| v5.\*.\*       | v5.\*.\*                | ❌          |

> **Note:** The major version of this plugin follows the major version of Capacitor. Use the version that matches your Capacitor installation (e.g., plugin v9 for Capacitor 9). Only the latest major version is actively maintained.

<a id="installation"></a>

## Install the Capacitor Native Audio plugin

You can use our AI-Assisted Setup to install the plugin. Add the Capgo skills to your AI tool using the following command:

```bash
npx skills add https://github.com/cap-go/capacitor-skills --skill capacitor-plugins
```

Then use the following prompt:

```text
Use the `capacitor-plugins` skill from `cap-go/capacitor-skills` to install the `@capgo/capacitor-native-audio` plugin in my project.
```

If you prefer Manual Setup, install the plugin by running the following commands and follow the platform-specific instructions below:

To use npm

```bash
npm install @capgo/capacitor-native-audio
```

To use yarn

```bash
yarn add @capgo/capacitor-native-audio
```

Sync native files

```bash
npx cap sync
```

On iOS, Android and Web, no further steps are needed.

### Swift Package Manager

You can also consume the iOS implementation via Swift Package Manager. In Xcode open **File → Add Package…**, point it at `https://github.com/Cap-go/capacitor-native-audio.git`, and select the `CapgoCapacitorNativeAudio` library product. The package supports iOS 16 and newer alongside Capacitor 9.

## Configuration

### Optional HLS/m3u8 Streaming (Android)

By default, HLS streaming support is **enabled** for backward compatibility. However, it adds approximately **4MB** to your Android APK size due to the `media3-exoplayer-hls` dependency.

If you don't need HLS/m3u8 streaming support, you can disable it to reduce your APK size:

```typescript
// capacitor.config.ts
import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.example.app',
  appName: 'My App',
  plugins: {
    NativeAudio: {
      hls: false  // Disable HLS to reduce APK size by ~4MB
    }
  }
};

export default config;
```

After changing the configuration, run:

```bash
npx cap sync
```

**Notes:**
- iOS uses native AVPlayer for HLS, so this setting only affects Android
- If HLS is disabled and you try to play an `.m3u8` file, you'll get a clear error message explaining how to enable it
- The default is `hls: true` to maintain backward compatibility

### Notification icons (Android)

The media notification uses the system media icons. To match your app, add white-on-transparent drawables under `android/app/src/main/res/drawable/` and name them in `capacitor.config.ts`:

```typescript
const config: CapacitorConfig = {
  plugins: {
    NativeAudio: {
      smallIcon: 'ic_notification',
      seekBackwardIcon: 'ic_seek_backward',
      seekForwardIcon: 'ic_seek_forward',
    },
  },
};
```

The value is the drawable resource name, without `@drawable/` or a file extension. If a name is missing or the resource does not exist, the plugin keeps the default icon. iOS draws the lock screen and Control Center controls itself.

<docgen-config>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->



</docgen-config>

## Supported methods

| Name           | Android | iOS | Web |
|:---------------| :------ | :-- | :-- |
| configure      | ✅      | ✅  | partial (`progressInterval` only) |
| preload        | ✅      | ✅  | ✅  |
| play           | ✅      | ✅  | ✅  |
| pause          | ✅      | ✅  | ✅  |
| resume         | ✅      | ✅  | ✅  |
| loop           | ✅      | ✅  | ✅  |
| stop           | ✅      | ✅  | ✅  |
| unload         | ✅      | ✅  | ✅  |
| setVolume      | ✅      | ✅  | ✅  |
| getDuration    | ✅      | ✅  | ✅  |
| setCurrentTime | ✅      | ✅  | ✅  |
| getCurrentTime | ✅      | ✅  | ✅  |
| isPlaying      | ✅      | ✅  | ✅  |
| setQueue       | ✅      | ✅  | ✅  |
| queueNext      | ✅      | ✅  | ✅  |
| queuePrevious  | ✅      | ✅  | ✅  |
| queueSelect    | ✅      | ✅  | ✅  |
| queueAdd       | ✅      | ✅  | ✅  |
| queueRemove    | ✅      | ✅  | ✅  |
| setRepeatMode  | ✅      | ✅  | ✅  |
| getQueueState  | ✅      | ✅  | ✅  |
| clearQueue     | ✅      | ✅  | ✅  |
| getPlaybackState | ✅    | ✅  | ✅  |
| getRate        | ✅      | ✅  | ✅  |
| setSpeaker     | ✅      | ✅  | emits `audioRouteChange` |
| setEarpiece    | ✅      | ✅  | emits `audioRouteChange` |
| getAudioRoute  | ✅      | ✅  | last requested route |

See [docs/MIGRATION.md](docs/MIGRATION.md) for migration notes and [docs/PLAYLIST.md](docs/PLAYLIST.md) for a queue example.

## Usage

[Example repository](https://github.com/bazuka5801/native-audio-example)

### Notification Center Display (iOS & Android)

You can display audio playback information in the system notification center. This is perfect for music players, podcast apps, and any app that plays audio in the background.

> **⚠️ Important iOS Behavior**
> 
> Enabling `showNotification: true` changes how your app's audio interacts with other apps on iOS:
> 
> - **With notifications enabled** (showNotification: true): Your audio will **interrupt** other apps' audio (like Spotify, Apple Music, etc.). This is required for Now Playing controls to appear in Control Center and on the lock screen.
> - **With notifications disabled** (showNotification: false): Your audio will **mix** with other apps' audio, allowing background music to continue playing.
> 
> **When to use each:**
> - ✅ Use `showNotification: true` for: Music players, podcast apps, audiobook players (primary audio source)
> - ❌ Use `showNotification: false` for: Sound effects, notification sounds, secondary audio where mixing is preferred
> 
> See [Issue #202](https://github.com/Cap-go/capacitor-native-audio/issues/202) for technical details.

**Step 1: Configure the plugin with notification support**

```typescript
import { NativeAudio } from '@capgo/capacitor-native-audio'

// Enable notification center display
await NativeAudio.configure({
  showNotification: true,
  background: true  // Also enable background playback
});
```

**Step 2: Preload audio with metadata**

```typescript
await NativeAudio.preload({
  assetId: 'song1',
  assetPath: 'https://example.com/song.mp3',
  isUrl: true,
  notificationMetadata: {
    title: 'My Song Title',
    artist: 'Artist Name',
    album: 'Album Name',
    artworkUrl: 'https://example.com/artwork.jpg'  // Can be local or remote URL
  }
});
```

**Step 3: Play the audio**

```typescript
// When you play the audio, it will automatically appear in the notification center
await NativeAudio.play({ assetId: 'song1' });
```

The notification will:
- Show the title, artist, and album information
- Display the artwork/album art (if provided)
- Include media controls (play/pause/stop buttons)
- Automatically update when audio is paused/resumed
- Automatically clear when audio is stopped
- Work on both iOS and Android

**Media Controls:**
Users can control playback directly from:
- iOS: Control Center, Lock Screen, CarPlay
- Android: Notification tray, Lock Screen, Android Auto

The media control buttons automatically handle:
- **Play** - Resumes paused audio
- **Pause** - Pauses playing audio
- **Stop** - Stops audio and clears the notification
- **Skip backward** - Seeks backward. Default is 15 seconds (`seekBackwardSeconds`)
- **Skip forward** - Seeks forward. Default is 15 seconds (`seekForwardSeconds`)
- **Previous / Next** - Changes the queue item when the queue has more than one track

If you need to keep your app UI synchronized with Android notification or lock-screen controls,
listen for the `playbackState` event. It emits the `assetId`, resolved state, reason, and the latest
position/duration snapshot after remote transport actions.

**Android Notification Controls:**
On Android, a single track shows three actions:
1. ⏪ **Skip backward** - Default 15 seconds
2. ▶️/⏸️ **Play/Pause** - Toggle playback (icon updates automatically)
3. ⏩ **Skip forward** - Default 15 seconds

When a queue has more than one item, Previous and Next are added on the outside. The compact notification then shows Previous, Play/Pause, and Next. Skip backward and skip forward stay on the expanded notification.

Skip buttons are available when `showNotification: true`. Change the interval with `seekBackwardSeconds` and `seekForwardSeconds` in `configure()`.

**Notes:**
- All metadata fields are optional
- Artwork can be a local file path or remote URL
- The notification only appears when `showNotification: true` is set in configure()
- ⚠️ **iOS:** Enabling notifications will interrupt other apps' audio (see warning above)
- iOS: Uses MPNowPlayingInfoCenter with MPRemoteCommandCenter
- Android: Uses MediaSession with NotificationCompat.MediaStyle

### Android Background Playback @since 8.2.0

By default, Android pauses audio when the app is backgrounded or the screen is locked. `backgroundPlayback: true` skips that pause. With `showNotification: true`, the plugin starts `AudioPlaybackService` and posts the playback notification as a media foreground service, so Android can keep the process alive.

> **Android setup**
>
> 1. Declare the permissions below in the app `AndroidManifest.xml`
> 2. Call `configure()` with `backgroundPlayback: true` and `showNotification: true`
>
> The service is already merged from the plugin. Do not register a second service.

**Step 1: Add the permissions**

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
```

`FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` are required from Android 14 to start the service. `WAKE_LOCK` lets the service keep the CPU awake while audio is playing. If the foreground service permissions are missing, playback still starts and the plugin logs a warning. Android may then stop it in the background.

**Step 2: Configure and play**

```typescript
import { NativeAudio } from '@capgo/capacitor-native-audio';

await NativeAudio.configure({
  backgroundPlayback: true,
  showNotification: true,
  focus: true,
  seekBackwardSeconds: 15,
  seekForwardSeconds: 30,
});

await NativeAudio.preload({
  assetId: 'meditation',
  assetPath: 'audio/meditation.mp3',
  notificationMetadata: {
    title: 'Meditation Session',
    artist: 'Your App Name',
  },
});

await NativeAudio.play({ assetId: 'meditation' });
```

The service starts when the notification is shown, and stops when playback is stopped or the notification is cleared. Pause keeps the service so a lock-screen resume still works.

**How it works:**
- Without `backgroundPlayback: true`: the plugin pauses audio when the app enters the background
- With `backgroundPlayback: true`: the plugin leaves playback running and, when the notification is visible, holds a media foreground service

**iOS:** `backgroundPlayback` is ignored. Enable the Audio background mode (`UIBackgroundModes` = `audio`) and use `showNotification: true` for Control Center and the lock screen.

**Notes:**
- Combine `backgroundPlayback` with `showNotification`. The service uses that media notification
- On Android 14 and newer the service type is `mediaPlayback`

## Play Once (Fire-and-Forget) @since 7.11.0

For simple one-shot audio playback (sound effects, notifications, etc.), use `playOnce()` which handles the entire asset lifecycle automatically:

```typescript
// Basic usage - automatic cleanup after playback
await NativeAudio.playOnce({
  assetPath: 'audio/notification.mp3',
});

// With volume control
await NativeAudio.playOnce({
  assetPath: 'audio/beep.wav',
  volume: 0.8,
});

// Remote audio with notification metadata
await NativeAudio.playOnce({
  assetPath: 'https://example.com/audio.mp3',
  isUrl: true,
  autoPlay: true,
  notificationMetadata: {
    title: 'Song Name',
    artist: 'Artist Name',
  }
});

// Temporary file with automatic deletion
await NativeAudio.playOnce({
  assetPath: 'file:///path/to/temp-audio.wav',
  deleteAfterPlay: true, // File deleted after playback completes
  volume: 0.5,
});
```

#### Advanced: Manual Control

If you need to control playback timing, set `autoPlay: false` and use the returned `assetId`:

```typescript
const { assetId } = await NativeAudio.playOnce({
  assetPath: 'audio/sound.wav',
  autoPlay: false,
});

// Play later when needed
await NativeAudio.play({ assetId });

// Stop if needed (will auto-cleanup)
await NativeAudio.stop({ assetId });
```

**Key Features:**
- ✅ Automatic asset loading and unloading
- ✅ Cleanup on completion or error
- ✅ Optional file deletion after playback
- ✅ Notification metadata support
- ✅ Works with local files and remote URLs

**Notes:**
- Assets are automatically cleaned up after playback completes or on error
- `deleteAfterPlay` only works for local `file://` URLs, not remote URLs
- The returned `assetId` can be used with `play()`, `stop()`, `unload()` methods
- Manual cleanup via `stop()` or `unload()` is optional but supported

## Example app

This repository now ships with an interactive Capacitor project under `example-app/` that exercises the main APIs on web, iOS, and Android shells.

```bash
cd example-app
bun install
bun run dev      # start the web playground
bun run sync     # optional: generate iOS/Android platforms
bun run ios      # open the iOS shell app
bun run android  # open the Android shell app
```

The UI demonstrates local asset preloading, remote streaming, playback controls, looping, live position updates, and cache clearing for remote audio.

```typescript
import {NativeAudio} from '@capgo/capacitor-native-audio'


/**
 * This method will load more optimized audio files for background into memory.
 * @param assetPath - relative path of the file, absolute url (file://) or remote url (https://)
 *        assetId - unique identifier of the file
 *        audioChannelNum - number of audio channels
 *        isUrl - pass true if assetPath is a `file://` url
 * @returns void
 */
NativeAudio.preload({
    assetId: "fire",
    assetPath: "assets/sounds/fire.mp3",
    audioChannelNum: 1,
    isUrl: false
});

/**
 * This method will play the loaded audio file if present in the memory.
 * @param assetId - identifier of the asset
 * @param time - (optional) play with seek. example: 6.0 - start playing track from 6 sec
 * @param delay - (optional) delay the audio. default is 0s
 * @param fadeIn - (optional) whether fade in the audio. default is false
 * @param fadeOut - (optional) whether fade out the audio. default is false
 * @param fadeInDuration - (optional) fade in duration in seconds. only used if fadeIn is true. default is 1s
 * @param fadeOutDuration - (optional) fade out duration in seconds. only used if fadeOut is true. default is 1s
 * @param fadeOutStartTime - (optional) time in seconds from the start of the audio to start fading out. only used if fadeOut is true. default is fadeOutDuration before end of audio.
 * @returns void
 */
NativeAudio.play({
    assetId: 'fire',
    // time: 6.0 - seek time
    // volume: 0.4,
    // delay: 1.0,
    // fadeIn: true,
    // fadeOut: true,
    // fadeInDuration: 2,
    // fadeOutDuration: 2
    // fadeOutStartTime: 2
});

/**
 * This method will loop the audio file for playback.
 * @param assetId - identifier of the asset
 * @returns void
 */
NativeAudio.loop({
  assetId: 'fire',
});


/**
 * This method will stop the audio file if it's currently playing.
 * @param assetId - identifier of the asset
 * @param fadeOut - (optional) whether fade out the audio before stopping. default is false
 * @param fadeOutDuration - (optional) fade out duration in seconds. default is 1s
 * @returns void
 */
NativeAudio.stop({
  assetId: 'fire',
  // fadeOut: true,
  // fadeOutDuration: 2
});

/**
 * This method will unload the audio file from the memory.
 * @param assetId - identifier of the asset
 * @returns void
 */
NativeAudio.unload({
  assetId: 'fire',
});

/**
 * This method will set the new volume for a audio file.
 * @param assetId - identifier of the asset
 *        volume - numerical value of the volume between 0.1 - 1.0 default 1.0
 *        duration - time over which to fade to the target volume, in seconds. default is 0s (immediate)
 * @returns void
 */
NativeAudio.setVolume({
  assetId: 'fire',
  volume: 0.4,
  // duration: 2
});

/**
 * this method will get the duration of an audio file.
 * only works if channels == 1
 */
NativeAudio.getDuration({
  assetId: 'fire'
})
.then(result => {
  console.log(result.duration);
})

/**
 * this method will get the current time of a playing audio file.
 * only works if channels == 1
 */
NativeAudio.getCurrentTime({
  assetId: 'fire'
})
.then(result => {
  console.log(result.currentTime);
})

/**
 * this method will set the current time of a playing audio file.
 * @param assetId - identifier of the asset
*  time - time to set the audio, in seconds
 */
NativeAudio.setCurrentTime({
  assetId: 'fire',
  time: 6.0
})

/**
 * This method will return false if audio is paused or not loaded.
 * @param assetId - identifier of the asset
 * @returns {isPlaying: boolean}
 */
NativeAudio.isPlaying({
  assetId: 'fire'
})
.then(result => {
  console.log(result.isPlaying);
})
```

## Migrating from v8 to v9

v9 of `@capgo/capacitor-native-audio` targets Capacitor 9. Update Capacitor and this plugin together, then sync the native projects:

```bash
npm install @capacitor/core@^9.0.0 @capacitor/cli@^9.0.0 @capacitor/ios@^9.0.0 @capacitor/android@^9.0.0 @capgo/capacitor-native-audio@^9.0.0
npx cap sync
```

Capacitor 9 needs Node.js 24+, iOS 16+ (Xcode 27) and Android minSdk 26 / compileSdk 37. Follow the official [Capacitor 9 update guide](https://capacitorjs.com/docs/updating/9-0) for the app side changes.

No plugin API was removed: the JavaScript API of v9 is the same as v8.

<!-- capgo-related-plugins:start -->
## Related Capgo Plugins

### Looking for a smaller, single-purpose plugin?

If you only need one isolated capability from this plugin without the full feature set:

- [`@capgo/capacitor-audio-session`](https://github.com/Cap-go/capacitor-audiosession) ([docs](https://capgo.app/docs/plugins/audiosession/)) — Focused alternative if you only need Querying & overriding audio output routes and listening to audio route changes & interruptions. Minimal iOS AudioSession plugin when you play audio via HTML5 `<audio>`, WebAudio, or WebRTC and only need route/interruption monitoring and speaker/receiver override.
- [`@capgo/capacitor-media-session`](https://github.com/Cap-go/capacitor-media-session) ([docs](https://capgo.app/docs/plugins/media-session/)) — Focused alternative if you only need OS lockscreen, Control Center, and Android notification media controls, metadata, and playback position state. Standalone Media Session bridge (`setMetadata`, `setPlaybackState`, `setActionHandler`, `setPositionState`) for apps playing audio/video via HTML5 `<audio>`/`<video>` or a third-party player.
- [`@capgo/capacitor-mute`](https://github.com/Cap-go/capacitor-mute) ([docs](https://capgo.app/docs/plugins/mute/)) — Focused alternative if you only need Handling the iOS hardware mute switch (`ignoreSilent` in `native-audio` vs `isMuted()` detection in `mute`). Tiny single-method detector (`isMuted()`) to inspect the iOS hardware silent switch without adopting a native audio playback engine.

### Complementary Capgo plugins

- [`@capgo/capacitor-audio-recorder`](https://github.com/Cap-go/capacitor-audio-recorder) ([docs](https://capgo.app/docs/plugins/audio-recorder/)) — Native audio recording (start/pause/resume/stop, amplitude metering) across iOS, Android, and Web. Recording counterpart to `capacitor-native-audio` playback.
<!-- capgo-related-plugins:end -->

<a id="api"></a>

## Capacitor Native Audio plugin API

<docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### configure(...)

```typescript
configure(options: ConfigureOptions) => Promise<void>
```

Configure the audio player

| Param         | Type                                                          |
| ------------- | ------------------------------------------------------------- |
| **`options`** | <code><a href="#configureoptions">ConfigureOptions</a></code> |

**Since:** 5.0.0

--------------------


### preload(...)

```typescript
preload(options: PreloadOptions) => Promise<void>
```

Load an audio file

| Param         | Type                                                      |
| ------------- | --------------------------------------------------------- |
| **`options`** | <code><a href="#preloadoptions">PreloadOptions</a></code> |

**Since:** 5.0.0

--------------------


### playOnce(...)

```typescript
playOnce(options: PlayOnceOptions) => Promise<PlayOnceResult>
```

Play an audio file once with automatic cleanup

Method designed for simple, single-shot audio playback,
such as notification sounds, UI feedback, or other short audio clips
that don't require manual state management.

**Key Features:**
- **Fire-and-forget**: No need to manually preload, play, stop, or unload
- **Auto-cleanup**: Asset is automatically unloaded after playback completes
- **Optional file deletion**: Can delete local files after playback (useful for temp files)
- **Returns assetId**: Can still control playback if needed (pause, stop, etc.)

**Use Cases:**
- Notification sounds
- UI sound effects (button clicks, alerts)
- Short audio clips that play once
- Temporary audio files that should be cleaned up

**Comparison with regular play():**
- `play()`: Requires manual preload, play, and unload steps
- `playOnce()`: Handles everything automatically with a single call

| Param         | Type                                                        |
| ------------- | ----------------------------------------------------------- |
| **`options`** | <code><a href="#playonceoptions">PlayOnceOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#playonceresult">PlayOnceResult</a>&gt;</code>

**Since:** 7.11.0

--------------------


### isPreloaded(...)

```typescript
isPreloaded(options: PreloadOptions) => Promise<{ found: boolean; }>
```

Check if an audio file is preloaded

| Param         | Type                                                      |
| ------------- | --------------------------------------------------------- |
| **`options`** | <code><a href="#preloadoptions">PreloadOptions</a></code> |

**Returns:** <code>Promise&lt;{ found: boolean; }&gt;</code>

**Since:** 6.1.0

--------------------


### play(...)

```typescript
play(options: AssetPlayOptions) => Promise<void>
```

Play an audio file

| Param         | Type                                                          |
| ------------- | ------------------------------------------------------------- |
| **`options`** | <code><a href="#assetplayoptions">AssetPlayOptions</a></code> |

**Since:** 5.0.0

--------------------


### pause(...)

```typescript
pause(options: AssetPauseOptions) => Promise<void>
```

Pause an audio file

| Param         | Type                                                            |
| ------------- | --------------------------------------------------------------- |
| **`options`** | <code><a href="#assetpauseoptions">AssetPauseOptions</a></code> |

**Since:** 5.0.0

--------------------


### resume(...)

```typescript
resume(options: AssetResumeOptions) => Promise<void>
```

Resume an audio file

| Param         | Type                                                              |
| ------------- | ----------------------------------------------------------------- |
| **`options`** | <code><a href="#assetresumeoptions">AssetResumeOptions</a></code> |

**Since:** 5.0.0

--------------------


### loop(...)

```typescript
loop(options: Assets) => Promise<void>
```

Stop an audio file

| Param         | Type                                      |
| ------------- | ----------------------------------------- |
| **`options`** | <code><a href="#assets">Assets</a></code> |

**Since:** 5.0.0

--------------------


### stop(...)

```typescript
stop(options: AssetStopOptions) => Promise<void>
```

Stop an audio file

| Param         | Type                                                          |
| ------------- | ------------------------------------------------------------- |
| **`options`** | <code><a href="#assetstopoptions">AssetStopOptions</a></code> |

**Since:** 5.0.0

--------------------


### unload(...)

```typescript
unload(options: Assets) => Promise<void>
```

Unload an audio file

| Param         | Type                                      |
| ------------- | ----------------------------------------- |
| **`options`** | <code><a href="#assets">Assets</a></code> |

**Since:** 5.0.0

--------------------


### setVolume(...)

```typescript
setVolume(options: AssetVolume) => Promise<void>
```

Set the volume of an audio file

| Param         | Type                                                |
| ------------- | --------------------------------------------------- |
| **`options`** | <code><a href="#assetvolume">AssetVolume</a></code> |

**Since:** 5.0.0

--------------------


### setRate(...)

```typescript
setRate(options: AssetRate) => Promise<void>
```

Set the rate of an audio file

| Param         | Type                                            |
| ------------- | ----------------------------------------------- |
| **`options`** | <code><a href="#assetrate">AssetRate</a></code> |

**Since:** 5.0.0

--------------------


### setCurrentTime(...)

```typescript
setCurrentTime(options: AssetSetTime) => Promise<void>
```

Set the current time of an audio file

| Param         | Type                                                  |
| ------------- | ----------------------------------------------------- |
| **`options`** | <code><a href="#assetsettime">AssetSetTime</a></code> |

**Since:** 6.5.0

--------------------


### getCurrentTime(...)

```typescript
getCurrentTime(options: Assets) => Promise<{ currentTime: number; }>
```

Get the current time of an audio file

| Param         | Type                                      |
| ------------- | ----------------------------------------- |
| **`options`** | <code><a href="#assets">Assets</a></code> |

**Returns:** <code>Promise&lt;{ currentTime: number; }&gt;</code>

**Since:** 5.0.0

--------------------


### getDuration(...)

```typescript
getDuration(options: Assets) => Promise<{ duration: number; }>
```

Get the duration of an audio file in seconds

| Param         | Type                                      |
| ------------- | ----------------------------------------- |
| **`options`** | <code><a href="#assets">Assets</a></code> |

**Returns:** <code>Promise&lt;{ duration: number; }&gt;</code>

**Since:** 5.0.0

--------------------


### getPlaybackState(...)

```typescript
getPlaybackState(options?: GetPlaybackStateOptions | undefined) => Promise<PlaybackStateEvent>
```

Snapshot of playback for UI rehydration after navigation or missed events.

| Param         | Type                                                                        |
| ------------- | --------------------------------------------------------------------------- |
| **`options`** | <code><a href="#getplaybackstateoptions">GetPlaybackStateOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#playbackstateevent">PlaybackStateEvent</a>&gt;</code>

**Since:** 8.5.0

--------------------


### getRate(...)

```typescript
getRate(options: Assets) => Promise<{ rate: number; }>
```

Current global playback rate for the asset (same value set with `setRate`).

| Param         | Type                                      |
| ------------- | ----------------------------------------- |
| **`options`** | <code><a href="#assets">Assets</a></code> |

**Returns:** <code>Promise&lt;{ rate: number; }&gt;</code>

**Since:** 8.5.0

--------------------


### setQueue(...)

```typescript
setQueue(options: SetQueueOptions) => Promise<QueueState>
```

Prepare an ordered queue for podcasts, playlists, or guided sessions.
Existing `preload` assets are reused when ids match.

| Param         | Type                                                        |
| ------------- | ----------------------------------------------------------- |
| **`options`** | <code><a href="#setqueueoptions">SetQueueOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#queuestate">QueueState</a>&gt;</code>

**Since:** 8.5.0

--------------------


### clearQueue()

```typescript
clearQueue() => Promise<void>
```

**Since:** 8.5.0

--------------------


### getQueueState()

```typescript
getQueueState() => Promise<QueueState>
```

**Returns:** <code>Promise&lt;<a href="#queuestate">QueueState</a>&gt;</code>

**Since:** 8.5.0

--------------------


### queueNext()

```typescript
queueNext() => Promise<QueueState>
```

**Returns:** <code>Promise&lt;<a href="#queuestate">QueueState</a>&gt;</code>

**Since:** 8.5.0

--------------------


### queuePrevious()

```typescript
queuePrevious() => Promise<QueueState>
```

**Returns:** <code>Promise&lt;<a href="#queuestate">QueueState</a>&gt;</code>

**Since:** 8.5.0

--------------------


### queueSelect(...)

```typescript
queueSelect(options: Assets) => Promise<QueueState>
```

| Param         | Type                                      |
| ------------- | ----------------------------------------- |
| **`options`** | <code><a href="#assets">Assets</a></code> |

**Returns:** <code>Promise&lt;<a href="#queuestate">QueueState</a>&gt;</code>

**Since:** 8.5.0

--------------------


### queueAdd(...)

```typescript
queueAdd(options: QueueAddOptions) => Promise<QueueState>
```

Insert tracks into the current queue without interrupting the item that is already playing.

| Param         | Type                                                        |
| ------------- | ----------------------------------------------------------- |
| **`options`** | <code><a href="#queueaddoptions">QueueAddOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#queuestate">QueueState</a>&gt;</code>

**Since:** 8.6.0

--------------------


### queueRemove(...)

```typescript
queueRemove(options: QueueRemoveOptions) => Promise<QueueState>
```

Remove a track from the current queue.
If the playing track is removed, playback continues with the track that takes its place, or stops when the queue is empty.

| Param         | Type                                                              |
| ------------- | ----------------------------------------------------------------- |
| **`options`** | <code><a href="#queueremoveoptions">QueueRemoveOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#queuestate">QueueState</a>&gt;</code>

**Since:** 8.6.0

--------------------


### setRepeatMode(...)

```typescript
setRepeatMode(options: SetRepeatModeOptions) => Promise<void>
```

Repeat the current item, the whole queue, or neither.
This applies to the current session only.

| Param         | Type                                                                  |
| ------------- | --------------------------------------------------------------------- |
| **`options`** | <code><a href="#setrepeatmodeoptions">SetRepeatModeOptions</a></code> |

**Since:** 8.6.0

--------------------


### setSpeaker()

```typescript
setSpeaker() => Promise<void>
```

Prefer the built-in speaker. No effect while headphones or Bluetooth are connected.

**Since:** 8.5.0

--------------------


### setEarpiece()

```typescript
setEarpiece() => Promise<void>
```

Route call-style audio to the earpiece on phones.

**Since:** 8.5.0

--------------------


### getAudioRoute()

```typescript
getAudioRoute() => Promise<{ route: AudioRouteValue; }>
```

Returns the current audio output route label.
On iOS and Android this reflects the device route (speaker, earpiece, or external).
On Web this returns the last route requested via `setSpeaker()` or `setEarpiece()`
and does not change the real browser output device.

**Returns:** <code>Promise&lt;{ route: <a href="#audioroutevalue">AudioRouteValue</a>; }&gt;</code>

**Since:** 8.5.0

--------------------


### isPlaying(...)

```typescript
isPlaying(options: Assets) => Promise<{ isPlaying: boolean; }>
```

Check if an audio file is playing

| Param         | Type                                      |
| ------------- | ----------------------------------------- |
| **`options`** | <code><a href="#assets">Assets</a></code> |

**Returns:** <code>Promise&lt;{ isPlaying: boolean; }&gt;</code>

**Since:** 5.0.0

--------------------


### addListener('complete', ...)

```typescript
addListener(eventName: 'complete', listenerFunc: CompletedListener) => Promise<PluginListenerHandle>
```

Listen for complete event

| Param              | Type                                                            |
| ------------------ | --------------------------------------------------------------- |
| **`eventName`**    | <code>'complete'</code>                                         |
| **`listenerFunc`** | <code><a href="#completedlistener">CompletedListener</a></code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 5.0.0
return {@link CompletedEvent}

--------------------


### addListener('currentTime', ...)

```typescript
addListener(eventName: 'currentTime', listenerFunc: CurrentTimeListener) => Promise<PluginListenerHandle>
```

Listen for current time updates
Emits every 100ms while audio is playing

| Param              | Type                                                                |
| ------------------ | ------------------------------------------------------------------- |
| **`eventName`**    | <code>'currentTime'</code>                                          |
| **`listenerFunc`** | <code><a href="#currenttimelistener">CurrentTimeListener</a></code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 6.5.0
return {@link CurrentTimeEvent}

--------------------


### addListener('playbackState', ...)

```typescript
addListener(eventName: 'playbackState', listenerFunc: PlaybackStateListener) => Promise<PluginListenerHandle>
```

Listen for playback state changes, including notification and lock-screen transport controls.
Emitted on Android, iOS, and Web when plugin transport methods change playback state.

| Param              | Type                                                                    |
| ------------------ | ----------------------------------------------------------------------- |
| **`eventName`**    | <code>'playbackState'</code>                                            |
| **`listenerFunc`** | <code><a href="#playbackstatelistener">PlaybackStateListener</a></code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 8.3.15
return {@link PlaybackStateEvent}

--------------------


### addListener('progress', ...)

```typescript
addListener(eventName: 'progress', listenerFunc: ProgressListener) => Promise<PluginListenerHandle>
```

Coarse progress for scrubbers and chapter UI. Interval comes from `configure({ progressInterval })`.

| Param              | Type                                                          |
| ------------------ | ------------------------------------------------------------- |
| **`eventName`**    | <code>'progress'</code>                                       |
| **`listenerFunc`** | <code><a href="#progresslistener">ProgressListener</a></code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 8.5.0

--------------------


### addListener('queueChange', ...)

```typescript
addListener(eventName: 'queueChange', listenerFunc: QueueChangeListener) => Promise<PluginListenerHandle>
```

Fires when the active queue item changes.

| Param              | Type                                                                |
| ------------------ | ------------------------------------------------------------------- |
| **`eventName`**    | <code>'queueChange'</code>                                          |
| **`listenerFunc`** | <code><a href="#queuechangelistener">QueueChangeListener</a></code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 8.5.0

--------------------


### addListener('audioRouteChange', ...)

```typescript
addListener(eventName: 'audioRouteChange', listenerFunc: AudioRouteChangeListener) => Promise<PluginListenerHandle>
```

Fires when the plugin changes routing via `setSpeaker()` or `setEarpiece()`.
Does not fire for system route changes such as plugging in headphones or Bluetooth.

| Param              | Type                                                                          |
| ------------------ | ----------------------------------------------------------------------------- |
| **`eventName`**    | <code>'audioRouteChange'</code>                                               |
| **`listenerFunc`** | <code><a href="#audioroutechangelistener">AudioRouteChangeListener</a></code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 8.5.0

--------------------


### clearCache()

```typescript
clearCache() => Promise<void>
```

Clear the audio cache for remote audio files

**Since:** 6.5.0

--------------------


### setDebugMode(...)

```typescript
setDebugMode(options: { enabled: boolean; }) => Promise<void>
```

Set debug mode logging

| Param         | Type                               | Description                               |
| ------------- | ---------------------------------- | ----------------------------------------- |
| **`options`** | <code>{ enabled: boolean; }</code> | - Options to enable or disable debug mode |

**Since:** 6.5.0

--------------------


### getPluginVersion()

```typescript
getPluginVersion() => Promise<{ version: string; }>
```

Get the native Capacitor plugin version

**Returns:** <code>Promise&lt;{ version: string; }&gt;</code>

--------------------


### deinitPlugin()

```typescript
deinitPlugin() => Promise<void>
```

Deinitialize the plugin and restore original audio session settings
This method stops all playing audio and reverts any audio session changes made by the plugin
Use this when you need to ensure compatibility with other audio plugins

**Since:** 7.7.0

--------------------


### Interfaces


#### ConfigureOptions

| Prop                      | Type                 | Description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              | Default            | Since |
| ------------------------- | -------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------ | ----- |
| **`focus`**               | <code>boolean</code> | focus the audio with Audio Focus                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |                    |       |
| **`background`**          | <code>boolean</code> | Play the audio in the background                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |                    |       |
| **`ignoreSilent`**        | <code>boolean</code> | Ignore silent mode, works only on iOS setting this will nuke other audio apps                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |                    |       |
| **`showNotification`**    | <code>boolean</code> | Show audio playback in the notification center (iOS and Android) When enabled, displays audio metadata (title, artist, album, artwork) in the system notification and Control Center (iOS) or lock screen. **Important iOS Behavior:** Enabling this option changes the audio session category to `.playback` with `.default` mode, which means your app's audio will **interrupt** other apps' audio (like background music from Spotify, Apple Music, etc.) instead of mixing with it. This is required for the Now Playing info to appear in Control Center and on the lock screen. **Trade-offs:** - `showNotification: true` → Shows Now Playing controls, but interrupts other audio - `showNotification: false` → Audio mixes with other apps, but no Now Playing controls Use this when your app is the primary audio source (music players, podcast apps, etc.). Disable this for secondary audio like sound effects or notification sounds where mixing with background music is preferred.                                                                                                                                                                                                                                                                                                                    |                    |       |
| **`progressInterval`**    | <code>number</code>  | Seconds between `progress` events while audio is playing. The `currentTime` event still fires about every 100ms.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         | <code>0.5</code>   | 8.5.0 |
| **`seekBackwardSeconds`** | <code>number</code>  | Seconds to skip backward from the notification, lock screen, Control Center, and headset. Values of `0` or less use the default.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         | <code>15</code>    | 8.6.0 |
| **`seekForwardSeconds`**  | <code>number</code>  | Seconds to skip forward from the notification, lock screen, Control Center, and headset. Values of `0` or less use the default.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          | <code>15</code>    | 8.6.0 |
| **`backgroundPlayback`**  | <code>boolean</code> | Enable background audio playback (Android only) When enabled, audio will continue playing when the app is backgrounded or the screen is locked. The plugin skips the automatic pause/resume logic that normally runs when the app enters the background or returns to the foreground. With `showNotification: true`, the plugin also starts `AudioPlaybackService` and posts the media notification as a foreground service notification. That keeps the process eligible to continue playback. The service is registered by the plugin. The app still has to declare the permissions below. If those permissions are missing, playback starts, but Android may stop it in the background. **Android manifest** ```xml &lt;uses-permission android:name="android.permission.FOREGROUND_SERVICE" /&gt; &lt;uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" /&gt; &lt;uses-permission android:name="android.permission.WAKE_LOCK" /&gt; ``` `WAKE_LOCK` lets the service keep the CPU awake while audio is playing. **Usage** ```typescript await NativeAudio.configure({ backgroundPlayback: true, showNotification: true, seekBackwardSeconds: 15, seekForwardSeconds: 30 }); ``` On iOS, background playback uses the Audio background mode. `backgroundPlayback` is ignored there. | <code>false</code> | 8.2.0 |


#### PreloadOptions

| Prop                       | Type                                                                  | Description                                                                                                                                                                                                                                                                                     | Since  |
| -------------------------- | --------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------ |
| **`assetPath`**            | <code>string</code>                                                   | Path to the audio file, relative path of the file, absolute url (file://) or remote url (https://) Supported formats: - MP3, WAV (all platforms) - M3U8/HLS streams (iOS and Android) Required unless `blob` is set.                                                                            |        |
| **`blob`**                 | <code>Blob</code>                                                     | Audio bytes to play. Web only. When set, this is used instead of `assetPath`.                                                                                                                                                                                                                   | 8.6.0  |
| **`assetId`**              | <code>string</code>                                                   | Asset Id, unique identifier of the file                                                                                                                                                                                                                                                         |        |
| **`volume`**               | <code>number</code>                                                   | Volume of the audio, between 0.1 and 1.0                                                                                                                                                                                                                                                        |        |
| **`audioChannelNum`**      | <code>number</code>                                                   | Audio channel number, default is 1                                                                                                                                                                                                                                                              |        |
| **`isUrl`**                | <code>boolean</code>                                                  | Is the audio file a URL, pass true if assetPath is a `file://` url or a streaming URL (m3u8)                                                                                                                                                                                                    |        |
| **`notificationMetadata`** | <code><a href="#notificationmetadata">NotificationMetadata</a></code> | Metadata to display in the notification center when audio is playing. Only used when `showNotification: true` is set in `configure()`. See {@link <a href="#configureoptions">ConfigureOptions.showNotification</a>} for important details about how this affects audio mixing behavior on iOS. |        |
| **`headers`**              | <code><a href="#record">Record</a>&lt;string, string&gt;</code>       | Custom HTTP headers to include when fetching remote audio files. Only used when isUrl is true and assetPath is a remote URL (http/https). Example: { 'x-api-key': 'abc123', 'Authorization': 'Bearer token' }                                                                                   | 7.10.0 |


#### NotificationMetadata

Metadata to display in the notification center, Control Center (iOS), and lock screen
when `showNotification` is enabled in `configure()`.

Note: This metadata will only be displayed if `showNotification: true` is set in the
`configure()` method. See {@link <a href="#configureoptions">ConfigureOptions.showNotification</a>} for important
behavior details about audio mixing on iOS.

| Prop             | Type                | Description                                           |
| ---------------- | ------------------- | ----------------------------------------------------- |
| **`title`**      | <code>string</code> | The title to display in the notification center       |
| **`artist`**     | <code>string</code> | The artist name to display in the notification center |
| **`album`**      | <code>string</code> | The album name to display in the notification center  |
| **`artworkUrl`** | <code>string</code> | URL or local path to the artwork/album art image      |


#### PlayOnceResult

| Prop          | Type                | Description                                                                                                               |
| ------------- | ------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| **`assetId`** | <code>string</code> | The internally generated asset ID for this playback Can be used to control playback (pause, stop, etc.) before completion |


#### PlayOnceOptions

| Prop                       | Type                                                                  | Description                                                                                                                                                                                                                                                                                     | Default            | Since  |
| -------------------------- | --------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------ | ------ |
| **`assetPath`**            | <code>string</code>                                                   | Path to the audio file, relative path of the file, absolute url (file://) or remote url (https://) Supported formats: - MP3, WAV (all platforms) - M3U8/HLS streams (iOS and Android) Required unless `blob` is set.                                                                            |                    |        |
| **`blob`**                 | <code>Blob</code>                                                     | Audio bytes to play. Web only. When set, this is used instead of `assetPath`.                                                                                                                                                                                                                   |                    | 8.6.0  |
| **`volume`**               | <code>number</code>                                                   | Volume of the audio, between 0.1 and 1.0                                                                                                                                                                                                                                                        | <code>1.0</code>   |        |
| **`isUrl`**                | <code>boolean</code>                                                  | Is the audio file a URL, pass true if assetPath is a `file://` url or a streaming URL (m3u8)                                                                                                                                                                                                    | <code>false</code> |        |
| **`autoPlay`**             | <code>boolean</code>                                                  | Automatically start playback after loading                                                                                                                                                                                                                                                      | <code>true</code>  |        |
| **`deleteAfterPlay`**      | <code>boolean</code>                                                  | Delete the audio file from disk after playback completes Only works for local files (file:// URLs), ignored for remote URLs                                                                                                                                                                     | <code>false</code> | 7.11.0 |
| **`notificationMetadata`** | <code><a href="#notificationmetadata">NotificationMetadata</a></code> | Metadata to display in the notification center when audio is playing. Only used when `showNotification: true` is set in `configure()`. See {@link <a href="#configureoptions">ConfigureOptions.showNotification</a>} for important details about how this affects audio mixing behavior on iOS. |                    | 7.10.0 |
| **`headers`**              | <code><a href="#record">Record</a>&lt;string, string&gt;</code>       | Custom HTTP headers to include when fetching remote audio files. Only used when isUrl is true and assetPath is a remote URL (http/https). Example: { 'x-api-key': 'abc123', 'Authorization': 'Bearer token' }                                                                                   |                    | 7.10.0 |


#### AssetPlayOptions

| Prop                   | Type                 | Description                                                                                                                                    |
| ---------------------- | -------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| **`assetId`**          | <code>string</code>  | Asset Id, unique identifier of the file                                                                                                        |
| **`time`**             | <code>number</code>  | Time to start playing the audio, in seconds                                                                                                    |
| **`delay`**            | <code>number</code>  | Delay to start playing the audio, in seconds                                                                                                   |
| **`volume`**           | <code>number</code>  | Volume of the audio, between 0.1 and 1.0                                                                                                       |
| **`fadeIn`**           | <code>boolean</code> | Whether to fade in the audio                                                                                                                   |
| **`fadeOut`**          | <code>boolean</code> | Whether to fade out the audio                                                                                                                  |
| **`fadeInDuration`**   | <code>number</code>  | Fade in duration in seconds. Only used if fadeIn is true. Default is 1s.                                                                       |
| **`fadeOutDuration`**  | <code>number</code>  | Fade out duration in seconds. Only used if fadeOut is true. Default is 1s.                                                                     |
| **`fadeOutStartTime`** | <code>number</code>  | Time in seconds from the start of the audio to start fading out. Only used if fadeOut is true. Default is fadeOutDuration before end of audio. |


#### AssetPauseOptions

| Prop                  | Type                 | Description                                  |
| --------------------- | -------------------- | -------------------------------------------- |
| **`assetId`**         | <code>string</code>  | Asset Id, unique identifier of the file      |
| **`fadeOut`**         | <code>boolean</code> | Whether to fade out the audio before pausing |
| **`fadeOutDuration`** | <code>number</code>  | Fade out duration in seconds. Default is 1s. |


#### AssetResumeOptions

| Prop                 | Type                 | Description                                 |
| -------------------- | -------------------- | ------------------------------------------- |
| **`assetId`**        | <code>string</code>  | Asset Id, unique identifier of the file     |
| **`fadeIn`**         | <code>boolean</code> | Whether to fade in the audio during resume  |
| **`fadeInDuration`** | <code>number</code>  | Fade in duration in seconds. Default is 1s. |


#### Assets

| Prop          | Type                | Description                             |
| ------------- | ------------------- | --------------------------------------- |
| **`assetId`** | <code>string</code> | Asset Id, unique identifier of the file |


#### AssetStopOptions

| Prop                         | Type                 | Description                                                                                                                                   | Default           | Since |
| ---------------------------- | -------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- | ----------------- | ----- |
| **`assetId`**                | <code>string</code>  | Asset Id, unique identifier of the file                                                                                                       |                   |       |
| **`fadeOut`**                | <code>boolean</code> | Whether to fade out the audio before stopping                                                                                                 |                   |       |
| **`fadeOutDuration`**        | <code>number</code>  | Fade out duration in seconds. Default is 1s.                                                                                                  |                   |       |
| **`deactivateAudioSession`** | <code>boolean</code> | Deactivate the iOS audio session after this stop. Set this to `false` when another `play()` follows immediately, so the session stays active. | <code>true</code> | 8.6.0 |


#### AssetVolume

| Prop           | Type                | Description                                                                          |
| -------------- | ------------------- | ------------------------------------------------------------------------------------ |
| **`assetId`**  | <code>string</code> | Asset Id, unique identifier of the file                                              |
| **`volume`**   | <code>number</code> | Volume of the audio, between 0.1 and 1.0                                             |
| **`duration`** | <code>number</code> | Time over which to fade to the target volume, in seconds. Default is 0s (immediate). |


#### AssetRate

| Prop          | Type                | Description                                                                                                                                | Default          |
| ------------- | ------------------- | ------------------------------------------------------------------------------------------------------------------------------------------ | ---------------- |
| **`assetId`** | <code>string</code> | Asset Id, unique identifier of the file                                                                                                    |                  |
| **`rate`**    | <code>number</code> | Playback rate multiplier. Native engines clamp between 0.25 and 4.0. Pitch is preserved on iOS and Android where the platform supports it. | <code>1.0</code> |


#### AssetSetTime

| Prop          | Type                | Description                             |
| ------------- | ------------------- | --------------------------------------- |
| **`assetId`** | <code>string</code> | Asset Id, unique identifier of the file |
| **`time`**    | <code>number</code> | Time to set the audio, in seconds       |


#### PlaybackStateEvent

| Prop              | Type                                                              | Description                                                                            |
| ----------------- | ----------------------------------------------------------------- | -------------------------------------------------------------------------------------- |
| **`assetId`**     | <code>string</code>                                               | Asset Id of the audio                                                                  |
| **`state`**       | <code><a href="#playbackstatevalue">PlaybackStateValue</a></code> | Resolved playback state after a local or remote transport action.                      |
| **`reason`**      | <code>string</code>                                               | Reason for the state change, for example `play`, `pause`, `remotePlay`, or `complete`. |
| **`isPlaying`**   | <code>boolean</code>                                              | Whether the asset is currently playing.                                                |
| **`currentTime`** | <code>number</code>                                               | Current playback position in seconds when available.                                   |
| **`duration`**    | <code>number</code>                                               | Total playback duration in seconds when available.                                     |


#### GetPlaybackStateOptions

| Prop          | Type                | Description                                                                                               |
| ------------- | ------------------- | --------------------------------------------------------------------------------------------------------- |
| **`assetId`** | <code>string</code> | Asset to inspect. When omitted, uses the active queue item or the last playing asset on native platforms. |


#### QueueState

| Prop           | Type                  | Description                                                                        |
| -------------- | --------------------- | ---------------------------------------------------------------------------------- |
| **`assetId`**  | <code>string</code>   | Asset Id of the currently selected queue item, or empty when the queue is cleared. |
| **`index`**    | <code>number</code>   | Zero-based index in the queue, or -1 when empty.                                   |
| **`count`**    | <code>number</code>   | Number of items in the queue.                                                      |
| **`assetIds`** | <code>string[]</code> | Ordered asset ids in the queue.                                                    |


#### SetQueueOptions

| Prop             | Type                     | Description                                   | Default            |
| ---------------- | ------------------------ | --------------------------------------------- | ------------------ |
| **`items`**      | <code>QueueItem[]</code> | Ordered list of tracks to play.               |                    |
| **`startIndex`** | <code>number</code>      | Index of the item to prepare first.           | <code>0</code>     |
| **`autoPlay`**   | <code>boolean</code>     | Start playback after the first item is ready. | <code>false</code> |


#### QueueAddOptions

| Prop        | Type                     | Description                                    |
| ----------- | ------------------------ | ---------------------------------------------- |
| **`items`** | <code>QueueItem[]</code> | Tracks to insert into the current queue.       |
| **`index`** | <code>number</code>      | Zero-based index to insert at. Omit to append. |


#### QueueRemoveOptions

| Prop          | Type                | Description                                       |
| ------------- | ------------------- | ------------------------------------------------- |
| **`index`**   | <code>number</code> | Zero-based index to remove.                       |
| **`assetId`** | <code>string</code> | Asset id to remove. Used when `index` is omitted. |


#### SetRepeatModeOptions

| Prop       | Type                                              | Description                                                                                                                                                  | Default             | Since |
| ---------- | ------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------- | ----- |
| **`mode`** | <code><a href="#repeatmode">RepeatMode</a></code> | `none` stops at the ends of the queue. `one` replays the current item when it finishes. `all` plays the next item, wrapping from the last item to the first. | <code>'none'</code> | 8.6.0 |


#### PluginListenerHandle

| Prop         | Type                                      |
| ------------ | ----------------------------------------- |
| **`remove`** | <code>() =&gt; Promise&lt;void&gt;</code> |


#### CompletedEvent

| Prop          | Type                | Description                | Since |
| ------------- | ------------------- | -------------------------- | ----- |
| **`assetId`** | <code>string</code> | Emit when a play completes | 5.0.0 |


#### CurrentTimeEvent

| Prop              | Type                | Description                          | Since |
| ----------------- | ------------------- | ------------------------------------ | ----- |
| **`currentTime`** | <code>number</code> | Current time of the audio in seconds | 6.5.0 |
| **`assetId`**     | <code>string</code> | Asset Id of the audio                | 6.5.0 |


#### ProgressEvent

| Prop           | Type                | Description                                  |
| -------------- | ------------------- | -------------------------------------------- |
| **`assetId`**  | <code>string</code> | Asset Id of the playing item.                |
| **`position`** | <code>number</code> | Current position in seconds.                 |
| **`duration`** | <code>number</code> | Duration in seconds when known, otherwise 0. |


#### QueueChangeEvent

| Prop          | Type                | Description                                                                                             |
| ------------- | ------------------- | ------------------------------------------------------------------------------------------------------- |
| **`assetId`** | <code>string</code> |                                                                                                         |
| **`index`**   | <code>number</code> |                                                                                                         |
| **`reason`**  | <code>string</code> | Why the queue selection changed, for example `setQueue`, `next`, `previous`, `select`, or `remoteNext`. |


#### AudioRouteChangeEvent

| Prop        | Type                                                        | Description                           |
| ----------- | ----------------------------------------------------------- | ------------------------------------- |
| **`route`** | <code><a href="#audioroutevalue">AudioRouteValue</a></code> | Active output route after the change. |


### Type Aliases


#### Record

Construct a type with a set of properties K of type T

<code>{ [P in K]: T; }</code>


#### PlaybackStateValue

<code>'playing' | 'paused' | 'stopped'</code>


#### QueueItem

One entry in a playback queue. Uses the same fields as {@link <a href="#preloadoptions">PreloadOptions</a>}.

<code><a href="#pick">Pick</a>&lt; <a href="#preloadoptions">PreloadOptions</a>, 'assetId' | 'assetPath' | 'isUrl' | 'volume' | 'audioChannelNum' | 'notificationMetadata' | 'headers' &gt;</code>


#### Pick

From T, pick a set of properties whose keys are in the union K

<code>{ [P in K]: T[P]; }</code>


#### RepeatMode

<code>'none' | 'one' | 'all'</code>


#### AudioRouteValue

<code>'speaker' | 'earpiece' | 'external'</code>


#### CompletedListener

<code>(state: <a href="#completedevent">CompletedEvent</a>): void</code>


#### CurrentTimeListener

<code>(state: <a href="#currenttimeevent">CurrentTimeEvent</a>): void</code>


#### PlaybackStateListener

<code>(state: <a href="#playbackstateevent">PlaybackStateEvent</a>): void</code>


#### ProgressListener

<code>(event: <a href="#progressevent">ProgressEvent</a>): void</code>


#### QueueChangeListener

<code>(event: <a href="#queuechangeevent">QueueChangeEvent</a>): void</code>


#### AudioRouteChangeListener

<code>(event: <a href="#audioroutechangeevent">AudioRouteChangeEvent</a>): void</code>

</docgen-api>

## Development and Testing

### Building

```bash
bun run build
```

### Testing

This plugin includes native unit coverage plus Maestro smoke tests for the example app on iOS and Android:

1. Run plugin verification with `bun run verify`
2. Build and sync the example app from `example-app/`
3. With a booted device and the shell app installed, run the Android smoke flow with `bun run test:e2e:android`
4. With a booted simulator and the shell app installed, run the iOS smoke flow with `bun run test:e2e:ios`
5. For native unit tests in Xcode, open the example app iOS project with `cd example-app && bunx cap open ios` and run Product > Test (⌘+U)

The tests cover core functionality including audio asset initialization, playback, volume control, fade effects, and smoke-tested example app playback flows. See the [test documentation](ios/Tests/README.md) for more details.
