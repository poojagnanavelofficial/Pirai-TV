package in.pirai.tv;

import android.graphics.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;
import java.util.List;

final class Browse extends Scene {
  private final Map<Integer, List<Title>> rails = new HashMap<>();
  private int featured;

  Browse(MainActivity a) {
    super(a);
  }

  @Override
  boolean handleBack() {
    if (b.current > 1) {
      b.select("hero", 0);
      return true;
    }
    return false;
  }

  @Override
  void draw() {
    FrameLayout f = b.page;
    Catalog catalog = a.catalog;
    if (!rails.containsKey(0)) {
      sky(f);
      nav("Home");
      center(f, "Finding tonight’s feature…", 0, 206, 960, 48, 28, PAPER, SERIF);
      put(f, new ProgressBar(host), 460, 279, 40, 40);
      present("nav");
      fetch(
          () -> catalog.rail(0),
          list -> {
            if (list.isEmpty()) {
              unavailable("There are no featured titles today.");
              return;
            }
            rails.put(0, list);
            a.show();
          },
          this::unavailable);
      return;
    }
    List<Title> trending = rails.get(0);
    int count = Math.min(5, trending.size());
    Title head = trending.get(featured);
    backdrop(head, 369);
    nav("Home");
    overline(
        f,
        (catalog.demo() ? "ILLUSTRATED COLLECTION" : "IN THE SPOTLIGHT")
            + "    /    0"
            + (featured + 1),
        45,
        88,
        445);
    heading(f, head.name(), 42, 112, 440, 69, 52);
    meta(head, 45, 189, "");
    paragraph(
        f,
        head.overview().isEmpty() ? "Open details for more information." : head.overview(),
        45,
        224,
        402,
        45,
        15,
        2);
    Board.Line actions = b.line("hero", 0);
    playButton(actions, new Selection(head), 44, 278);
    actions.add(button(f, "Details", 205, 278, 102, 40), () -> details(head));
    saveButton(actions, head, 319, 278);
    if (count > 1) {
      for (int i = 0; i < count; i++) {
        fill(f, i == featured ? LIME : 0x5cffffff, 708 + i * 17, 300, 13, 3);
      }
      actions.add(button(f, "‹", 825, 280, 40, 40), () -> turn(-1, count));
      actions.add(button(f, "›", 876, 280, 40, 40), () -> turn(1, count));
    }
    int y = progress(338);
    for (int i = 0; i < Catalog.RAILS.length; i++) {
      if (i == 2) {
        y = genreLine(y);
        RailView saved = railView("saved", "My List", y);
        saved.titles(a.shelf.list(), "Choose + My List on any title to save it here.");
        y += a.shelf.list().isEmpty() ? 107 : 174;
      }
      RailView r = railView("rail" + i, Catalog.RAILS[i].name(), y);
      int key = i;
      // Build the visible rail and one neighbour. A launch shouldn't construct hundreds of cards.
      r.line.pending =
          () -> {
            if (rails.containsKey(key)) r.titles(rails.get(key), "No titles in this category.");
            else download(r, key, catalog);
          };
      if (i == 0) r.line.prepare();
      y += 174;
    }
    Title seed = !a.shelf.list().isEmpty() ? a.shelf.list().get(0) : head;
    if ((seed.id() < 0) != catalog.demo()) seed = head;
    Title base = seed;
    RailView rec = railView("related", "Recommendations  ·  " + base.name(), y);
    rec.line.pending = () -> loadRelated(rec, base, catalog);
    y += 176;
    b.line("footer", y - 392)
        .add(button(f, "About Pirai", 44, y, 147, 40), () -> a.push(new About(a)));
    b.extend(y + 92);
    if (cursor != null) {
      for (int i = 0; i < b.rows.size(); i++)
        if (b.rows.get(i).name.equals(cursor.row())) {
          for (int n = Math.max(0, i - 1); n <= Math.min(i + 1, b.rows.size() - 1); n++)
            b.rows.get(n).prepare();
          break;
        }
    }
    present("hero");
  }

  private void turn(int d, int n) {
    featured = (featured + n + d) % n;
    redraw();
  }

  private RailView railView(String key, String title, int y) {
    return new RailView(key, title, y, y < 370 ? 0 : y - 160);
  }

  private int genreLine(int y) {
    label(b.page, "Genres", 44, y, 430, 27, 19, PAPER, BOLD);
    Board.Line genres = b.line("genres", y - 184, put(b.page, box(), 0, y + 39, 960, 48));
    for (int i = 1; i < Catalog.GENRES.length; i++) {
      int k = i;
      TextView v = button(genres.layer, Catalog.GENRES[i].name(), 44 + (i - 1) * 144, 0, 134, 41);
      v.setTextColor(TINTS[i % 6]);
      genres.add(v, () -> a.push(new Search(a, 0, k)), false, this::warmNeighbors);
    }
    return y + 108;
  }

  private void download(RailView r, int key, Catalog catalog) {
    r.loading("Loading titles…");
    fetch(
        () -> catalog.rail(key),
        list -> {
          rails.put(key, list);
          r.titles(list, "Nothing to show today.");
        },
        msg -> r.error(msg, () -> download(r, key, catalog)));
  }

  private void loadRelated(RailView r, Title base, Catalog catalog) {
    r.loading("Finding similar titles…");
    fetch(
        () -> catalog.recommendations(base),
        list -> r.titles(list, "No related titles at the moment."),
        msg -> r.error(msg, () -> loadRelated(r, base, catalog)));
  }

