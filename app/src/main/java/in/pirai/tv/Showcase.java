package in.pirai.tv;

import static in.pirai.tv.Catalog.*;

import java.util.*;

/**
 * A build without a TMDB credential has an explicit, entirely fictional catalogue for exploring the
 * interface.
 */
final class Showcase {
  static final Title[] ALL = {
    story(
        1,
        false,
        "Salt Moon",
        "moon",
        "2026-02-13",
        8.7,
        "Mystery  •  Drama",
        "Every full moon, a lighthouse sends a message in her father's voice. Tonight, Meera rows"
            + " out to answer it."),
    story(
        2,
        true,
        "The Last Signal",
        "orbit",
        "2025-11-21",
        8.5,
        "Sci-Fi  •  Adventure",
        "A radio astronomer in Kodaikanal intercepts a distress call from a moon that has no human"
            + " visitors."),
    story(
        3,
        false,
        "Madras After Dark",
        "race",
        "2026-11-14",
        8.1,
        "Action  •  Crime",
        "A cab driver has one night to bring a stranger home before the monsoon closes the only"
            + " road out of Madras."),
    story(
        4,
        true,
        "Blue Mountain Mail",
        "rail",
        "2026-07-17",
        7.9,
        "Adventure  •  Mystery",
        "On the morning train to Ooty, a letter arrives for a passenger who disappeared on the same"
            + " route in 1948."),
    story(
        5,
        false,
        "Ember",
        "ember",
        "2026-01-24",
        8.9,
        "Drama  •  Music",
        "A drummer returns home for the temple festival and learns the one rhythm her grandmother"
            + " refused to teach her."),
    story(
        6,
        true,
        "Negative Space",
        "bird",
        "2025-08-09",
        8.4,
        "Crime  •  Mystery",
        "A Chennai photographer finds the same stranger in every roll of film recovered from a"
            + " shuttered cinema."),
    story(
        7,
        false,
        "Where the Rain Sleeps",
        "forest",
        "2027-02-11",
        0,
        "Adventure  •  Drama",
        "Deep in the Western Ghats, an old map leads a young botanist to a bridge that appears only"
            + " in the rain."),
    story(
        8,
        false,
        "Paper Sky",
        "kite",
        "2026-05-14",
        7.8,
        "Family  •  Animation  •  Comedy",
        "With a homemade kite and a dog named Rocket, Kavi sets out to send a letter to a cloud.")
  };

  private static Title story(
      int n,
      boolean tv,
      String title,
      String image,
      String date,
      double score,
      String genres,
      String story) {
    return new Title(-n, tv, title, story, date, score, image, image, genres);
  }

  static List<Title> rail(int index) {
    int[][] order = {
      {1, 2, 3, 4, 5, 6, 7, 8},
      {5, 6, 4, 1, 8, 2},
      {3, 8, 1, 5},
      {8, 3, 5, 1},
      {6, 2, 4},
      {2, 4, 6},
      {4, 6},
      {7},
      {5, 1, 3, 8},
      {2, 6, 4}
    };
    ArrayList<Title> result = new ArrayList<>();
    for (int n : order[index]) result.add(ALL[n - 1]);
    return result;
  }

  private static final String[] ACTORS = {
    "Janani Dev", "Jeeva Raman", "Ahalya Ravi", "Adil Kumar", "Anu Hari", "Veer Selvan"
  };
  private static final String[] ROLES = {"Meera", "Arul", "Rani", "Mani", "Mallika", "Kavin"};

  static Details details(Title title) {
    ArrayList<Actor> cast = new ArrayList<>();
    for (int i = 0; i < 4; i++)
      cast.add(new Actor(ACTORS[(i + Math.abs(title.id() + 1)) % 6], ROLES[i], ""));
    ArrayList<Season> seasons = new ArrayList<>();
    if (title.tv()) for (int n = 1; n <= 2; n++) seasons.add(new Season(n, "Season " + n, 4));
    List<Title> related = rail(0);
    related.removeIf(t -> t.key().equals(title.key()));
    return new Details(title, title.tv() ? "2 seasons" : "112 min", cast, seasons, related);
  }

  static List<Episode> episodes(Title title, int season) {
    String[] names =
        switch (title.id()) {
          case -2 ->
              new String[] {
                "Static",
                "Echo chamber",
                "First light",
                "Transmission",
                "Two moons",
                "Outside the relay",
                "An empty suit",
                "Home frequency"
              };
          case -4 ->
              new String[] {
                "Platform three",
                "Return ticket",
                "The porter",
                "Last stop",
                "Lost luggage",
                "A missing page",
                "The old tunnel",
                "Daybreak"
              };
          default ->
              new String[] {
                "Contact sheet",
                "Double exposure",
                "Night shift",
                "The print",
                "Silver salts",
                "Against the light",
                "Final cut",
                "The last frame"
              };
        };
    ArrayList<Episode> list = new ArrayList<>();
    for (int i = 0; i < 4; i++)
      list.add(
          new Episode(
              new Selection(title, season, i + 1, names[(season - 1) * 4 + i]),
              "",
              "",
              title.art()));
    return list;
  }
}
