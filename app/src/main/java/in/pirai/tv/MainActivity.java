package in.pirai.tv;

import static in.pirai.tv.Ui.*;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

/** One stack of TV scenes. Only the foreground scene owns a view hierarchy. */
public final class MainActivity extends Activity {
  final Handler main = new Handler(Looper.getMainLooper());
  final ThreadPoolExecutor network = (ThreadPoolExecutor) Executors.newFixedThreadPool(4);
  private final Deque<Scene> scenes = new ArrayDeque<>();
  Catalog catalog;
  Profiles profiles;
  Profiles.Person user;
  Shelf shelf;
  Art art;
  Ui u;
  Board board;
  private Keypad keypad;
  boolean returning;
  private int session;

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    fullscreen(this);
    // The TV keyboard is part of this window. A system IME must not intercept its arrows.
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
    u = new Ui(this);
    art = new Art(this);
    profiles = new Profiles(this);
    catalog = new Catalog(BuildConfig.TMDB_TOKEN);
    if (Build.VERSION.SDK_INT >= 33) {
      getOnBackInvokedDispatcher()
          .registerOnBackInvokedCallback(
              android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
    }
    splash();
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    returning = false;
    splash();
  }

  void splash() {
    int guard = ++session;
    scenes.clear();
    user = null;
    board = null;
    keypad = null;
    FrameLayout f = u.box();
    u.sky(f);
    FrameLayout brand = u.put(f, u.box(), 344, 212, 300, 92);
    Ui.Glyph moon = u.put(brand, new Ui.Glyph(this, -1), 0, 8, 76, 76);
    TextView title = u.label(brand, "PIRAI", 92, 0, 208, 92, 49, PAPER, HEAVY);
    title.setLetterSpacing(.14f);
    moon.setAlpha(0);
    moon.setScaleX(.45f);
    moon.setScaleY(.45f);
    moon.setRotation(-55);
    moon.setTranslationX(u.px(98));
    moon.animate()
        .alpha(1)
        .rotation(0)
        .scaleX(1)
        .scaleY(1)
        .translationX(0)
        .setDuration(680)
        .start();
    title.setTranslationY(u.px(14));
    title.setAlpha(0);
    title.animate().alpha(1).translationY(0).setStartDelay(390).setDuration(460).start();
    setContentView(f);
    main.postDelayed(
        () -> {
          if (session == guard && !isFinishing()) choose();
        },
        1500);
  }

  void choose() {
    ++session;
    scenes.clear();
    user = null;
    shelf = null;
    push(new Picker(this));
  }

  void enter(Profiles.Person person) {
    user = person;
    shelf = profiles.read(person.id());
    home();
  }

  void home() {
    scenes.clear();
    push(new Browse(this));
  }

  void switchTab(Scene next) {
    hideKeyboard();
    if (scenes.peek() instanceof Browse) {
      push(next);
    } else {
      // A sequence of tab changes should always lead back to Home with a single Back.
      scenes.pop();
      scenes.push(next);
      show();
    }
  }

  void push(Scene next) {
    hideKeyboard();
    if (!scenes.isEmpty()) scenes.peek().remember();
    scenes.push(next);
    show();
  }

  void show() {
    network.getQueue().clear();
    Scene scene = scenes.peek();
    board = new Board(u);
    scene.b = board;
    scene.draw();
  }

  void back() {
    if (keypad != null) {
      closeKeypad();
      return;
    }
    hideKeyboard();
    if (scenes.isEmpty()) {
      finish();
      return;
    }
    if (scenes.peek().handleBack()) return;
    scenes.pop();
    if (!scenes.isEmpty()) show();
    else if (user != null) choose();
    else finish();
  }

  @SuppressWarnings("deprecation")
  @Override
  public void onBackPressed() {
    back();
  }

  @Override
  public boolean dispatchKeyEvent(KeyEvent e) {
    if (keypad != null) {
      if (keypad.handle(e)) return true;
      return super.dispatchKeyEvent(e);
    }
    if (board != null && e.getAction() == KeyEvent.ACTION_DOWN && board.move(e.getKeyCode()))
      return true;
    return super.dispatchKeyEvent(e);
  }

  void play(Selection s) {
    returning = true;
    startActivity(
        new Intent(this, PlayerActivity.class)
            .putExtra("profile", user.id())
            .putExtra("item", s.encode()));
  }

  @Override
  protected void onResume() {
    super.onResume();
    fullscreen(this);
    if (returning && user != null && !scenes.isEmpty()) {
      returning = false;
      scenes.peek().remember();
      shelf = profiles.read(user.id());
      show();
    }
  }