  private void unavailable(String error) {
    b = a.board = new Board(this);
    sky(b.page);
    nav("Home");
    center(b.page, "Catalogue unavailable", 0, 180, 960, 50, 35, PAPER, SERIF);
    center(b.page, error, 0, 245, 960, 24, 15, SOFT, BOLD);
    Board.Line options = b.line("retry", 0);
    options.add(button(b.page, "Try again", 252, 305, 120, 42), a::show);
    options.add(button(b.page, "My List", 384, 305, 100, 42), () -> a.push(new Library(a)));
    options.add(
        button(b.page, "Illustrated demo", 496, 305, 189, 42),
        () -> {
          a.catalog = new Catalog("");
          a.home();
        });
    present("retry");
  }
}

final class Library extends Scene {
  Library(MainActivity a) {
    super(a);
  }

  @Override
  void draw() {
    nav("My List");
    overline(b.page, "SAVED ON THIS TV", 44, 95, 460);
    heading(b.page, a.user.name() + "’s library", 42, 122, 812, 57, 41);
    int y = progress(202);
    RailView list = new RailView("saved", "My List", y, y - 230);
    list.titles(a.shelf.list(), "Choose + My List on a movie or series to save it here.");
    b.extend(y + 204);
    present(!a.shelf.marks().isEmpty() ? "resume" : !a.shelf.list().isEmpty() ? "saved" : "nav");
  }
}

final class Search extends Scene {
  private int type, genre, rating;
  private String term = "";
  private List<Title> results;
  private boolean fetching;

  Search(MainActivity a, int type, int genre) {
    super(a);
    this.type = type;
    this.genre = genre;
  }

  private String section() {
    return type == 1 ? "Movies" : type == 2 ? "TV Shows" : "Search";
  }

  @Override
  void draw() {
    FrameLayout f = b.page;
    nav(section());
    label(f, "Discover", 44, 83, 340, 51, 34, PAPER, SERIF);
    EditText input =
        a.entry(f, "Movie or TV title", 44, 148, 706, term, 85, EditorInfo.IME_ACTION_SEARCH);
    Board.Line edit = b.line("input", 0);
    edit.add(input, null);
    Runnable submit =
        () -> {
          term = input.getText().toString().trim();
          a.hideKeyboard();
          refresh("input", 1);
        };
    edit.add(button(f, "Search", 765, 150, 151, 42), submit);
    input.setOnEditorActionListener(
        (v, k, e) -> {
          submit.run();
          return true;
        });
    Board.Line filters = b.line("filters", 0);
    filters.at = type;
    String[] types = {"All", "Movies", "TV Shows"};
    for (int i = 0; i < 3; i++) {
      int k = i;
      filters.add(
          button(f, types[i], 44 + i * 108, 213, 99, 35),
          () -> {
            type = k;
            term = input.getText().toString().trim();
            refresh("filters", k);
          },
          i == type,
          null);
    }
    filters.add(
        button(f, Catalog.GENRES[genre].name() + "   ›", 380, 213, 174, 35),
        () -> {
          term = input.getText().toString().trim();
          genre = (genre + 1) % Catalog.GENRES.length;
          refresh("filters", 3);
        },
        genre != 0,
        null);
    filters.add(
        button(f, rating == 0 ? "Any rating   ›" : "★  " + rating + "+   ›", 566, 213, 140, 35),
        () -> {
          term = input.getText().toString().trim();
          rating = rating == 0 ? 6 : rating == 8 ? 0 : rating + 1;
          refresh("filters", 4);
        },
        rating != 0,
        null);
    filters.add(
        button(f, "Reset", 812, 213, 104, 35),
        () -> {
          genre = rating = type = 0;
          term = "";
          refresh("input", 0);
        });
    if (results != null) grid(results);
    else {
      TextView msg = label(f, "Looking for titles…", 44, 283, 845, 40, 16, SOFT, BOLD);
      Catalog catalog = a.catalog;
      Catalog.Query query = new Catalog.Query(term, type, genre, rating);
      fetching = true;
      fetch(
          () -> catalog.search(query),
          list -> {
            fetching = false;
            results = list;
            f.removeView(msg);
            grid(list);
          },
          err -> {
            fetching = false;
            msg.setText(err);
            b.line("retry", 0).add(button(f, "Retry", 44, 340, 98, 38), a::show);
          });
    }
    present(type == 0 && genre == 0 ? "input" : "filters");
  }

  private void refresh(String name, int index) {
    results = null;
    cursor = new Board.Cursor(name, index);
    a.show();
  }

  private void grid(List<Title> list) {
    if (list.isEmpty()) {
      label(
          b.page,
          "No matches. Try a shorter title or reset the filters.",
          44,
          280,
          850,
          36,
          17,
          SOFT,
          BOLD);
      return;
    }
    label(b.page, term.isEmpty() ? "Explore" : "Search results", 44, 269, 530, 32, 19, PAPER, BOLD);
    label(
        b.page,
        list.size() + (list.size() == 1 ? " title" : " titles"),
        833,
        269,
        90,
        32,
        13,
        SOFT,
        BOLD);
    int cols = 6;
    for (int i = 0; i < list.size(); i += cols) {
      int row = i / cols, y = 309 + row * 216;
      Board.Line r =
          b.line("grid" + row, row == 0 ? 0 : y - 155, put(b.page, box(), 0, y, 960, 200));
      for (int j = 0; j < cols && i + j < list.size(); j++) {
        Title t = list.get(i + j);
        cover(r, titleTile(t), 44 + j * 148, 0, 133, 198, t.id() > 0, null);
        if (row == 0) ((Runnable) r.items.get(j).getTag()).run();
      }
    }
    b.extend(309 + ((list.size() + cols - 1) / cols) * 216 + 12);
  }

  @Override
  boolean handleBack() {
    if (!fetching && b.cursor() != null && b.cursor().row().startsWith("grid")) {
      b.select("input", 0);
      return true;
    }
    return false;
  }
}
