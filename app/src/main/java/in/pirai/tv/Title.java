package in.pirai.tv;

import java.util.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The movie and TV namespaces overlap in TMDB. Negative IDs belong to the illustrated collection.
 */
public record Title(
    int id,
    boolean tv,
    String name,
    String overview,
    String date,
    double rating,
    String poster,
    String backdrop,
    String genres) {
  String key() {
    return (tv ? "tv/" : "movie/") + id;
  }

  String year() {
    return date.length() < 4 ? "" : date.substring(0, 4);
  }

  String kind() {
    return tv ? "Series" : "Movie";
  }

  String score() {
    return rating > 0 ? String.format(Locale.US, "%.1f", rating) : "NR";
  }

  String art() {
    return backdrop.isEmpty() ? poster : backdrop;
  }

  static String string(JSONObject o, String field) {
    return o.isNull(field) ? "" : o.optString(field, "").trim();
  }

  static Title parse(JSONObject o, boolean isTv) {
    boolean tv = "tv".equals(o.optString("media_type", isTv ? "tv" : "movie"));
    var names = new ArrayList<String>();
    JSONArray genres = o.optJSONArray("genres");
    if (genres != null) {
      for (int i = 0; i < genres.length(); i++) {
        JSONObject g = genres.optJSONObject(i);
        if (g != null && !string(g, "name").isEmpty()) names.add(string(g, "name"));
      }
    }
    JSONArray ids = o.optJSONArray("genre_ids");
    if (ids != null && names.isEmpty()) {
      for (int i = 0; i < ids.length(); i++) {
        String name = Catalog.genreName(ids.optInt(i));
        if (name != null) names.add(name);
      }
    }
    return new Title(
        o.optInt("id"),
        tv,
        string(o, tv ? "name" : "title"),
        string(o, "overview"),
        string(o, tv ? "first_air_date" : "release_date"),
        o.optDouble("vote_average", 0),
        string(o, "poster_path"),
        string(o, "backdrop_path"),
        names.isEmpty() ? string(o, "genre_text") : String.join("  •  ", names));
  }

  JSONObject json() {
    try {
      return new JSONObject()
          .put("id", id)
          .put("media_type", tv ? "tv" : "movie")
          .put(tv ? "name" : "title", name)
          .put("overview", overview)
          .put(tv ? "first_air_date" : "release_date", date)
          .put("vote_average", rating)
          .put("poster_path", poster)
          .put("backdrop_path", backdrop)
          .put("genre_text", genres);
    } catch (JSONException error) {
      throw new IllegalArgumentException(error);
    }
  }
}
