package in.pirai.tv;

import org.json.JSONException;
import org.json.JSONObject;

/** Episode zero denotes a title-level preview. Specials may use season zero. */
record Selection(Title title, int season, int episode, String caption) {
  Selection(Title title) {
    this(title, 0, 0, "");
  }

  String key() {
    return title.key() + "/" + season + "/" + episode;
  }

  String number() {
    return episode == 0 ? "" : "S" + season + " E" + episode;
  }

  String label() {
    return episode == 0 ? title.name() : number() + "   " + caption;
  }

  String encode() {
    try {
      return title.json().put("s", season).put("e", episode).put("caption", caption).toString();
    } catch (JSONException e) {
      throw new IllegalArgumentException(e);
    }
  }

  static Selection decode(String raw) throws JSONException {
    JSONObject o = new JSONObject(raw);
    return new Selection(
        Title.parse(o, false), o.optInt("s"), o.optInt("e"), o.optString("caption"));
  }
}
