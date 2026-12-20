package in.pirai.tv;

import java.util.*;
import org.json.*;

/** Small, newest-first snapshots keep saved items available when the API is unreachable. */
final class Shelf {
  record Mark(Selection item, long position, long duration) {
    float fraction() {
      return duration <= 0 ? 0f : Math.min(1f, (float) position / duration);
    }
  }

  private final LinkedHashMap<String, Title> saved = new LinkedHashMap<>();
  private final LinkedHashMap<String, Mark> history = new LinkedHashMap<>();

  Shelf(String json) {
    try {
      JSONObject root = new JSONObject(json);
      JSONArray list = root.optJSONArray("list"), marks = root.optJSONArray("marks");
      if (list != null)
        for (int i = 0; i < list.length(); i++) {
          JSONObject o = list.optJSONObject(i);
          if (o == null) continue;
          Title t = Title.parse(o, false);
          if (t.id() != 0 && !t.name().isEmpty()) saved.put(t.key(), t);
        }
      if (marks != null)
        for (int i = 0; i < marks.length(); i++) {
          try {
            JSONObject m = marks.getJSONObject(i);
            update(Selection.decode(m.getString("item")), m.getLong("ms"), m.getLong("length"));
          } catch (JSONException ignored) {
            /* Skip only the damaged entry. */
          }
        }
    } catch (JSONException ignored) {
      /* First run or unreadable local data. */
    }
  }

  boolean contains(Title t) {
    return saved.containsKey(t.key());
  }

  void toggle(Title t) {
    if (saved.remove(t.key()) == null) saved.put(t.key(), t);
  }

  List<Title> list() {
    return newest(saved.values());
  }

  List<Mark> marks() {
    return newest(history.values());
  }

  private static <T> List<T> newest(Collection<T> data) {
    ArrayList<T> out = new ArrayList<>(data);
    Collections.reverse(out);
    return out;
  }

  Mark mark(Selection item) {
    return history.get(item.key());
  }

  long position(Selection item) {
    return mark(item) == null ? 0 : mark(item).position();
  }

  void update(Selection item, long ms, long duration) {
    history.remove(item.key());
    if (ms >= 500 && duration > ms + 750) {
      history.put(item.key(), new Mark(item, ms, duration));
      if (history.size() > 80) history.remove(history.keySet().iterator().next());
    }
  }

  String encode() {
    try {
      JSONArray list = new JSONArray(), marks = new JSONArray();
      for (Title t : saved.values()) list.put(t.json());
      for (Mark m : history.values()) {
        marks.put(
            new JSONObject()
                .put("item", m.item().encode())
                .put("ms", m.position())
                .put("length", m.duration()));
      }
      return new JSONObject().put("list", list).put("marks", marks).toString();
    } catch (JSONException e) {
      throw new IllegalStateException(e);
    }
  }
}
