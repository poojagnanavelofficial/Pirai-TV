package in.pirai.tv;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.util.Random;

/** TV design grid: 960 x 540 logical units on a 16:9 screen. */
class Ui {
  static final int INK = 0xff080c13, SURFACE = 0xff17232e, PAPER = 0xfff6f8f5, SOFT = 0xffb8c7d2;
  static final int LIME = 0xffd5fa92, HONEY = 0xffffd384, GLASS = 0xd9212e39, BORDER = 0x35cee3ed;
  static final int[] TINTS = {
    0xffed956c, 0xff86cbe3, 0xffb9a0ee, 0xffaacd74, 0xfff4c36b, 0xfff49aba
  };
  static final Typeface BOLD = Typeface.create("sans-serif-medium", Typeface.NORMAL);
  static final Typeface HEAVY = Typeface.create("sans-serif-black", Typeface.NORMAL);
  static final Typeface SERIF = Typeface.create("serif", Typeface.NORMAL);
  final Activity host;
  final float unit;

  Ui(Activity activity) {
    host = activity;
    var metrics = host.getResources().getDisplayMetrics();
    unit = Math.min(metrics.widthPixels / 960f, metrics.heightPixels / 540f);
  }

  int px(float n) {
    return Math.round(n * unit);
  }

  @SuppressWarnings("deprecation")
  static void fullscreen(Activity a) {
    if (android.os.Build.VERSION.SDK_INT >= 30) {
      Window window = a.getWindow();
      window.setDecorFitsSystemWindows(false);
      // Both activities enter fullscreen before setContentView creates the decor.
      WindowInsetsController bars = window.getDecorView().getWindowInsetsController();
      if (bars != null) {
        bars.hide(WindowInsets.Type.systemBars());
        bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        return;
      }
    }
    a.getWindow()
        .getDecorView()
        .setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
  }

  FrameLayout box() {
    FrameLayout f = new FrameLayout(host);
    f.setClipChildren(false);
    f.setClipToPadding(false);
    return f;
  }

  <T extends View> T put(FrameLayout into, T view, float x, float y, float w, float h) {
    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(px(w), px(h));
    p.leftMargin = px(x);
    p.topMargin = px(y);
    into.addView(view, p);
    return view;
  }

  View fill(FrameLayout parent, int color, float x, float y, float w, float h) {
    View v = put(parent, new View(host), x, y, w, h);
    v.setBackgroundColor(color);
    return v;
  }

