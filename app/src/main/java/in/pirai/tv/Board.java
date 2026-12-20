package in.pirai.tv;

import android.view.*;
import android.widget.*;
import java.util.*;

/** Remote focus follows logical rows, never geometric guesses between a nav tab and a poster. */
final class Board extends FrameLayout {
  record Cursor(String row, int index) {}

  final Ui u;
  final FrameLayout page;
  final ArrayList<Line> rows = new ArrayList<>();
  int height = 540;
  int current = -1;

  Board(Ui ui) {
    super(ui.host);
    u = ui;
    setBackgroundColor(Ui.INK);
    page = u.put(this, u.box(), 0, 0, 960, 540);
    setFocusable(false);
  }

  Line line(String name, int scrollY) {
    return line(name, scrollY, page);
  }

  Line line(String name, int scrollY, FrameLayout layer) {
    Line line = new Line(name, scrollY, layer);
    rows.add(line);
    return line;
  }

  void extend(int h) {
    height = Math.max(h, 540);
    page.getLayoutParams().height = u.px(height);
    page.requestLayout();
  }

  Cursor cursor() {
    if (current < 0 || current >= rows.size()) return null;
    Line r = rows.get(current);
    return new Cursor(r.name, r.at);
  }

  void select(String name, int index) {
    for (Line r : rows)
      if (r.name.equals(name)) {
        r.prepare();
        if (!r.items.isEmpty()) {
          r.go(index);
          return;
        }
      }
    for (Line r : rows)
      if (!r.items.isEmpty()) {
        r.go(0);
        return;
      }
  }

  void restore(Cursor state, String fallback) {
    if (state != null) {
      select(state.row, state.index);
      return;
    }
    for (Line r : rows)
      if (r.name.equals(fallback)) {
        select(fallback, r.at);
        return;
      }
    select(fallback, 0);
  }

  boolean move(int key) {
    if (current < 0 || current >= rows.size()) return false;
    Line now = rows.get(current);
    if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
      if (findFocus() instanceof EditText && now.items.size() == 1) return false;
      now.go(now.at + (key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1));
      return true;
    }
    if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
      int dir = key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1;
      for (int i = current + dir; i >= 0 && i < rows.size(); i += dir) {
        Line r = rows.get(i);
        r.prepare();
        if (!r.items.isEmpty()) {
          r.go(r.name.startsWith("grid") && now.name.startsWith("grid") ? now.at : r.at);
          break;
        }
      }
      return true;
    }
    return false;
  }

  final class Line {
    final String name;
    final int scroll;
    final FrameLayout layer;
    final List<View> items = new ArrayList<>();
    int at;
    int shift;
    Runnable pending;

    void prepare() {
      Runnable action = pending;
      pending = null;
      if (action != null) action.run();
    }

    Line(String name, int scrollY, FrameLayout layer) {
      this.name = name;
      this.scroll = scrollY;
      this.layer = layer;
    }

    void clear() {
      items.clear();
      layer.removeAllViews();
      layer.setTranslationX(0);
      shift = 0;
      at = 0;
    }

    <T extends View> T add(T v, Runnable click) {
      return add(v, click, false, null);
    }

    <T extends View> T add(T v, Runnable click, boolean active, Runnable onEnter) {
      v.setFocusable(true);
      v.setFocusableInTouchMode(true);
      v.setDefaultFocusHighlightEnabled(false);
      if (click != null) v.setOnClickListener(x -> click.run());
      items.add(v);
      if (active) u.focused(v, false, true);
      v.setOnFocusChangeListener(
          (widget, focused) -> {
            u.focused(widget, focused, active);
            if (!focused || !items.contains(widget)) return;
            current = rows.indexOf(this);
            at = items.indexOf(widget);
            int target = Math.min(Math.max(0, height - 540), Math.max(0, scroll));
            page.animate().translationY(-u.px(target)).setDuration(175).start();
            if (layer != page) {
              LayoutParams p = (LayoutParams) widget.getLayoutParams();
              int left = p.leftMargin, right = left + p.width;
              if (left - shift < u.px(40)) shift = Math.max(0, left - u.px(44));
              if (right - shift > u.px(922)) shift = right - u.px(916);
              layer.animate().translationX(-shift).setDuration(135).start();
            }
            if (current + 1 < rows.size()) rows.get(current + 1).prepare();
            if (onEnter != null) onEnter.run();
          });
      return v;
    }

    void go(int index) {
      if (items.isEmpty()) return;
      at = Math.min(Math.max(0, index), items.size() - 1);
      items.get(at).requestFocus();
    }
  }
}
