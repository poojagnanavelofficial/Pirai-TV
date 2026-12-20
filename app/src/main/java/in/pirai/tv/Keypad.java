package in.pirai.tv;

import static in.pirai.tv.Ui.*;

import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.Locale;

/** Consistent D-pad input even on TVs without a working system keyboard. */
final class Keypad {
  private final MainActivity activity;
  final Board board;
  final EditText target;
  private final TextView preview;
  private final StringBuilder value;
  private final int limit, action;

  Keypad(MainActivity activity, EditText field, int limit, int action) {
    this.activity = activity;
    Ui ui = activity.u;
    this.limit = limit;
    this.action = action;
    target = field;
    value = new StringBuilder(field.getText().toString());
    board = new Board(ui);
    FrameLayout f = board.page;
    ui.sky(f);
    ui.overline(
        f, action == EditorInfo.IME_ACTION_DONE ? "PROFILE NAME" : "FIND A TITLE", 167, 45, 585);
    preview = ui.label(f, "", 167, 71, 631, 54, 28, PAPER, SERIF);
    ui.fill(f, BORDER, 167, 132, 626, 1);
    String[] rows = {"ABCDEFGHI", "JKLMNOPQR", "STUVWXYZ-", "123456789"};
    for (int r = 0; r < rows.length; r++) {
      Board.Line line = board.line("grid" + r, 0);
      for (int j = 0; j < 9; j++) {
        String letter = rows[r].substring(j, j + 1);
        line.add(
            ui.button(f, letter, 167 + j * 70, 161 + r * 57, 60, 45),
            () -> {
              boolean start = value.length() == 0 || value.charAt(value.length() - 1) == ' ';
              append(start ? letter : letter.toLowerCase(Locale.ROOT));
            });
      }
    }
    Board.Line last = board.line("grid4", 0);
    last.add(ui.button(f, "0", 167, 401, 60, 45), () -> append("0"));
    last.add(ui.button(f, "Space", 237, 401, 108, 45), () -> append(" "));
    last.add(ui.button(f, "Delete", 355, 401, 98, 45), this::delete);
    last.add(
        ui.button(f, "Clear", 463, 401, 93, 45),
        () -> {
          value.setLength(0);
          refresh();
        });
    last.add(
        ui.button(f, action == EditorInfo.IME_ACTION_DONE ? "Done" : "Search", 566, 401, 221, 45),
        this::accept,
        true,
        null);
    ui.center(
        f,
        "Use the arrows to move and OK to select. Back cancels.",
        0,
        472,
        960,
        21,
        13,
        SOFT,
        BOLD);
    refresh();
  }

  private void refresh() {
    preview.setText(activity.getString(R.string.keypad_preview, value));
  }

  private void append(String s) {
    if (s.length() + value.length() <= limit) value.append(s);
    refresh();
  }

  private void delete() {
    if (value.length() > 0)
      value.delete(value.offsetByCodePoints(value.length(), -1), value.length());
    refresh();
  }

  private void accept() {
    target.setText(value.toString().trim());
    target.setSelection(target.length());
    activity.closeKeypad();
    target.onEditorAction(action);
  }

  boolean handle(KeyEvent e) {
    int code = e.getKeyCode();
    if (code == KeyEvent.KEYCODE_DPAD_CENTER
        || code == KeyEvent.KEYCODE_ENTER
        || code == KeyEvent.KEYCODE_NUMPAD_ENTER) {
      View focus = board.findFocus();
      if (e.getAction() == KeyEvent.ACTION_UP && !e.isCanceled() && focus != null)
        focus.performClick();
      return true;
    }
    if (e.getAction() == KeyEvent.ACTION_DOWN) {
      int k = e.getKeyCode();
      if (board.move(k)) return true;
      if (k == KeyEvent.KEYCODE_DEL) {
        delete();
        return true;
      }
      if (e.isPrintingKey() && e.getUnicodeChar() > 0) {
        append(new String(Character.toChars(e.getUnicodeChar())));
        return true;
      }
    }
    return false;
  }
}
