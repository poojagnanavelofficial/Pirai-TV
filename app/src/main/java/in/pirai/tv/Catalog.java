package in.pirai.tv;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** Blocking catalogue operations. The activity dispatches these off the main thread. */
final class Catalog {
  record Rail(String name, String path) {}

  record Season(int number, String name, int count) {}

  record Actor(String name, String part, String photo) {}

  record Episode(Selection item, String summary, String date, String image) {}

  record Details(
      Title title, String runtime, List<Actor> cast, List<Season> seasons, List<Title> related) {}

  record Genre(String name, int filmId, int tvId) {}

  record Query(String term, int type, int genre, int rating) {
    boolean accepts(Title t) {
      if ((type == 1 && t.tv()) || (type == 2 && !t.tv()) || t.rating() < rating) return false;
      if (genre == 0) return true;
      String needle = GENRES[genre].name();
      return t.genres().contains(needle)
          || (needle.equals("Sci-Fi") && t.genres().contains("Science Fiction"));
    }
  }

  static final Rail[] RAILS = {
    new Rail("Trending Today", "trending/all/day"),
    new Rail("Trending This Week", "trending/all/week"),
    new Rail("Latest Movies", "movie/now_playing"),
    new Rail("Popular Movies", "movie/popular"),
    new Rail("Popular TV Shows", "tv/popular"),
    new Rail("Ongoing Shows", "tv/on_the_air"),
    new Rail("Airing Today", "tv/airing_today"),
    new Rail("Upcoming Movies", "movie/upcoming"),
    new Rail("Top Rated Movies", "movie/top_rated"),
    new Rail("Top Rated TV Shows", "tv/top_rated")
  };
  static final Genre[] GENRES = {
    new Genre("All genres", 0, 0), new Genre("Action", 28, 10759), new Genre("Drama", 18, 18),
    new Genre("Mystery", 9648, 9648), new Genre("Sci-Fi", 878, 10765),
        new Genre("Adventure", 12, 10759),
    new Genre("Family", 10751, 10751), new Genre("Animation", 16, 16), new Genre("Comedy", 35, 35),
    new Genre("Crime", 80, 80), new Genre("Documentary", 99, 99), new Genre("Western", 37, 37)
  };

  static String genreName(int id) {
    return switch (id) {
      case 10759 -> "Action & Adventure";
      case 10765 -> "Sci-Fi & Fantasy";
      case 14 -> "Fantasy";
      case 36 -> "History";
      case 27 -> "Horror";
      case 10402 -> "Music";
      case 10749 -> "Romance";
      case 10770 -> "TV Movie";
      case 53 -> "Thriller";
      case 10752 -> "War";
      case 10762 -> "Kids";
      case 10763 -> "News";
      case 10764 -> "Reality";
      case 10766 -> "Soap";
      case 10767 -> "Talk";
      case 10768 -> "War & Politics";
      default -> {
        for (Genre g : GENRES) if (g.filmId == id && id != 0) yield g.name;
        yield null;
      }
    };
  }

  private record Cached(long at, String body) {}

