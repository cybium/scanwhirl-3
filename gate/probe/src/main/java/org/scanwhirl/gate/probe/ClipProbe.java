package org.scanwhirl.gate.probe;

import android.app.Activity;
import android.text.Layout;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * LEAD-OWNED probe. Lives in gate/probe, outside every path the builder may edit. CI injects it into debug builds only.
 * It walks the real view tree of every window it can see and records, for each visible text view:
 *   - the layout against the view's own box (taller / wider / ellipsized / cut by a line limit),
 *   - the view's box against every non-scrolling ancestor (a parent that cuts it) and against the window,
 *   - its text size in sp (at font scale 1.0, px / density).
 * It never decides pass or fail: gate/probe_check.py reads the JSON and decides.
 */
final class ClipProbe {
    private static final String[] SCROLLERS = {"ScrollView", "HorizontalScrollView", "NestedScrollView", "AbsListView",
            "ListView", "GridView", "RecyclerView", "ViewPager", "ViewPager2"};

    private ClipProbe() {}

    static JSONObject scan(Activity resumed) throws JSONException {
        JSONObject out = new JSONObject();
        List<View> roots = new ArrayList<View>();
        String windows = "activity-only";
        List<View> all = allWindowRoots();
        if (all != null) {
            roots.addAll(all);
            windows = "all-windows";
        } else if (resumed != null) {
            roots.add(resumed.getWindow().getDecorView());
        }
        JSONArray texts = new JSONArray();
        JSONArray clickables = new JSONArray();
        int[] counters = new int[2]; // 0 = skipped without layout, 1 = views visited
        float fontScale = 1.0f;
        float density = 1.0f;
        int shownRoots = 0;
        for (View root : roots) {
            if (root == null || !root.isShown()) {
                continue;
            }
            shownRoots++;
            DisplayMetrics dm = root.getResources().getDisplayMetrics();
            density = dm.density;
            fontScale = root.getResources().getConfiguration().fontScale;
            walk(root, density, texts, clickables, counters);
        }
        out.put("windows", windows);
        out.put("window_count", shownRoots);
        out.put("font_scale", fontScale);
        out.put("density", density);
        out.put("views_visited", counters[1]);
        out.put("texts_without_layout", counters[0]);
        out.put("texts", texts);
        out.put("clickables", clickables);
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<View> allWindowRoots() {
        try {
            Class<?> c = Class.forName("android.view.WindowManagerGlobal");
            Object g = c.getMethod("getInstance").invoke(null);
            Field f = c.getDeclaredField("mViews");
            f.setAccessible(true);
            Object v = f.get(g);
            if (v instanceof List) {
                return new ArrayList<View>((List<View>) v);
            }
        } catch (Throwable ignored) {
            // hidden API blocked: the caller falls back to the resumed activity only and says so in the output
        }
        return null;
    }

    private static void walk(View v, float density, JSONArray texts, JSONArray clickables, int[] counters) throws JSONException {
        if (v.getVisibility() != View.VISIBLE) {
            return;
        }
        counters[1]++;
        if (v.isClickable() && v.isEnabled() && v.getWidth() > 0 && v.getHeight() > 0) {
            clickables.put(describeClickable(v, density));
        }
        if (v instanceof TextView && !(v instanceof EditText)) {
            TextView tv = (TextView) v;
            CharSequence cs = tv.getText();
            if (cs != null && cs.length() > 0) {
                if (tv.getWidth() <= 0 || tv.getHeight() <= 0) {
                    texts.put(collapsed(tv, density)); // text with a zero-size box is invisible: report it, never skip it
                } else if (tv.getLayout() == null) {
                    counters[0]++;
                } else {
                    texts.put(describe(tv, density));
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i), density, texts, clickables, counters);
            }
        }
    }