  @Override
  protected void onDestroy() {
    ++session;
    network.shutdownNow();
    main.removeCallbacksAndMessages(null);
    art.close();
    super.onDestroy();
  }

  private void showKeypad(EditText target, int limit, int action) {
    if (keypad != null) return;
    keypad = new Keypad(this, target, limit, action);
    // Retain the underlying search results and cursor while the user composes the query.
    board.page.setVisibility(View.INVISIBLE);
    board.addView(
        keypad.board,
        new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    keypad.board.select("grid0", 0);
  }

  void closeKeypad() {
    Keypad closing = keypad;
    if (closing == null) return;
    keypad = null;
    board.removeView(closing.board);
    board.page.setVisibility(View.VISIBLE);
    closing.target.requestFocus();
  }

  void hideKeyboard() {
    View focus = getCurrentFocus();
    if (focus != null)
      getSystemService(InputMethodManager.class).hideSoftInputFromWindow(focus.getWindowToken(), 0);
  }

  EditText entry(
      FrameLayout f, String hint, int x, int y, int w, String value, int limit, int action) {
    EditText field = u.put(f, new EditText(this), x, y, w, 46);
    field.setSingleLine(true);
    field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    field.setHint(hint);
    field.setHintTextColor(SOFT);
    field.setTextColor(PAPER);
    field.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, u.px(17));
    field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(limit)});
    field.setText(value);
    field.setSelection(value.length());
    field.setBackground(u.shape(SURFACE, 11, BORDER, 1));
    field.setPadding(u.px(18), 0, u.px(18), 0);
    field.setImeOptions(action | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    field.setShowSoftInputOnFocus(false);
    field.setOnClickListener(v -> showKeypad(field, limit, action));
    field.setOnKeyListener(
        (v, k, e) -> {
          if (k != KeyEvent.KEYCODE_DPAD_CENTER && k != KeyEvent.KEYCODE_ENTER) return false;
          if (e.getAction() == KeyEvent.ACTION_UP) showKeypad(field, limit, action);
          return true;
        });
    return field;
  }
}

final class Picker extends Scene {
  boolean managing;

  Picker(MainActivity a) {
    super(a);
  }

  @Override
  void draw() {
    FrameLayout f = b.page;
    sky(f);
    brand(f, 419, 81, 32);
    center(f, managing ? "Edit a profile" : "Who’s watching?", 0, 138, 960, 65, 43, PAPER, SERIF);
    center(
        f,
        managing
            ? "Choose a profile to rename it, change its landscape or remove it."
            : "Your list and watch progress stay on this TV.",
        0,
        207,
        960,
        24,
        15,
        SOFT,
        Typeface.DEFAULT);
    List<Profiles.Person> all = a.profiles.all();
    FrameLayout track = put(f, box(), 0, 265, 960, 156);
    Board.Line profiles = b.line("profiles", 0, track);
    int x = Math.max(44, (960 - (all.size() + 1) * 141 + 15) / 2);
    for (Profiles.Person person : all) {
      FrameLayout tile = put(track, box(), x, 0, 126, 146);
      tile.setBackground(round(0x53182832, 11));
      put(tile, new Ui.Glyph(host, person.icon()), 17, 9, 92, 92);
      center(tile, person.name(), 6, 104, 114, 31, 16, PAPER, BOLD);
      tile.setContentDescription(person.name());
      profiles.add(
          tile,
          () -> {
            if (managing) a.push(new CreateProfile(a, person));
            else a.enter(person);
          });
      x += 141;
    }
    FrameLayout add = put(track, box(), x, 0, 126, 146);
    add.setBackground(shape(0x771a2933, 11, BORDER, 1));
    center(add, "+", 24, 16, 78, 78, 40, LIME, Typeface.DEFAULT)
        .setBackground(round(0x1fd5fa92, 45));
    center(add, "Add profile", 2, 104, 122, 31, 15, PAPER, BOLD);
    add.setContentDescription("Add profile");
    profiles.add(add, () -> a.push(new CreateProfile(a, null)));
    Board.Line options = b.line("about", 0);
    if (!all.isEmpty())
      options.add(
          button(f, managing ? "Done" : "Manage profiles", 327, 462, 164, 37),
          () -> {
            managing = !managing;
            cursor = null;
            a.show();
          });
    options.add(
        button(f, "About Pirai", all.isEmpty() ? 420 : 506, 462, 125, 37),
        () -> a.push(new About(a)));
    present("profiles");
  }
}

final class CreateProfile extends Scene {
  final Profiles.Person previous;

  CreateProfile(MainActivity a, Profiles.Person previous) {
    super(a);
    this.previous = previous;
    icon = previous == null ? 0 : previous.icon();
  }

