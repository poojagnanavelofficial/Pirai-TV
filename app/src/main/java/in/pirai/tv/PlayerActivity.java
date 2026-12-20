package in.pirai.tv;

import static android.view.KeyEvent.*;
import static in.pirai.tv.Ui.*;

import android.app.*;
import android.graphics.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import java.util.*;

/** The catalogue supplies metadata only. All previews deliberately use the assessment MP4. */
public final class PlayerActivity extends Activity implements Player.Listener {
  static final String MEDIA = "https://samplelib.com/mp4/sample-30s.mp4";
  private final Handler main = new Handler(Looper.getMainLooper());
  private Ui u;
  private ExoPlayer player;
  private SurfaceView surface;
  private FrameLayout controls;
  private TextView action, audio, timer, status;
  private View fill;
  private Selection item;
  private Profiles profiles;
  private Shelf shelf;
  private String profile;
  private boolean ready, ended, error, wantsPlay = true;
  private long lastWritten = -1;
  private final Runnable hide =
      () -> {
        if (player != null && player.isPlaying() && !audio.hasFocus())
          controls.setVisibility(View.INVISIBLE);
      };
  private final Runnable tick =
      new Runnable() {
        @Override
        public void run() {
          if (player == null) return;
          update();
          if (player.isPlaying() && Math.abs(player.getCurrentPosition() - lastWritten) >= 2000)
            persist();
          main.postDelayed(this, 350);
        }
      };

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    fullscreen(this);
    profiles = new Profiles(this);
    profile = getIntent().getStringExtra("profile");
    try {
      item = Selection.decode(getIntent().getStringExtra("item"));
    } catch (Exception ex) {
      finish();
      return;
    }
    if (profile == null) {
      finish();
      return;
    }
    shelf = profiles.read(profile);
    u = new Ui(this);
    FrameLayout root = u.box();
    root.setBackgroundColor(Color.BLACK);
    surface = u.put(root, new SurfaceView(this), 0, 0, 960, 540);
    controls = u.put(root, u.box(), 0, 0, 960, 540);
    u.fade(
        controls,
        0,
        0,
        960,
        135,
        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
        0xe0080c13,
        0x00080c13);
    u.fade(
        controls,
        0,
        238,
        960,
        302,
        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
        0x00080c13,
        0xb8080c13,
        0xff080c13);
    u.brand(controls, 45, 28, 30);
    u.overline(controls, "SAMPLELIB   /   TEST VIDEO", 639, 34, 288)
        .setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
    u.label(controls, item.title().name(), 44, 326, 831, 52, 33, PAPER, SERIF);
    u.label(
        controls,
        item.episode() > 0 ? item.label() : "Playback sample  ·  MP4",
        45,
        379,
        690,
        25,
        15,
        PAPER,
        BOLD);
    timer = u.label(controls, "", 740, 377, 174, 28, 15, PAPER, BOLD);
    timer.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
    u.fill(controls, 0x70ffffff, 45, 417, 870, 4);
    fill = u.fill(controls, LIME, 45, 417, 1, 4);
    action = u.button(controls, "Pause", 45, 448, 145, 42);
    audio = u.button(controls, "Audio", 203, 448, 178, 42);
    u.label(
            controls,
            "←   5s   →         ↓   Audio         Back   Exit",
            521,
            449,
            395,
            40,
            14,
            SOFT,
            BOLD)
        .setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
    for (TextView btn : new TextView[] {action, audio}) {
      btn.setFocusable(true);
      btn.setFocusableInTouchMode(true);
      btn.setDefaultFocusHighlightEnabled(false);
      btn.setOnFocusChangeListener((v, on) -> u.focused(v, on, false));
    }
    action.setOnClickListener(v -> toggle());
    audio.setOnClickListener(v -> selectAudio());
    status = u.center(root, getString(R.string.video_opening), 162, 231, 636, 62, 17, PAPER, BOLD);
    status.setBackground(u.round(0xe3101923, 15));
    status.setMaxLines(2);
    setContentView(root);
    action.requestFocus();
  }

  @Override
  protected void onStart() {
    super.onStart();
    if (!isFinishing()) open();
  }

  private void open() {
    ready = ended = error = false;
    status.setText(getString(R.string.video_opening));
    status.setVisibility(View.VISIBLE);
    if (player != null) {
      player.removeListener(this);
      player.release();
    }
    main.removeCallbacksAndMessages(null);
    player = new ExoPlayer.Builder(this).build();
    player.setAudioAttributes(
        new AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build(),
        true);
    player.setHandleAudioBecomingNoisy(true);
    player.addListener(this);
    player.setVideoSurfaceView(surface);
    player.setMediaItem(MediaItem.fromUri(MEDIA), shelf.position(item));
    player.setPlayWhenReady(wantsPlay);
    player.prepare();
    show();
    main.post(tick);
  }

  @Override
  public void onPlaybackStateChanged(int state) {
    if (state == Player.STATE_READY) {
      ready = true;
      ended = false;
      error = false;
      status.setVisibility(View.GONE);
      Log.i(
          "PiraiPlayer",
          "Ready at " + player.getCurrentPosition() + " ms of " + player.getDuration() + " ms");
      show();
    } else if (state == Player.STATE_BUFFERING) {
      status.setText(R.string.video_buffering);
      status.setVisibility(View.VISIBLE);
    } else if (state == Player.STATE_ENDED) {
      ended = true;
      status.setVisibility(View.GONE);
      persist();
      show();
      Log.i("PiraiPlayer", "Completed sample");
    }
    update();
  }

  @Override
  public void onRenderedFirstFrame() {
    Log.i("PiraiPlayer", "Rendered first video frame");
  }

  @Override
  public void onIsPlayingChanged(boolean playing) {
    if (playing) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    if (player != null && !playing) persist();
    show();
    update();
  }

  @Override
  public void onPlayerError(PlaybackException cause) {
    error = true;
    persist();
    Log.w("PiraiPlayer", cause.getErrorCodeName());
    status.setText(R.string.video_retry);
    status.setVisibility(View.VISIBLE);
    show();
    action.requestFocus();
    update();
  }

  private void show() {
    controls.setVisibility(View.VISIBLE);
    if (!audio.hasFocus()) action.requestFocus();
    main.removeCallbacks(hide);
    main.postDelayed(hide, 3600);
  }

  private void update() {
    if (player == null) return;
    long d = player.getDuration(), pos = player.getCurrentPosition();
    action.setText(
        error
            ? "Retry"
            : ended ? "↻  Replay" : player.getPlayWhenReady() ? "Ⅱ   Pause" : "▶   Play");
    timer.setText(getString(R.string.video_time, time(pos), d > 0 ? time(d) : "--:--"));
    int size = d <= 0 ? 0 : u.px(870f * Math.min(1f, (float) pos / d));
    if (fill.getLayoutParams().width != size) {
      fill.getLayoutParams().width = size;
      fill.requestLayout();
    }
  }

  static String time(long ms) {
    long seconds = Math.max(0, ms) / 1000;
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
  }

  private void persist() {
    if (player == null || !ready || player.getDuration() <= 0) return;
    long pos = ended ? 0 : player.getCurrentPosition();
    if (pos == lastWritten) return;
    lastWritten = pos;
    shelf.update(item, pos, player.getDuration());
    profiles.save(profile, shelf);
  }

  private void toggle() {
    if (error) {
      wantsPlay = true;
      open();
      return;
    }
    if (ended) {
      ended = false;
      player.seekTo(0);
      player.play();
    } else if (player.getPlayWhenReady()) player.pause();
    else player.play();
    show();
    update();
  }

  private void seek(int amount) {
    if (!ready || error) return;
    long to = Math.max(0, Math.min(player.getDuration() - 1, player.getCurrentPosition() + amount));
    ended = false;
    player.seekTo(to);
    persist();
    show();
    update();
    Log.i("PiraiPlayer", "Seek to " + to + " ms");
  }

  @Override
  public boolean dispatchKeyEvent(KeyEvent e) {
    if (player == null) return super.dispatchKeyEvent(e);
    int key = e.getKeyCode();
    if (e.getAction() != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(e);
    boolean hidden = controls.getVisibility() != View.VISIBLE;
    switch (key) {
      case KEYCODE_DPAD_LEFT, KEYCODE_MEDIA_REWIND -> {
        if (!hidden && audio.hasFocus()) {
          action.requestFocus();
          show();
        } else seek(-5000);
      }
      case KEYCODE_DPAD_RIGHT, KEYCODE_MEDIA_FAST_FORWARD -> seek(5000);
      case KEYCODE_DPAD_DOWN -> {
        show();
        audio.requestFocus();
      }
      case KEYCODE_DPAD_UP -> {
        show();
        action.requestFocus();
      }
      case KEYCODE_DPAD_CENTER, KEYCODE_ENTER -> {
        if (e.getRepeatCount() == 0) {
          if (!hidden && audio.hasFocus()) selectAudio();
          else toggle();
        }
      }
      case KEYCODE_MEDIA_PLAY_PAUSE, KEYCODE_SPACE -> {
        if (e.getRepeatCount() == 0) toggle();
      }
      case KEYCODE_MEDIA_PLAY -> {
        if (!player.getPlayWhenReady() || ended || error) toggle();
      }
      case KEYCODE_MEDIA_PAUSE -> {
        player.pause();
        show();
      }
      case KEYCODE_MEDIA_STOP -> finish();
      default -> {
        return super.dispatchKeyEvent(e);
      }
    }
    return true;
  }

  private record AudioTrack(Tracks.Group group, int index, String name) {}

  private final List<AudioTrack> sound = new ArrayList<>();

  @Override
  public void onTracksChanged(Tracks tracks) {
    sound.clear();
    for (Tracks.Group group : tracks.getGroups()) {
      if (group.getType() != C.TRACK_TYPE_AUDIO) continue;
      for (int i = 0; i < group.length; i++) {
        if (!group.isTrackSupported(i)) continue;
        Format format = group.getTrackFormat(i);
        String name =
            format.label != null
                ? format.label
                : format.language == null || format.language.equals("und")
                    ? "Original"
                    : Locale.forLanguageTag(format.language).getDisplayLanguage();
        if (format.channelCount == 2) name += "  ·  Stereo";
        sound.add(new AudioTrack(group, i, name));
      }
    }
    audio.setText(
        sound.size() == 1 ? "Audio  ·  Original" : "Audio  ·  " + sound.size() + " tracks");
  }

  private void selectAudio() {
    show();
    if (sound.isEmpty()) {
      Toast.makeText(this, "No supported audio tracks.", Toast.LENGTH_SHORT).show();
      return;
    }
    int selected = 0;
    String[] names = new String[sound.size()];
    for (int i = 0; i < sound.size(); i++) {
      AudioTrack track = sound.get(i);
      names[i] = track.name;
      if (track.group.isTrackSelected(track.index)) selected = i;
    }
    List<AudioTrack> choices = new ArrayList<>(sound);
    new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
        .setTitle(sound.size() == 1 ? "Audio  ·  One track available" : "Choose audio")
        .setSingleChoiceItems(
            names,
            selected,
            (dialog, i) -> {
              AudioTrack track = choices.get(i);
              if (player != null)
                player.setTrackSelectionParameters(
                    player
                        .getTrackSelectionParameters()
                        .buildUpon()
                        .setOverrideForType(
                            new TrackSelectionOverride(
                                track.group.getMediaTrackGroup(), track.index))
                        .build());
              dialog.dismiss();
            })
        .setOnDismissListener(
            d -> {
              action.requestFocus();
              show();
              fullscreen(this);
            })
        .show();
  }

  @Override
  protected void onPause() {
    if (player != null) {
      wantsPlay = player.getPlayWhenReady();
      player.pause();
      persist();
    }
    super.onPause();
  }

  @Override
  protected void onResume() {
    super.onResume();
    fullscreen(this);
    if (player != null && wantsPlay && !ended && !error) player.play();
  }

  @Override
  protected void onStop() {
    main.removeCallbacksAndMessages(null);
    if (player != null) {
      persist();
      player.removeListener(this);
      player.release();
      player = null;
    }
    super.onStop();
  }
}
