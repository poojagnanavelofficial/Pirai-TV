package in.pirai.tv;

import static android.graphics.drawable.GradientDrawable.Orientation.*;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.*;

abstract class Scene extends Ui {
  final MainActivity a;
  Board b;
  Board.Cursor cursor;

  Scene(MainActivity a) {
    super(a);
    this.a = a;
  }

  abstract void draw();

  void remember() {
    cursor = b.cursor();
    b = null;
  }

  boolean handleBack() {
    return false;
  }

  void present(String initial) {
    a.setContentView(b);
    b.restore(cursor, initial);
  }

  void redraw() {
    if (b != null) cursor = b.cursor();
    a.show();
  }

  <T> void fetch(Callable<T> job, Consumer<T> ok, Consumer<String> error) {
    Board owner = b;
    a.network.execute(
        () -> {
          try {
            T value = job.call();
            a.main.post(
                () -> {
                  if (!a.isDestroyed() && owner == a.board && owner == b) ok.accept(value);
                });
          } catch (Exception ex) {
            String msg =
                ex instanceof Catalog.Failure
                    ? ex.getMessage()
                    : "Couldn’t reach TMDB. Check your connection.";
            a.main.post(
                () -> {
                  if (!a.isDestroyed() && owner == a.board && owner == b) error.accept(msg);
                });
          }
        });
  }

  void backdrop(Title t, int h) {
    FrameLayout f = b.page;
    ImageView im = photo(f, 186, 0, 774, h, 0);
    a.art.load(im, t.art(), t.backdrop().isEmpty() ? "w500" : "w1280");
    fade(
        f,
        0,
        0,
        960,
        h,
        LEFT_RIGHT,
        INK,
        INK,
        0xf9080c13,
        0xc8080c13,
        0x52080c13,
        0x08080c13,
        0x00080c13,
        0x06080c13);
    fade(f, 0, 0, 960, 116, TOP_BOTTOM, 0xce080c13, 0x00080c13);
    fade(f, 0, h - 160, 960, 162, TOP_BOTTOM, 0x00080c13, 0x45080c13, 0xe8080c13, INK);
  }

  void nav(String active) {
    FrameLayout f = b.page;
    brand(f, 43, 21, 30);
    Board.Line nav = b.line("nav", 0);
    String[] tabs = {"Home", "Search", "Movies", "TV Shows", "My List"};
    int[] widths = {76, 80, 80, 97, 82};
    int x = 217;
    for (int i = 0; i < tabs.length; i++) {
      int k = i;
      TextView t = button(f, tabs[i], x, 19, widths[i], 34);
      if (!tabs[i].equals(active)) t.setBackground(null);
      nav.add(
          t,
          () -> {
            if (active.equals(tabs[k])) {
              b.move(KeyEvent.KEYCODE_DPAD_DOWN);
              return;
            }
            if (k == 0) {
              a.home();
              return;
            }
            Scene next = k == 4 ? new Library(a) : new Search(a, k - 1, 0);
            if (a.user != null) a.switchTab(next);
          },
          tabs[i].equals(active),
          null);
      if (active.equals(tabs[i])) nav.at = i;
      x += widths[i] + 6;
    }
    if (a.catalog.demo()) overline(f, "DEMO", 701, 26, 62);
    FrameLayout who = put(f, box(), 775, 16, 142, 40);
    put(who, new Ui.Glyph(host, a.user.icon()), 5, 4, 32, 32);
    label(who, a.user.name(), 43, 0, 94, 40, 14, PAPER, BOLD);
    who.setContentDescription("Switch profile, " + a.user.name());
    nav.add(who, a::choose);
  }

  void saveButton(Board.Line actions, Title t, int x, int y) {
    TextView save =
        button(b.page, a.shelf.contains(t) ? "✓  In My List" : "+  My List", x, y, 123, 40);
    actions.add(
        save,
        () -> {
          a.shelf.toggle(t);
          a.profiles.save(a.user.id(), a.shelf);
          save.setText(a.shelf.contains(t) ? "✓  In My List" : "+  My List");
          if (this instanceof Browse) redraw();
        });
  }

