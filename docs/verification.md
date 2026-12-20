# Testing Pirai TV

The application target is `in.pirai.tv`. The checks below use the included Gradle wrapper, JDK 17 and an Android TV API 28 x86 virtual device with a 1280 × 720 display. This device used software emulation and had audio output disabled.

## Build checks

| Build | Tasks and result |
| --- | --- |
| Developer build with TMDB | Debug APK assembled. Eleven tests passed with `PIRAI_LIVE_TEST=1`, including the live API contract |
| Public source archive | Fetched without GitHub credentials. All 47 files in the initial application commit matched the local project byte for byte. The debug APK assembled and ten tests passed. The optional network test was skipped |
| Android lint | Zero errors. Five warnings cover two landscape activities, one density-specific TV launcher banner and two custom views instantiated directly in Java |

## Profile and navigation checks

The profile test used the D-pad to enter **Anu** and select a landscape, then keyboard input to create **Nila**. After switching to the illustrated collection from About Pirai, Anu’s list contained *Salt Moon* and *The Last Signal*. Selecting the second episode in Season 2 updated the episode panel to *Outside the relay*. Nila’s list stayed empty.

| Anu with two saved titles | Nila with none |
| --- | --- |
| ![Anu’s list](screenshots/first-profile.jpg) | ![Nila’s list](screenshots/second-profile.jpg) |

Searching for “Moon” found *Salt Moon*. Selecting **TV Shows** yielded no results because it is a movie. **Reset** cleared the query and filters and restored all eight demo titles.

## Inspect the player

Connect a TV with debugging enabled or start a TV virtual device. In a terminal, run the following while launching a sample from the app.

```sh
adb logcat -s PiraiPlayer:I
```

The following lines are from the emulator session. Times are the device log times. The initial and post-seek ready events both followed a rendered frame.

```text
12-19 20:48:37.356  4013  4013 I PiraiPlayer: Rendered first video frame
12-19 20:48:39.137  4013  4013 I PiraiPlayer: Ready at 0 ms of 30465 ms
12-19 20:49:08.034  4013  4013 I PiraiPlayer: Seek to 5696 ms
12-19 20:53:56.876  4013  4013 I PiraiPlayer: Rendered first video frame
12-19 20:53:56.932  4013  4013 I PiraiPlayer: Ready at 5696 ms of 30465 ms
```

The selected item was the movie preview for *Avengers: Doomsday*. The on-screen image is the park in the reference video. Pressing OK paused the player. Right moved from 696 to 5,696 ms, and the saved point persisted through an application update and profile rename. The emulator running without hardware acceleration took almost five minutes to render after this seek. This observation does not establish real-time performance on a TV.

A second run tested error recovery. A missing trust certificate on the disposable emulator prevented the initial HTTPS request. The player showed Retry. Restoring the test environment’s certificate and pressing OK fetched the same Samplelib URL, rendered a frame and reached the ready state. The app uses standard Android certificate validation.

### Resume from Continue Watching

The final APK saved 812 ms for Nila’s *Salt Moon* preview. After leaving the player and choosing the card under **Continue Watching**, Media3 rendered a frame and reported the same position. The timer displays whole seconds, so this fraction of a second reads 0:00. The second startup took about 72 seconds on the software emulator.

```text
12-20 05:47:59.015  3147  3147 I PiraiPlayer: Rendered first video frame
12-20 05:48:19.372  3147  3147 I PiraiPlayer: Ready at 0 ms of 30465 ms
12-20 05:48:51.503  3147  3147 I PiraiPlayer: Ready at 812 ms of 30465 ms
12-20 05:49:04.333  1721  2462 I ActivityManager: START u0 {cmp=in.pirai.tv/.PlayerActivity (has extras)} from uid 10052
12-20 05:50:16.127  3147  3147 I PiraiPlayer: Rendered first video frame
12-20 05:50:16.161  3147  3147 I PiraiPlayer: Ready at 812 ms of 30465 ms
```

A separate full-file FFmpeg check decoded 911 video frames and the audio stream without a decoder error. The input was the same MP4 downloaded from Samplelib. This checks file integrity independently of the Android player.

| Property | Observed |
| --- | --- |
| Video | H.264, 1920 × 1080 |
| Audio | One English-labelled AAC stereo track |
| Duration shown in Media3 | 30,465 ms |
| Device checks still needed | Sustained playback, speaker output, seek latency and remote compatibility on a physical TV |

## Repeatable remote checks

1. Start the app from the TV launcher. After the crescent animation, choose **Add profile**, create two viewers with different landscapes and open the first one.
2. Save a movie. Start its sample, pause a few seconds in and use Right to seek. Open the audio menu with Down and OK. Select a track and press Back to leave playback.
3. Check **My List** and **Continue Watching**. Open the second profile and verify that both are empty. Switch back and resume the first preview. Finishing the clip should remove its progress mark.
4. Enter Search and try a title with no matches. Reset the filters. Choose **TV Shows**, open a series and select a season. Move between episodes and verify that the information panel updates.
5. Disable network access on a test TV and cold-start a configured build. Check the retry and illustrated-demo options. Restore the network before attempting playback.

The checklist describes expected behavior. Some steps require additional device testing. If an update returns `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, use the previous signing key or a clean test device. Removing an existing installation erases its local profiles and history.