  GradientDrawable shape(int bg, float radius, int border, float thickness) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(bg);
    d.setCornerRadius(px(radius));
    if (thickness > 0) d.setStroke(Math.max(1, px(thickness)), border);
    return d;
  }

  Drawable round(int color, int radius) {
    return shape(color, radius, 0, 0);
  }

  void fade(
      FrameLayout f, int x, int y, int w, int h, GradientDrawable.Orientation dir, int... colors) {
    put(f, new View(host), x, y, w, h).setBackground(new GradientDrawable(dir, colors));
  }

  TextView label(
      FrameLayout parent,
      String text,
      float x,
      float y,
      float w,
      float h,
      float size,
      int color,
      Typeface font) {
    TextView v = put(parent, new TextView(host), x, y, w, h);
    v.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
    v.setIncludeFontPadding(false);
    v.setTextColor(color);
    v.setTypeface(font);
    v.setMaxLines(1);
    v.setEllipsize(TextUtils.TruncateAt.END);
    v.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
    v.setText(text);
    return v;
  }

  TextView center(
      FrameLayout p,
      String s,
      float x,
      float y,
      float w,
      float h,
      float size,
      int c,
      Typeface font) {
    TextView v = label(p, s, x, y, w, h, size, c, font);
    v.setGravity(Gravity.CENTER);
    return v;
  }

  TextView overline(FrameLayout p, String s, int x, int y, int w) {
    TextView v = label(p, s, x, y, w, 20, 11, LIME, BOLD);
    v.setLetterSpacing(.16f);
    return v;
  }

  void heading(FrameLayout p, String s, int x, int y, int width, int height, int max) {
    TextView t = label(p, s, x, y, width, height, max, PAPER, SERIF);
    t.setMaxLines(s.length() > 26 ? 2 : 1);
    t.setAutoSizeTextTypeUniformWithConfiguration(px(20), px(max), 1, TypedValue.COMPLEX_UNIT_PX);
  }

  TextView paragraph(FrameLayout p, String s, int x, int y, int w, int h, int size, int max) {
    TextView t = label(p, s, x, y, w, h, size, 0xffd9e2e8, Typeface.DEFAULT);
    t.setGravity(Gravity.TOP | Gravity.START);
    t.setMaxLines(max);
    t.setLineSpacing(px(2), 1f);
    return t;
  }

  TextView button(FrameLayout f, String label, int x, int y, int w, int h) {
    TextView t = center(f, label, x, y, w, h, 14, PAPER, BOLD);
    t.setBackground(shape(GLASS, h / 2f, BORDER, .8f));
    return t;
  }

  void focused(View v, boolean on, boolean active) {
    if (v instanceof TextView t && !(v instanceof EditText)) {
      t.setBackground(
          on
              ? round(LIME, 30)
              : shape(active ? 0xff33483f : GLASS, 30, active ? LIME : BORDER, .8f));
      t.setTextColor(on ? INK : active ? LIME : PAPER);
    } else {
      v.setForeground(on ? shape(Color.TRANSPARENT, 11, LIME, 2.6f) : null);
    }
    v.setTranslationZ(on ? px(3) : 0);
    float scale = on ? 1.035f : 1f;
    v.animate().scaleX(scale).scaleY(scale).setDuration(125).start();
  }

  void brand(FrameLayout f, int x, int y, int h) {
    put(f, new Glyph(host, -1), x, y, h, h);
    TextView name = label(f, "PIRAI", x + h + 7, y, h * 3, h, h * .66f, PAPER, HEAVY);
    name.setLetterSpacing(.14f);
  }

  void sky(FrameLayout f) {
    put(f, new Sky(host), 0, 0, 960, 540);
  }

  ImageView photo(FrameLayout f, int x, int y, int w, int h, int radius) {
    ImageView im = put(f, new ImageView(host), x, y, w, h);
    im.setScaleType(ImageView.ScaleType.CENTER_CROP);
    im.setBackground(round(SURFACE, radius));
    im.setClipToOutline(true);
    return im;
  }

  /** Star chart on profile screens. Points are fixed so redrawing never flickers. */
  static class Sky extends View {
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RadialGradient glow =
        new RadialGradient(470, 260, 525, 0xff17323a, INK, Shader.TileMode.CLAMP);
    private final Random r = new Random(4573);

    Sky(Context c) {
      super(c);
    }

    @Override
    protected void onDraw(Canvas c) {
      c.scale(getWidth() / 960f, getHeight() / 540f);
      paint.setStyle(Paint.Style.FILL);
      paint.setShader(glow);
      c.drawRect(0, 0, 960, 540, paint);
      paint.setShader(null);
      r.setSeed(4573);
      for (int i = 0; i < 205; i++) {
        paint.setColor(i % 12 == 0 ? 0x96deeebe : 0x38b7e3e5);
        c.drawCircle(r.nextInt(960), r.nextInt(540), i % 12 == 0 ? 1 : .6f, paint);
      }
      c.rotate(-22, 480, 270);
      paint.setStyle(Paint.Style.STROKE);
      paint.setColor(0x244e929c);
      paint.setStrokeWidth(.8f);
      for (int i = 0; i < 5; i++)
        c.drawOval(42 - i * 34, 85 - i * 27, 918 + i * 34, 455 + i * 27, paint);
      paint.setColor(0x889dc4af);
      paint.setStyle(Paint.Style.FILL);
      c.drawCircle(631, 96.3f, 3, paint);
      c.drawCircle(329, 443.7f, 2.5f, paint);
    }
  }

  /** The mark and each circular landscape are paths, independent of screen density. */
  static class Glyph extends View {
    final int id;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path line = new Path();
    private final LinearGradient landscape;

    Glyph(Context c, int id) {
      super(c);
      this.id = id;
      landscape =
          id < 0
              ? null
              : new LinearGradient(10, 0, 88, 84, TINTS[id % 6], 0xff272941, Shader.TileMode.CLAMP);
    }

    void dot(Canvas c, float x, float y, float r, int color) {
      p.setColor(color);
      c.drawCircle(x, y, r, p);
    }

    void poly(Canvas c, int color, float... points) {
      line.reset();
      line.moveTo(points[0], points[1]);
      for (int i = 2; i < points.length; i += 2) line.lineTo(points[i], points[i + 1]);
      line.close();
      p.setColor(color);
      c.drawPath(line, p);
    }

    @Override
    protected void onDraw(Canvas c) {
      c.scale(getWidth() / 100f, getHeight() / 100f);
      if (id < 0) {
        line.reset();
        line.moveTo(69, 9);
        line.cubicTo(-17, -22, -17, 122, 69, 91);
        line.cubicTo(14, 89, 14, 11, 69, 9);
        line.close();
        p.setColor(LIME);
        c.drawPath(line, p);
        line.reset();
        line.moveTo(50, 27);
        line.quadTo(45, 24, 45, 31);
        line.lineTo(45, 69);
        line.quadTo(45, 76, 50, 73);
        line.lineTo(87, 53);
        line.quadTo(92, 50, 87, 47);
        line.close();
        c.drawPath(line, p);
        dot(c, 83, 17, 5, LIME);
        return;
      }
      int k = id % 6;
      line.reset();
      line.addCircle(50, 50, 48, Path.Direction.CW);
      c.clipPath(line);
      p.setShader(landscape);
      c.drawRect(0, 0, 100, 100, p);
      p.setShader(null);
      dot(c, 32 + k * 7, 34, 18, 0xffffebbe);
      if (k % 2 == 1) dot(c, 40 + k * 7, 27, 16, 0xff494563);
      for (int i = 0; i < 9; i++) dot(c, (i * 37 + 13) % 93, (i * 13 + 8) % 42, .9f, 0xd4fff5c7);
      int back = 0xff344556, front = 0xff152638;
      if (k % 3 == 0) {
        poly(c, back, 0, 72, 22, 39, 49, 65, 80, 33, 100, 58, 100, 100, 0, 100);
        poly(c, front, 0, 78, 52, 43, 91, 80, 100, 72, 100, 100, 0, 100);
        poly(c, 0xffffecd1, 37, 53, 52, 43, 65, 55, 54, 51, 50, 55, 46, 50);
      } else if (k % 3 == 1) {
        p.setColor(back);
        c.drawRect(0, 62, 100, 100, p);
        for (int i = 0; i < 6; i++) {
          p.setColor(0x88fff6bc);
          c.drawRect(31 + k * 7 - i * 2, 65 + i * 5, 36 + k * 7 + i * 2, 66 + i * 5, p);
        }
        poly(c, front, 15, 73, 52, 73, 45, 79, 21, 79);
        poly(c, PAPER, 35, 43, 35, 70, 17, 70);
        poly(c, front, 37, 49, 37, 70, 49, 70);
      } else {
        dot(c, 75, 96, 42, back);
        dot(c, 24, 105, 48, front);
        for (int i = 0; i < 5; i++) {
          int x = 16 + 16 * i, h = 32 + i * 11 % 24;
          poly(c, front, x, 87 - h, x - 13, 78, x + 13, 78);
          p.setColor(front);
          c.drawRect(x - 1, 74, x + 1, 90, p);
        }
      }
    }
  }
}
