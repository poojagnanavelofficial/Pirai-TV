package in.pirai.tv;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.List;

final class DetailsScreen extends Scene {
  final Title source;
  private Catalog.Details data;
  private String warning;

  DetailsScreen(MainActivity a, Title t) {
    super(a);
    source = t;
  }

  @Override
  void draw() {
    FrameLayout f = b.page;
    if (data == null && warning == null) {
      backdrop(source, 435);
      brand(f, 44, 31, 34);
      heading(f, source.name(), 44, 145, 560, 90, 44);
      label(f, "Loading details…", 44, 258, 440, 37, 16, SOFT, BOLD);
      b.line("cancel", 0).add(button(f, "Back", 44, 327, 100, 40), a::back);
      Catalog cat = a.catalog;
      fetch(
          () -> cat.details(source),
          res -> {
            data = res;
            a.show();
          },
          err -> {
            warning = err;
            a.show();
          });
      present("cancel");
      return;
    }
    Title t = data == null ? source : data.title();
    backdrop(t, 383);
    Board.Line bar = b.line("top", 0);
    bar.add(button(f, "‹   Back", 44, 24, 98, 36), a::back);
    overline(
        f,
        join(t.id() < 0 ? "ILLUSTRATED DEMO" : "TMDB", t.date()).toUpperCase(Locale.ROOT),
        161,
        32,
        403);
    if (!t.poster().isEmpty() && t.id() > 0) {
      ImageView poster = photo(f, 44, 97, 132, 198, 9);
      a.art.load(poster, t.poster(), "w342");
    }
    int x = t.id() < 0 || t.poster().isEmpty() ? 44 : 198;
    heading(f, t.name(), x, 82, 481, 71, 42);
    meta(t, x, 157, data == null ? "" : data.runtime());
    label(f, t.genres(), x, 189, 480, 22, 13, LIME, BOLD);
    String summary =
        t.overview().isEmpty() ? "A synopsis hasn’t been published yet." : t.overview();
    paragraph(f, summary, x, 219, 460, 65, 14, 3);
    Board.Line actions = b.line("actions", 0);
    playButton(actions, new Selection(t), x, 300);
    saveButton(actions, t, x + 159, 300);
    if (summary.length() > 153)
      actions.add(button(f, "Synopsis", x + 292, 300, 103, 40), () -> a.push(new Synopsis(a, t)));
    int y = 374;
    if (warning != null) {
      label(f, warning, 44, y, 704, 36, 15, HONEY, BOLD);
      b.line("retry", 0)
          .add(
              button(f, "Retry", 780, y, 127, 38),
              () -> {
                warning = null;
                cursor = null;
                a.show();
              });
      present("actions");
      return;
    }
    if (t.tv()) {
      label(f, "Seasons", 44, y, 345, 26, 19, PAPER, BOLD);
      Board.Line seasons = b.line("seasons", 0, put(f, box(), 0, y + 38, 960, 73));
      int j = 0;
      for (Catalog.Season s : data.seasons()) {
        FrameLayout card = put(seasons.layer, box(), 44 + 182 * j++, 0, 170, 62);
        card.setBackground(shape(SURFACE, 11, BORDER, 1));
        label(card, s.name(), 14, 7, 143, 24, 15, PAPER, BOLD);
        label(
            card,
            s.count() + (s.count() == 1 ? " episode" : " episodes"),
            14,
            32,
            142,
            20,
            12,
            SOFT,
            Typeface.DEFAULT);
        card.setContentDescription(s.name());
        seasons.add(card, () -> a.push(new Episodes(a, t, s)));
      }
      if (data.seasons().isEmpty())
        label(f, "No seasons available.", 44, y + 36, 540, 32, 15, SOFT, BOLD);
      y += 122;
    }
    label(f, "Cast", 44, y, 344, 30, 19, PAPER, BOLD);
    Board.Line cast = b.line("cast", Math.max(0, y - 258), put(f, box(), 0, y + 39, 960, 76));
    int i = 0;
    for (Catalog.Actor actor : data.cast()) {
      FrameLayout card = put(cast.layer, box(), 44 + i * 222, 0, 209, 71);
      card.setBackground(round(0xe317232e, 11));
      if (actor.photo().isEmpty()) put(card, new Ui.Glyph(host, i % 6), 9, 12, 47, 47);
      else a.art.load(photo(card, 9, 9, 45, 53, 8), actor.photo(), "w185");
      label(card, actor.name(), 65, 12, 136, 23, 14, PAPER, BOLD);
      label(card, actor.part(), 65, 36, 136, 22, 12, SOFT, Typeface.DEFAULT);
      card.setContentDescription(join(actor.name(), actor.part()));
      cast.add(
          card,
          () -> Toast.makeText(host, join(actor.name(), actor.part()), Toast.LENGTH_LONG).show(),
          false,
          this::warmNeighbors);
      i++;
    }
    if (data.cast().isEmpty())
      label(f, "Cast information unavailable.", 44, y + 39, 530, 30, 15, SOFT, BOLD);
    y += 136;
    RailView related = new RailView("related", "Recommendations", y, y - 196);
    related.titles(data.related(), "No recommendations available for this title.");
    b.extend(y + 195);
    present("actions");
  }
}

final class Synopsis extends Scene {
  private final Title title;

  Synopsis(MainActivity a, Title t) {
    super(a);
    title = t;
  }