  private final Map<String, Cached> cache =
      Collections.synchronizedMap(
          new LinkedHashMap<String, Cached>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Cached> e) {
              return size() > 32;
            }
          });
  private final String token;

  Catalog(String token) {
    this.token = token;
  }

  boolean demo() {
    return token.isEmpty();
  }

  static class Failure extends IOException {
    Failure(String why) {
      super(why);
    }
  }

  private JSONObject get(String path) throws IOException, JSONException {
    Cached hit = cache.get(path);
    if (hit != null && System.nanoTime() - hit.at < TimeUnit.MINUTES.toNanos(10))
      return new JSONObject(hit.body);
    boolean key = token.matches("[a-fA-F0-9]{32}");
    String url =
        "https://api.themoviedb.org/3/"
            + path
            + (path.contains("?") ? "&" : "?")
            + "language=en-US"
            + (key ? "&api_key=" + token : "");
    HttpsURLConnection c = (HttpsURLConnection) new URL(url).openConnection();
    c.setConnectTimeout(9000);
    c.setReadTimeout(13000);
    c.setInstanceFollowRedirects(false);
    c.setRequestProperty("Accept", "application/json");
    if (!key) c.setRequestProperty("Authorization", "Bearer " + token);
    try {
      int status = c.getResponseCode();
      if (status == 401 || status == 403)
        throw new Failure("TMDB access was declined. Try the illustrated collection.");
      if (status == 429) throw new Failure("TMDB is busy. Please try again shortly.");
      if (status == 404) throw new Failure("This item is no longer available.");
      if (status != 200) throw new Failure("TMDB is unavailable right now.");
      StringBuilder body = new StringBuilder();
      try (Reader input = new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8)) {
        char[] block = new char[8192];
        int n;
        while ((n = input.read(block)) != -1) {
          body.append(block, 0, n);
          if (body.length() > 4_000_000) throw new Failure("This response is too large.");
        }
      }
      String data = body.toString();
      JSONObject obj = new JSONObject(data);
      cache.put(path, new Cached(System.nanoTime(), data));
      return obj;
    } finally {
      c.disconnect();
    }
  }

  static List<Title> results(JSONObject response, boolean tv) {
    ArrayList<Title> titles = new ArrayList<>();
    JSONArray entries = response == null ? null : response.optJSONArray("results");
    if (entries == null) return titles;
    for (int i = 0; i < entries.length(); i++) {
      JSONObject o = entries.optJSONObject(i);
      if (o == null || o.optBoolean("adult") || "person".equals(o.optString("media_type")))
        continue;
      Title t = Title.parse(o, tv);
      if (t.id() > 0 && !t.name().isEmpty()) titles.add(t);
    }
    return titles;
  }

  List<Title> rail(int index) throws Exception {
    if (demo()) return Showcase.rail(index);
    String path = RAILS[index].path();
    return results(get(path), path.startsWith("tv/"));
  }

  List<Title> recommendations(Title seed) throws Exception {
    if (demo() || seed.id() < 0) return Showcase.details(seed).related();
    List<Title> data = results(get(seed.key() + "/recommendations"), seed.tv());
    if (data.isEmpty()) data = results(get(seed.key() + "/similar"), seed.tv());
    return data;
  }

  List<Title> search(Query q) throws Exception {
    List<Title> pool = new ArrayList<>();
    if (demo()) {
      String needle = q.term.trim().toLowerCase(Locale.ROOT);
      for (Title t : Showcase.ALL)
        if (t.name().toLowerCase(Locale.ROOT).contains(needle)) pool.add(t);
    } else if (q.term.trim().isEmpty()) {
      Genre g = GENRES[q.genre];
      String extra = "?include_adult=false&sort_by=popularity.desc&vote_average.gte=" + q.rating;
      if (q.rating > 0) extra += "&vote_count.gte=25";
      if (q.type != 2)
        pool.addAll(
            results(
                get("discover/movie" + extra + (q.genre == 0 ? "" : "&with_genres=" + g.filmId)),
                false));
      if (q.type != 1)
        pool.addAll(
            results(
                get("discover/tv" + extra + (q.genre == 0 ? "" : "&with_genres=" + g.tvId)), true));
    } else {
      String type = q.type == 0 ? "multi" : q.type == 1 ? "movie" : "tv";
      String encoded = URLEncoder.encode(q.term.trim(), "UTF-8");
      String path = "search/" + type + "?include_adult=false&query=" + encoded;
      JSONObject page = get(path);
      pool.addAll(results(page, q.type == 2));
      if (page.optInt("total_pages") > 1 && (q.genre > 0 || q.rating > 0)) {
        pool.addAll(results(get(path + "&page=2"), q.type == 2));
      }
    }
    pool.removeIf(t -> !q.accepts(t));
    return pool;
  }

  Details details(Title title) throws Exception {
    if (title.id() < 0) return Showcase.details(title);
    if (demo())
      return new Details(title, "", new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    return parseDetails(
        get(title.key() + "?append_to_response=credits,recommendations"), title.tv());
  }

  static Details parseDetails(JSONObject data, boolean tv) {
    Title title = Title.parse(data, tv);
    ArrayList<Actor> cast = new ArrayList<>();
    JSONObject credits = data.optJSONObject("credits");
    JSONArray actors = credits == null ? null : credits.optJSONArray("cast");
    if (actors != null)
      for (int i = 0; i < actors.length() && cast.size() < 18; i++) {
        JSONObject p = actors.optJSONObject(i);
        if (p != null && !Title.string(p, "name").isEmpty())
          cast.add(
              new Actor(
                  Title.string(p, "name"),
                  Title.string(p, "character"),
                  Title.string(p, "profile_path")));
      }
    ArrayList<Season> seasons = new ArrayList<>();
    JSONArray series = data.optJSONArray("seasons");
    if (series != null)
      for (int i = 0; i < series.length(); i++) {
        JSONObject s = series.optJSONObject(i);
        if (s == null) continue;
        int n = s.optInt("season_number", -1);
        if (n >= 0)
          seasons.add(new Season(n, s.optString("name", "Season " + n), s.optInt("episode_count")));
      }
    seasons.sort(Comparator.comparingInt(s -> s.number() == 0 ? Integer.MAX_VALUE : s.number()));
    int minutes = data.optInt("runtime");
    int count = data.optInt("number_of_seasons");
    String length =
        tv
            ? (count > 0 ? count + (count == 1 ? " season" : " seasons") : "")
            : (minutes > 0 ? minutes + " min" : "");
    return new Details(
        title, length, cast, seasons, results(data.optJSONObject("recommendations"), tv));
  }

  List<Episode> episodes(Title title, int season) throws Exception {
    if (title.id() < 0) return Showcase.episodes(title, season);
    return parseEpisodes(get(title.key() + "/season/" + season), title, season);
  }

  static List<Episode> parseEpisodes(JSONObject response, Title title, int season) {
    JSONArray data = response.optJSONArray("episodes");
    List<Episode> list = new ArrayList<>();
    if (data != null)
      for (int i = 0; i < data.length(); i++) {
        JSONObject ep = data.optJSONObject(i);
        if (ep == null || ep.optInt("episode_number") == 0) continue;
        int n = ep.optInt("episode_number");
        String name = Title.string(ep, "name");
        list.add(
            new Episode(
                new Selection(title, season, n, name.isEmpty() ? "Episode " + n : name),
                Title.string(ep, "overview"),
                Title.string(ep, "air_date"),
                Title.string(ep, "still_path")));
      }
    return list;
  }
}
