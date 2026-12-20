package in.pirai.tv;

import static org.junit.Assert.*;

import java.util.*;
import org.json.*;
import org.junit.*;

public class CatalogTest {
  @Test
  public void mixedSearchOmitsPeopleAndHandlesMissingDatesAndArt() throws Exception {
    var results =
        Catalog.results(
            new JSONObject(
                """
{"results":[{"id":9,"media_type":"person","name":"Artist"},
 {"id":4,"adult":true,"title":"Excluded"},
 {"id":7,"media_type":"movie","title":"Hill","release_date":null,"poster_path":null},
 {"id":7,"media_type":"tv","name":"Sea","first_air_date":"2024-03-09","genre_ids":[10765]}]}
"""),
            false);
    assertEquals(2, results.size());
    assertEquals("", results.get(0).year());
    assertEquals("", results.get(0).art());
    assertEquals("2024", results.get(1).year());
    assertEquals("tv/7", results.get(1).key());
    assertTrue(results.get(1).genres().contains("Sci-Fi"));
  }

  @Test
  public void detailsContainRealSeasonsBeforeSpecialsAndMapCredits() throws Exception {
    var d =
        Catalog.parseDetails(
            new JSONObject(
                """
{"id":51,"name":"Series","genres":[{"name":"Drama"}],"number_of_seasons":2,
"credits":{"cast":[{"name":"A","profile_path":null,"character":"River"}]},
"seasons":[{"season_number":0,"name":"Specials"},{"season_number":1,"episode_count":3}],
"recommendations":{"results":[{"id":24,"name":"Next"}]}}
"""),
            true);
    assertEquals(1, d.seasons().get(0).number());
    assertEquals("River", d.cast().get(0).part());
    assertEquals("Drama", d.title().genres());
    assertTrue(d.related().get(0).tv());
  }

  @Test
  public void specialUsesSeasonZeroButHasItsOwnResumeKey() throws Exception {
    var episodes =
        Catalog.parseEpisodes(
            new JSONObject(
                """
                {"episodes":[{"episode_number":1,"name":"Special","still_path":null}]}
                """),
            Showcase.ALL[1],
            0);
    assertEquals("tv/-2/0/1", episodes.get(0).item().key());
    assertEquals("", episodes.get(0).image());
  }

  @Test
  public void textTypeGenreAndRatingCompose() throws Exception {
    Catalog c = new Catalog("");
    assertEquals(1, c.search(new Catalog.Query(" SiGNal ", 2, 4, 8)).size());
    assertTrue(c.search(new Catalog.Query("signal", 1, 4, 0)).isEmpty());
    assertTrue(c.search(new Catalog.Query("Moon", 1, 0, 9)).isEmpty());
    assertTrue(c.search(new Catalog.Query("no match", 0, 0, 0)).isEmpty());
  }

  @Test
  public void everyIllustratedRailAndSeasonIsNavigable() throws Exception {
    Catalog c = new Catalog("");
    for (int i = 0; i < Catalog.RAILS.length; i++) assertFalse(c.rail(i).isEmpty());
    for (Title t : Showcase.ALL) {
      assertFalse(c.details(t).related().contains(t));
      for (var s : c.details(t).seasons())
        assertEquals(s.count(), c.episodes(t, s.number()).size());
    }
  }

  /** Explicit opt-in. Regular CI and developer unit tests never require an API key. */
  @Test
  public void liveTmdbContract() throws Exception {
    Assume.assumeTrue("1".equals(System.getenv("PIRAI_LIVE_TEST")));
    assertFalse(BuildConfig.TMDB_TOKEN.isEmpty());
    Catalog c = new Catalog(BuildConfig.TMDB_TOKEN);
    for (int i = 0; i < Catalog.RAILS.length; i++) assertNotNull(c.rail(i));
    var movies = c.search(new Catalog.Query("Arrival", 1, 0, 0));
    var tv = c.search(new Catalog.Query("Planet Earth", 2, 0, 0));
    var film = c.details(movies.get(0));
    assertTrue(film.title().id() > 0);
    assertFalse(film.cast().isEmpty());
    assertFalse(film.title().poster().isEmpty());
    assertFalse(film.title().backdrop().isEmpty());
    assertNotNull(c.recommendations(film.title()));
    var series = c.details(tv.get(0));
    assertTrue(series.title().tv());
    assertFalse(c.episodes(series.title(), series.seasons().get(0).number()).isEmpty());
    assertFalse(c.search(new Catalog.Query("", 0, 2, 7)).isEmpty());
  }
}