  @Override
  void draw() {
    sky(b.page);
    heading(b.page, title.name(), 82, 56, 798, 79, 39);
    TextView text = paragraph(b.page, title.overview(), 82, 160, 794, 320, 17, 11);
    text.setMaxLines(Integer.MAX_VALUE);
    text.setEllipsize(null);
    text.setLayoutParams(
        new FrameLayout.LayoutParams(px(794), ViewGroup.LayoutParams.WRAP_CONTENT));
    ((FrameLayout.LayoutParams) text.getLayoutParams()).leftMargin = px(82);
    ((FrameLayout.LayoutParams) text.getLayoutParams()).topMargin = px(160);
    text.measure(
        View.MeasureSpec.makeMeasureSpec(px(794), View.MeasureSpec.EXACTLY),
        View.MeasureSpec.UNSPECIFIED);
    int end = 190 + (int) Math.ceil(text.getMeasuredHeight() / unit);
    b.line("back", 0).add(button(b.page, "‹   Back", 82, 18, 107, 36), a::back);
    if (end > 505) {
      for (int y = 430; y < end; y += 320) {
        int dest = Math.min(end - 415, y - 120);
        TextView next = button(b.page, "↓", 893, y, 38, 37);
        b.line("page" + y, dest).add(next, () -> b.move(KeyEvent.KEYCODE_DPAD_DOWN));
      }
      b.extend(end + 130);
      b.line("close", end - 410).add(button(b.page, "Back", 82, end, 102, 39), a::back);
    }
    present("back");
  }
}

final class Episodes extends Scene {
  private final Title title;
  private final Catalog.Season season;
  private List<Catalog.Episode> data;
  private int first;

  Episodes(MainActivity a, Title title, Catalog.Season season) {
    super(a);
    this.title = title;
    this.season = season;
  }

  @Override
  void draw() {
    if (data == null) {
      sky(b.page);
      center(b.page, "Loading " + season.name() + "…", 0, 173, 960, 48, 27, PAPER, SERIF);
      b.line("cancel", 0).add(button(b.page, "Back", 426, 300, 108, 42), a::back);
      Catalog cat = a.catalog;
      fetch(
          () -> cat.episodes(title, season.number()),
          ep -> {
            data = ep;
            a.show();
          },
          err -> {
            b = a.board = new Board(this);
            sky(b.page);
            message("Episodes unavailable", err, a::show);
            present("retry");
          });
      present("cancel");
      return;
    }
    FrameLayout f = b.page;
    Board.Line bar = b.line("top", 0);
    bar.add(button(f, "‹   Back", 44, 26, 98, 36), a::back);
    label(f, title.name() + "    /    " + season.name(), 163, 24, 498, 40, 18, PAPER, BOLD);
    if (data.isEmpty()) {
      center(f, "No episodes are listed for this season.", 0, 194, 960, 60, 22, SOFT, SERIF);
      present("top");
      return;
    }
    if (first > 0) bar.add(button(f, "‹  Previous", 663, 26, 114, 36), () -> chunk(-1));
    if (first + 24 < data.size()) bar.add(button(f, "Next  ›", 793, 26, 117, 36), () -> chunk(1));
    ImageView still = photo(f, 44, 96, 374, 211, 13);
    TextView number = overline(f, "", 44, 326, 361);
    TextView name = label(f, "", 44, 355, 370, 38, 23, PAPER, SERIF);
    TextView plot = paragraph(f, "", 44, 402, 373, 101, 14, 5);
    // Individual rows scroll inside a clipped panel. The still and synopsis stay fixed.
    FrameLayout mask = put(f, box(), 444, 87, 494, 425);
    mask.setClipChildren(true);
    int count = Math.min(24, data.size() - first);
    FrameLayout body = put(mask, box(), 0, 0, 494, Math.max(425, count * 82 + 16));
    for (int n = 0; n < count; n++) {
      int k = n;
      Catalog.Episode ep = data.get(first + n);
      Selection item = ep.item();
      Board.Line l = b.line("e" + n, 0);
      FrameLayout row = put(body, box(), 10, 9 + n * 82, 464, 71);
      row.setBackground(round(SURFACE, 11));
      center(row, String.format(Locale.US, "%02d", item.episode()), 8, 9, 52, 49, 21, LIME, SERIF);
      label(row, item.caption(), 68, 10, 366, 25, 16, PAPER, BOLD);
      long progress = a.shelf.position(item);
      label(
          row,
          join(
              progress > 0 ? "▶  Resume " + PlayerActivity.time(progress) : "▶  Play sample",
              ep.date()),
          68,
          37,
          365,
          20,
          13,
          SOFT,
          BOLD);
      row.setContentDescription(item.label());
      l.add(
          row,
          () -> a.play(item),
          false,
          () -> {
            int offset = Math.min(Math.max(0, k - 2), Math.max(0, count - 5));
            body.animate().translationY(-px(offset * 82)).setDuration(145).start();
            a.art.load(still, ep.image().isEmpty() ? title.art() : ep.image(), "w500");
            number.setText(join(item.number(), ep.date()));
            name.setText(item.caption());
            plot.setText(ep.summary().isEmpty() ? title.overview() : ep.summary());
          });
    }
    present("e0");
  }

  void chunk(int direction) {
    first = Math.max(0, first + 24 * direction);
    cursor = null;
    a.show();
  }
}
