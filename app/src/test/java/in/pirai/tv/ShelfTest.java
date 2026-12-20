package in.pirai.tv;

import static org.junit.Assert.*;

import org.junit.Test;

public class ShelfTest {
  final Title film = Showcase.ALL[0];
  final Title series = Showcase.ALL[1];

  @Test
  public void profilesDoNotShareListOrResumePoints() {
    Shelf left = new Shelf("{}"), right = new Shelf("{}");
    left.toggle(film);
    left.update(new Selection(film), 3400, 30441);
    assertTrue(new Shelf(left.encode()).contains(film));
    assertFalse(right.contains(film));
    assertTrue(right.marks().isEmpty());
  }

  @Test
  public void marksSurviveReloadAndRemainEpisodeSpecific() {
    Shelf data = new Shelf("{}");
    Selection a = new Selection(series, 1, 1, "Pilot"), b = new Selection(series, 2, 1, "Station");
    data.update(a, 11000, 30000);
    data.update(b, 2000, 30000);
    Shelf restored = new Shelf(data.encode());
    assertEquals(11000, restored.position(a));
    assertEquals(2000, restored.position(b));
    assertEquals(0, restored.position(new Selection(series)));
    assertEquals(b, restored.marks().get(0).item());
    restored.update(b, 30000, 30000);
    assertNull(restored.mark(b));
    assertEquals(11000, restored.position(a));
  }

  @Test
  public void invalidAndNearlyFinishedPositionsAreRemoved() {
    Selection s = new Selection(film);
    Shelf data = new Shelf("{}");
    for (long time : new long[] {0, -1, 30100, 29400, 250}) {
      data.update(s, 2500, 30000);
      data.update(s, time, 30000);
      assertNull(data.mark(s));
    }
  }

  @Test
  public void sameNumericIdCanReferToMovieAndSeries() {
    Title other = new Title(film.id(), true, "Series", "", "", 0, "", "", "");
    Shelf data = new Shelf("broken");
    data.toggle(film);
    data.toggle(other);
    assertEquals(2, data.list().size());
    assertEquals(other, data.list().get(0));
    data.toggle(film);
    assertFalse(data.contains(film));
    assertTrue(data.contains(other));
  }

  @Test
  public void historyIsBounded() {
    Shelf data = new Shelf("{}");
    for (int i = 1; i <= 90; i++) data.update(new Selection(series, 1, i, "Episode"), 1000, 30000);
    assertEquals(80, data.marks().size());
    assertEquals(90, data.marks().get(0).item().episode());
  }
}