  void playButton(Board.Line line, Selection item, int x, int y) {
    long pos = a.shelf.position(item);
    line.add(
        button(
            b.page,
            pos > 0 ? "▶   Resume " + PlayerActivity.time(pos) : "▶   Play sample",
            x,
            y,
            149,
            40),
        () -> a.play(item));
  }

  static String join(String... bits) {
    StringJoiner s = new StringJoiner("   ·   ");
    for (String bit : bits) if (!bit.isEmpty()) s.add(bit);
    return s.toString();
  }

  void meta(Title t, int x, int y, String extra) {
    TextView score = center(b.page, "★ " + t.score(), x, y, 54, 23, 13, HONEY, BOLD);
    score.setBackground(round(0x28ffce7b, 6));
    String first = t.genres().split("  •  ")[0];
    label(b.page, join(t.year(), t.kind(), extra, first), x + 66, y, 405, 23, 14, PAPER, BOLD);
  }

  void details(Title t) {
    a.push(new DetailsScreen(a, t));
  }

  void message(String title, String message, Runnable retry) {
    FrameLayout f = b.page;
    center(f, title, 0, 173, 960, 60, 34, PAPER, SERIF);
    center(f, message, 0, 245, 960, 36, 16, SOFT, BOLD);
    Board.Line line = b.line("retry", 0);
    line.add(button(f, "Try again", 352, 307, 125, 40), retry);
    line.add(button(f, "Back", 490, 307, 117, 40), a::back);
  }

  record Tile(Selection item, String title, String description, String image, Runnable open) {}

  Tile titleTile(Title t) {
    return new Tile(
        new Selection(t), t.name(), join(t.year(), t.kind()), t.art(), () -> details(t));
  }

  Tile continueTile(Shelf.Mark mark) {
    Selection sel = mark.item();
    return new Tile(
        sel,
        sel.title().name(),
        join(sel.number(), PlayerActivity.time(mark.duration() - mark.position()) + " left"),
        sel.title().art(),
        () -> a.play(sel));
  }

  void cover(
      Board.Line line,
      Tile info,
      int x,
      int y,
      int width,
      int height,
      boolean poster,
      Runnable enter) {
    FrameLayout card = put(line.layer, box(), x, y, width, height);
    card.setClipToOutline(true);
    card.setBackground(round(SURFACE, 10));
    Title t = info.item.title();
    String path = poster && !t.poster().isEmpty() ? t.poster() : info.image;
    String size = poster ? "w342" : "w300";
    ImageView bg = photo(card, 0, 0, width, height, 10);
    if (path.isEmpty())
      put(card, new Ui.Glyph(host, Math.abs(t.id() % 6)), (width - 55) / 2, 8, 55, 55);
    fade(card, 0, height - 74, width, 74, TOP_BOTTOM, 0x00070b10, 0x93070b10, 0xf5070b10);
    label(card, info.title, 11, height - 42, width - 20, 21, 14, PAPER, BOLD);
    label(card, info.description, 11, height - 22, width - 20, 16, 11.5f, SOFT, Typeface.DEFAULT);
    if (t.rating() > 0 && info.item.episode() == 0) {
      center(card, "★ " + t.score(), width - 56, 8, 47, 19, 11, 0xffffe5a2, BOLD)
          .setBackground(round(0xc0070b10, 5));
    }
    Shelf.Mark mark = a.shelf.mark(info.item);
    if (mark != null) {
      fill(card, 0x66ffffff, 0, height - 3, width, 3);
      fill(card, LIME, 0, height - 3, Math.max(4, width * mark.fraction()), 3);
    }
    card.setContentDescription(info.title + ", " + info.description);
    Runnable reveal =
        () -> {
          if (bg.getTag() == null) a.art.load(bg, path, size);
        };
    if (line.layer == b.page
        || (line.items.size() < 5 && (line.scroll < 220 || !path.startsWith("/")))) reveal.run();
    card.setTag(reveal);
    line.add(
        card,
        info.open,
        false,
        () -> {
          if (line.layer != b.page)
            for (int i = Math.max(0, line.at - 5);
                i < Math.min(line.items.size(), line.at + 6);
                i++) {
              if (line.items.get(i).getTag() instanceof Runnable r) r.run();
            }
          if (enter != null) enter.run();
          warmNeighbors();
        });
  }