  int icon;

  @Override
  void draw() {
    FrameLayout f = b.page;
    sky(f);
    center(
        f,
        previous == null ? "Create a profile" : "Edit profile",
        0,
        58,
        960,
        64,
        39,
        PAPER,
        SERIF);
    EditText name =
        a.entry(
            f,
            "Profile name",
            275,
            149,
            410,
            previous == null ? "" : previous.name(),
            16,
            EditorInfo.IME_ACTION_DONE);
    b.line("name", 0).add(name, null);
    center(f, "Choose a landscape", 0, 214, 960, 28, 15, SOFT, BOLD);
    Board.Line icons = b.line("icons", 0);
    icons.at = icon;
    FrameLayout[] choices = new FrameLayout[6];
    String[] names = {"Sunset", "Lagoon", "Pines", "Mountains", "Sailing", "Forest"};
    for (int i = 0; i < 6; i++) {
      int k = i;
      FrameLayout tile = choices[i] = put(f, box(), 197 + i * 96, 255, 86, 86);
      put(tile, new Ui.Glyph(host, k), 5, 5, 76, 76);
      tile.setContentDescription(names[k]);
      if (i == icon) tile.setBackground(round(0x48d5fa92, 11));
      icons.add(
          tile,
          () -> b.select("create", 0),
          false,
          () -> {
            choices[icon].setBackground(null);
            icon = k;
            tile.setBackground(round(0x48d5fa92, 11));
          });
    }
    TextView error = center(f, "", 0, 352, 960, 24, 14, HONEY, BOLD);
    Board.Line actions = b.line("create", 0);
    actions.add(
        button(
            f,
            previous == null ? "Create profile" : "Save changes",
            previous == null ? 386 : 289,
            397,
            188,
            43),
        () -> {
          a.hideKeyboard();
          if (!a.profiles.store(previous, name.getText().toString(), icon)) {
            error.setText(R.string.profile_error);
            name.requestFocus();
            return;
          }
          int index = a.profiles.all().size() - 1;
          if (previous != null)
            for (int j = 0; j < a.profiles.all().size(); j++)
              if (a.profiles.all().get(j).id().equals(previous.id())) index = j;
          a.choose();
          a.board.select("profiles", index);
        });
    if (previous != null)
      actions.add(
          button(f, "Remove profile", 493, 397, 178, 43),
          () -> {
            new android.app.AlertDialog.Builder(host, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Remove " + previous.name() + "?")
                .setMessage(
                    "This will permanently remove the profile, its list and its viewing progress"
                        + " from this TV.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                    "Remove",
                    (dialog, which) -> {
                      a.profiles.remove(previous);
                      a.choose();
                    })
                .show();
          });
    name.setOnEditorActionListener(
        (v, act, e) -> {
          a.hideKeyboard();
          icons.go(icon);
          return true;
        });
    present("name");
  }
}

final class About extends Scene {
  About(MainActivity a) {
    super(a);
  }

  @Override
  void draw() {
    FrameLayout f = b.page;
    sky(f);
    brand(f, 70, 62, 44);
    overline(f, "ABOUT   /   1.0", 72, 130, 460);
    label(
        f,
        a.catalog.demo() ? "Illustrated collection" : "Live catalogue",
        70,
        161,
        750,
        54,
        35,
        PAPER,
        SERIF);
    paragraph(
        f,
        (a.catalog.demo()
                ? "These eight stories and their cast are fictional."
                : "Movie and series information comes from The Movie Database.")
            + " All playback uses the same 30-second Samplelib test video. No full films or"
            + " episodes are streamed.",
        72,
        231,
        575,
        67,
        15,
        3);
    ImageView logo = put(f, new ImageView(host), 72, 316, 106, 16);
    logo.setImageResource(R.drawable.tmdb);
    paragraph(
        f,
        "This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise"
            + " approved by TMDB.",
        72,
        347,
        590,
        52,
        14,
        3);
    Board.Line actions = b.line("actions", 0);
    actions.add(button(f, "Back", 72, 439, 94, 40), a::back);
    if (!BuildConfig.TMDB_TOKEN.isEmpty()) {
      actions.add(
          button(
              f,
              a.catalog.demo() ? "Use live catalogue" : "Explore illustrated demo",
              178,
              439,
              221,
              40),
          () -> {
            a.catalog = new Catalog(a.catalog.demo() ? BuildConfig.TMDB_TOKEN : "");
            if (a.user == null) a.choose();
            else a.home();
          });
    }
    put(f, new Ui.Glyph(host, 1), 700, 155, 188, 188);
    present("actions");
  }
}
