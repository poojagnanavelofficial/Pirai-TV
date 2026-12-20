package in.pirai.tv;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;
import org.json.*;

final class Profiles {
  record Person(String id, String name, int icon) {}

  private final SharedPreferences prefs;
  private final List<Person> people = new ArrayList<>();

  Profiles(Context context) {
    prefs = context.getSharedPreferences("pirai.v1", Context.MODE_PRIVATE);
    try {
      JSONArray data = new JSONArray(prefs.getString("profiles", "[]"));
      for (int i = 0; i < data.length(); i++) {
        JSONObject entry = data.getJSONObject(i);
        people.add(
            new Person(entry.getString("id"), entry.getString("name"), entry.getInt("icon")));
      }
    } catch (JSONException ignored) {
      /* Preserve any valid profiles already read. */
    }
  }

  List<Person> all() {
    return Collections.unmodifiableList(people);
  }

  boolean store(Person previous, String raw, int icon) {
    String name = raw.trim();
    if (name.isEmpty()
        || people.stream().anyMatch(p -> !p.equals(previous) && p.name().equalsIgnoreCase(name)))
      return false;
    if (previous == null) people.add(new Person(UUID.randomUUID().toString(), name, icon));
    else people.set(people.indexOf(previous), new Person(previous.id(), name, icon));
    prefs.edit().putString("profiles", encoded()).apply();
    return true;
  }

  void remove(Person person) {
    people.remove(person);
    prefs.edit().putString("profiles", encoded()).remove("shelf." + person.id()).apply();
  }

  private String encoded() {
    JSONArray data = new JSONArray();
    try {
      for (Person p : people)
        data.put(new JSONObject().put("id", p.id()).put("name", p.name()).put("icon", p.icon()));
    } catch (JSONException e) {
      throw new IllegalStateException(e);
    }
    return data.toString();
  }

  Shelf read(String id) {
    return new Shelf(prefs.getString("shelf." + id, "{}"));
  }

  void save(String id, Shelf shelf) {
    prefs.edit().putString("shelf." + id, shelf.encode()).apply();
  }
}