  void warmNeighbors() {
    if (b == null) return;
    for (int i = Math.max(0, b.current - 1); i <= Math.min(b.rows.size() - 1, b.current + 1); i++) {
      Board.Line neighbor = b.rows.get(i);
      for (int j = 0; j < Math.min(5, neighbor.items.size()); j++)
        if (neighbor.items.get(j).getTag() instanceof Runnable r) r.run();
    }
  }

  class RailView {
    final int y;
    final Board.Line line;
    final TextView counter;

    RailView(String key, String title, int y, int scroll) {
      this.y = y;
      label(b.page, title, 44, y, 700, 28, 19, PAPER, BOLD);
      counter = label(b.page, "", 741, y, 175, 28, 12, SOFT, BOLD);
      counter.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
      line = b.line(key, scroll, put(b.page, box(), 0, y + 37, 960, 113));
    }

    void note(String s) {
      line.clear();
      counter.setText("");
      label(line.layer, s, 44, 8, 854, 36, 15, SOFT, Typeface.DEFAULT);
    }

    void loading(String s) {
      boolean focus = line.items.contains(b.findFocus());
      line.clear();
      TextView message = label(line.layer, s, 44, 8, 390, 36, 15, SOFT, Typeface.DEFAULT);
      message.setPadding(px(14), 0, 0, 0);
      line.add(message, null);
      if (focus) line.go(0);
    }

    void error(String s, Runnable retry) {
      boolean focus = line.items.contains(b.findFocus());
      note(s);
      line.add(button(line.layer, "Retry", 44, 53, 102, 36), retry);
      if (focus) line.go(0);
    }

    void titles(List<Title> titles, String empty) {
      ArrayList<Tile> tiles = new ArrayList<>();
      for (Title t : titles) tiles.add(titleTile(t));
      tiles(tiles, empty);
    }

    void append(List<Tile> tiles, int end) {
      while (line.items.size() < Math.min(end, tiles.size())) {
        int i = line.items.size();
        cover(
            line,
            tiles.get(i),
            44 + i * 210,
            0,
            197,
            112,
            false,
            () -> {
              counter.setText(host.getString(R.string.rail_position, i + 1, tiles.size()));
              append(tiles, i + 6);
            });
      }
    }

    void tiles(List<Tile> tiles, String empty) {
      boolean focused = line.items.contains(b.findFocus());
      int at = line.at;
      line.clear();
      if (tiles.isEmpty()) {
        note(empty);
        if (focused) b.move(KeyEvent.KEYCODE_DPAD_UP);
        return;
      }
      int target = cursor != null && cursor.row().equals(line.name) ? cursor.index() : at;
      append(tiles, target + 5);
      counter.setText(host.getString(R.string.rail_position, 1, tiles.size()));
      if (focused) line.go(target);
      if (Math.abs(b.current - b.rows.indexOf(line)) <= 1) warmNeighbors();
    }
  }

  int progress(int y) {
    List<Tile> tiles = new ArrayList<>();
    for (Shelf.Mark m : a.shelf.marks()) tiles.add(continueTile(m));
    if (!tiles.isEmpty()) {
      RailView r = new RailView("resume", "Continue Watching", y, Math.max(0, y - 330));
      r.tiles(tiles, "");
      return y + 174;
    }
    return y;
  }
}
