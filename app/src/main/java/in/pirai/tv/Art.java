package in.pirai.tv;

import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.*;
import java.lang.ref.WeakReference;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** Only fetch artwork in or near the viewport. Deduplicate identical covers across rails. */
final class Art {
  private final Context context;
  private final Handler main = new Handler(Looper.getMainLooper());
  private final ExecutorService workers = Executors.newFixedThreadPool(4);
  private final Map<String, List<WeakReference<ImageView>>> requests = new HashMap<>();
  private final LruCache<String, Bitmap> cache =
      new LruCache<String, Bitmap>(28 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap b) {
          return b.getAllocationByteCount();
        }
      };

  Art(Context c) {
    context = c.getApplicationContext();
  }

  void load(ImageView v, String path, String size) {
    String key = size + ":" + path;
    v.setTag(key);
    v.setImageDrawable(null);
    if (path.isEmpty()) return;
    Bitmap existing = cache.get(key);
    if (existing != null) {
      v.setImageBitmap(existing);
      return;
    }
    WeakReference<ImageView> ref = new WeakReference<>(v);
    if (requests.containsKey(key)) {
      requests.get(key).add(ref);
      return;
    }
    ArrayList<WeakReference<ImageView>> targets = new ArrayList<>();
    targets.add(ref);
    requests.put(key, targets);
    workers.execute(
        () -> {
          Bitmap result = null;
          try {
            result = decode(path, size);
          } catch (Exception ignored) {
            /* Text remains readable without artwork. */
          }
          final Bitmap image = result;
          main.post(
              () -> {
                requests.remove(key);
                if (image == null || workers.isShutdown()) return;
                cache.put(key, image);
                for (WeakReference<ImageView> weak : targets) {
                  ImageView view = weak.get();
                  if (view != null && key.equals(view.getTag())) {
                    view.setImageBitmap(image);
                    view.setAlpha(.2f);
                    view.animate().alpha(1).setDuration(180).start();
                  }
                }
              });
        });
  }

  private Bitmap decode(String path, String size) throws IOException {
    BitmapFactory.Options options = new BitmapFactory.Options();
    options.inPreferredConfig = Bitmap.Config.RGB_565;
    if (!path.startsWith("/")) {
      int id =
          switch (path) {
            case "rail" -> R.drawable.rail;
            case "race" -> R.drawable.race;
            case "orbit" -> R.drawable.orbit;
            case "bird" -> R.drawable.bird;
            case "ember" -> R.drawable.ember;
            case "forest" -> R.drawable.forest;
            case "kite" -> R.drawable.kite;
            default -> R.drawable.moon;
          };
      options.inSampleSize = size.equals("w1280") ? 1 : 4;
      return BitmapFactory.decodeResource(context.getResources(), id, options);
    }
    if (!path.matches("/[a-zA-Z0-9._-]+")) return null;
    HttpURLConnection c =
        (HttpURLConnection) new URL("https://image.tmdb.org/t/p/" + size + path).openConnection();
    c.setConnectTimeout(8000);
    c.setReadTimeout(12000);
    try (InputStream in = c.getInputStream()) {
      return BitmapFactory.decodeStream(in, null, options);
    } finally {
      c.disconnect();
    }
  }

  void close() {
    workers.shutdownNow();
    cache.evictAll();
    requests.clear();
  }
}