    /** Information only (the uiautomator dump is the measure for 48 dp): every enabled clickable view in the tree, on screen or not. */
    private static JSONObject describeClickable(View v, float density) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("class", v.getClass().getName());
        o.put("id", idName(v));
        CharSequence d = v.getContentDescription();
        o.put("desc", d == null ? "" : d.toString());
        if (v instanceof TextView && ((TextView) v).getText() != null) {
            String s = ((TextView) v).getText().toString();
            o.put("text", s.length() > 40 ? s.substring(0, 40) : s);
        }
        o.put("w_dp", Math.round(v.getWidth() / density * 10f) / 10f);
        o.put("h_dp", Math.round(v.getHeight() / density * 10f) / 10f);
        android.graphics.Rect r = new android.graphics.Rect();
        o.put("on_screen", v.getGlobalVisibleRect(r) && r.width() > 0 && r.height() > 0);
        return o;
    }

    private static JSONObject collapsed(TextView tv, float density) throws JSONException {
        JSONObject o = new JSONObject();
        String text = tv.getText().toString();
        o.put("text", text.length() > 60 ? text.substring(0, 60) : text);
        o.put("class", tv.getClass().getName());
        o.put("id", idName(tv));
        o.put("size_sp", Math.round(tv.getTextSize() / density * 100f) / 100f);
        o.put("x", 0);
        o.put("y", 0);
        o.put("w", tv.getWidth());
        o.put("h", tv.getHeight());
        JSONArray kinds = new JSONArray();
        kinds.put("collapsed-to-zero");
        o.put("clip_kinds", kinds);
        return o;
    }

    private static JSONObject describe(TextView tv, float density) throws JSONException {
        Layout layout = tv.getLayout();
        JSONObject o = new JSONObject();
        String text = tv.getText().toString();
        o.put("text", text.length() > 60 ? text.substring(0, 60) : text);
        o.put("class", tv.getClass().getName());
        o.put("id", idName(tv));
        o.put("size_sp", Math.round(tv.getTextSize() / density * 100f) / 100f);
        int[] loc = new int[2];
        tv.getLocationOnScreen(loc);
        o.put("x", loc[0]);
        o.put("y", loc[1]);
        o.put("w", tv.getWidth());
        o.put("h", tv.getHeight());
        JSONArray kinds = new JSONArray();

        int lines = layout.getLineCount();
        boolean ellipsized = false;
        for (int i = 0; i < lines; i++) {
            if (layout.getEllipsisCount(i) > 0) {
                ellipsized = true;
            }
        }
        if (ellipsized) {
            kinds.put("ellipsized");
        }
        if (lines > 0 && layout.getLineEnd(lines - 1) < tv.getText().toString().trim().length()) {
            kinds.put("cut-by-line-limit");
        }
        int availH = tv.getHeight() - tv.getCompoundPaddingTop() - tv.getCompoundPaddingBottom();
        if (layout.getHeight() > availH + 1) {
            kinds.put("taller-than-box");
        }
        int availW = tv.getWidth() - tv.getCompoundPaddingLeft() - tv.getCompoundPaddingRight();
        for (int i = 0; i < lines; i++) {
            if (layout.getLineMax(i) > availW + 1) { // getLineMax ignores trailing spaces; getLineWidth counts them and gave false alarms
                kinds.put("wider-than-box");
                break;
            }
        }
        String cut = cutByAncestor(tv);
        if (cut != null) {
            kinds.put(cut);
        }
        // numbers behind the decision, so a finding (or a false alarm) can be explained from the JSON alone
        float maxWidth = 0f;
        float maxMax = 0f;
        for (int i = 0; i < lines; i++) {
            maxWidth = Math.max(maxWidth, layout.getLineWidth(i));
            maxMax = Math.max(maxMax, layout.getLineMax(i));
        }
        o.put("avail_w", availW);
        o.put("avail_h", availH);
        o.put("layout_h", layout.getHeight());
        o.put("lines", lines);
        o.put("max_line_width", Math.round(maxWidth * 10f) / 10f);
        o.put("max_line_max", Math.round(maxMax * 10f) / 10f);
        o.put("clip_kinds", kinds);
        return o;
    }

    /** Box of the text view in each ancestor's coordinates, up to the first scrolling ancestor. */
    private static String cutByAncestor(View tv) {
        int left = 0;
        int top = 0;
        int right = tv.getWidth();
        int bottom = tv.getHeight();
        View cur = tv;
        while (cur.getParent() instanceof View) {
            View p = (View) cur.getParent();
            int dx = cur.getLeft() + Math.round(cur.getTranslationX()) - p.getScrollX();
            int dy = cur.getTop() + Math.round(cur.getTranslationY()) - p.getScrollY();
            left += dx;
            right += dx;
            top += dy;
            bottom += dy;
            if (isScroller(p)) {
                return null; // scrolling content may legitimately extend past its viewport
            }
            if (p instanceof ViewGroup && ((ViewGroup) p).getClipChildren()) {
                int pw = p.getWidth();
                int ph = p.getHeight();
                if (left < -1 || top < -1 || right > pw + 1 || bottom > ph + 1) {
                    String name = p.getClass().getSimpleName();
                    boolean isRoot = !(p.getParent() instanceof View);
                    return (isRoot ? "off-window:" : "cut-by-parent:") + name;
                }
            }
            cur = p;
        }
        return null;
    }

    private static boolean isScroller(View v) {
        Class<?> c = v.getClass();
        while (c != null && c != Object.class) {
            String n = c.getSimpleName();
            for (String s : SCROLLERS) {
                if (n.equals(s)) {
                    return true;
                }
            }
            c = c.getSuperclass();
        }
        return false;
    }

    private static String idName(View v) {
        if (v.getId() == View.NO_ID) {
            return "";
        }
        try {
            return v.getResources().getResourceEntryName(v.getId());
        } catch (Exception e) {
            return "";
        }
    }
}
