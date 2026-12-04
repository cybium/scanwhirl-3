package org.scanwhirl.gate.probe;

import android.app.Activity;
import android.graphics.Rect;
import android.text.Layout;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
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
        JSONArray overlaps = new JSONArray();
        int[] counters = new int[3]; // 0 = skipped without layout, 1 = views visited, 2 = items compared for overlap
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
            if (out.optJSONObject("display") == null) {
                out.put("display", display(root));
            }
            List<Item> items = new ArrayList<Item>();
            walk(root, density, texts, clickables, counters, items);
            findOverlaps(items, density, root, overlaps, counters);
        }
        out.put("windows", windows);
        out.put("window_count", shownRoots);
        out.put("font_scale", fontScale);
        out.put("density", density);
        out.put("views_visited", counters[1]);
        out.put("texts_without_layout", counters[0]);
        out.put("texts", texts);
        out.put("clickables", clickables);
        out.put("overlaps", overlaps);
        out.put("overlap_items", counters[2]);
        return out;
    }

    /** What the app really laid out for: the real display in pixels, density, and the width in dp. Compared by the gate against gate/config.json. */
    @SuppressWarnings("deprecation")
    private static JSONObject display(View root) throws JSONException {
        JSONObject d = new JSONObject();
        DisplayMetrics real = new DisplayMetrics();
        try {
            WindowManager wm = (WindowManager) root.getContext().getSystemService(android.content.Context.WINDOW_SERVICE);
            wm.getDefaultDisplay().getRealMetrics(real);
        } catch (Throwable t) {
            real = root.getResources().getDisplayMetrics();
        }
        android.content.res.Configuration c = root.getResources().getConfiguration();
        d.put("width_px", real.widthPixels);
        d.put("height_px", real.heightPixels);
        d.put("density_dpi", real.densityDpi);
        d.put("smallest_width_dp", c.smallestScreenWidthDp);
        d.put("sdk", android.os.Build.VERSION.SDK_INT);
        return d;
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

    private static void walk(View v, float density, JSONArray texts, JSONArray clickables, int[] counters, List<Item> items) throws JSONException {
        if (v.getVisibility() != View.VISIBLE) {
            return;
        }
        counters[1]++;
        if (isInteractive(v) && v.getWidth() > 0 && v.getHeight() > 0) {
            clickables.put(describeClickable(v, density));
            Item it = Item.clickable(v);
            if (it != null) {
                items.add(it);
            }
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
                    Item it = Item.text(tv);
                    if (it != null) {
                        items.add(it);
                    }
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i), density, texts, clickables, counters, items);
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
            CharSequence hint = ((TextView) v).getHint();  // the uiautomator dump shows the hint as the text of an empty field
            if (hint != null) o.put("hint", hint.toString().length() > 40 ? hint.toString().substring(0, 40) : hint.toString());
        }
        o.put("w_dp", Math.round(v.getWidth() / density * 10f) / 10f);
        o.put("h_dp", Math.round(v.getHeight() / density * 10f) / 10f);
        android.graphics.Rect r = new android.graphics.Rect();
        o.put("on_screen", v.getGlobalVisibleRect(r) && r.width() > 0 && r.height() > 0);
        View outer = clickableAncestor(v);
        o.put("nested", outer != null); // inside another clickable view: the outer one is the touch target, the inner one is a second focus stop for TalkBack
        if (outer != null) {
            o.put("outer_class", outer.getClass().getName());
            o.put("outer_w_dp", Math.round(outer.getWidth() / density * 10f) / 10f);
            o.put("outer_h_dp", Math.round(outer.getHeight() / density * 10f) / 10f);
        }
        return o;
    }

    static boolean isInteractive(View v) {
        return v.isEnabled() && (v.isClickable() || v.isLongClickable() || v instanceof EditText);
    }

    private static View clickableAncestor(View v) {
        android.view.ViewParent p = v.getParent();
        while (p instanceof View) {
            View a = (View) p;
            if (isInteractive(a)) {
                return a;
            }
            p = a.getParent();
        }
        return null;
    }

    private static boolean isAncestor(View maybeAncestor, View v) {
        android.view.ViewParent p = v.getParent();
        while (p instanceof View) {
            if (p == maybeAncestor) {
                return true;
            }
            p = ((View) p).getParent();
        }
        return false;
    }

    /** One thing that can be touched or read, with the part of it that is really on screen (window coordinates). */
    private static final class Item {
        View view;
        boolean touch;
        List<Rect> rects = new ArrayList<Rect>(); // a clickable has one box; a text has one box per line of text

        static Item clickable(View v) {
            Rect vis = new Rect();
            if (!v.getGlobalVisibleRect(vis) || vis.width() <= 0 || vis.height() <= 0) {
                return null;
            }
            Item it = new Item();
            it.view = v;
            it.touch = true;
            it.rects.add(vis);
            return it;
        }

        static Item text(TextView tv) {
            Rect vis = new Rect();
            Layout layout = tv.getLayout();
            if (layout == null || !tv.getGlobalVisibleRect(vis) || vis.width() <= 0 || vis.height() <= 0) {
                return null;
            }
            int[] loc = new int[2];
            tv.getLocationInWindow(loc);
            int availH = tv.getHeight() - tv.getCompoundPaddingTop() - tv.getCompoundPaddingBottom();
            int extra = availH - layout.getHeight();
            int vg = tv.getGravity() & Gravity.VERTICAL_GRAVITY_MASK;
            int voff = extra <= 0 ? 0 : vg == Gravity.BOTTOM ? extra : vg == Gravity.CENTER_VERTICAL ? extra / 2 : 0;
            Item it = new Item();
            it.view = tv;
            for (int i = 0; i < layout.getLineCount(); i++) {
                int l = loc[0] + tv.getCompoundPaddingLeft() - tv.getScrollX() + (int) Math.floor(layout.getLineLeft(i));
                int r = loc[0] + tv.getCompoundPaddingLeft() - tv.getScrollX() + (int) Math.ceil(layout.getLineRight(i));
                int t = loc[1] + tv.getCompoundPaddingTop() - tv.getScrollY() + voff + layout.getLineTop(i);
                int b = loc[1] + tv.getCompoundPaddingTop() - tv.getScrollY() + voff + layout.getLineBottom(i);
                Rect line = new Rect(l, t, r, b);
                if (line.intersect(vis) && line.width() > 0 && line.height() > 0) {
                    it.rects.add(line);
                }
            }
            return it.rects.isEmpty() ? null : it;
        }
    }

    /** Two touch targets, or text and another view that is not its parent, drawn on the same pixels. Neighbours that only touch are fine. */
    private static final int OVERLAP_MIN_PX = 4; // less than this in either direction is rounding, not a collision

    private static void findOverlaps(List<Item> items, float density, View root, JSONArray out, int[] counters) throws JSONException {
        counters[2] += items.size();
        int windowArea = Math.max(1, root.getWidth() * root.getHeight());
        for (int i = 0; i < items.size(); i++) {
            for (int j = i + 1; j < items.size(); j++) {
                Item a = items.get(i);
                Item b = items.get(j);
                if (a.view == b.view || isAncestor(a.view, b.view) || isAncestor(b.view, a.view)) {
                    continue; // a card and the things inside it are meant to share space
                }
                if (a.touch && coversMostOfWindow(a, windowArea) || b.touch && coversMostOfWindow(b, windowArea)) {
                    continue; // a full-window scrim is meant to lie over everything
                }
                if (inOverlay(a.view) != inOverlay(b.view)) {
                    continue; // a floating overlay (a snackbar, tagged "overlay") lies over the page by design; things INSIDE one overlay are still compared with each other
                }
                Rect hit = firstOverlap(a, b);
                if (hit == null || out.length() >= 60) {
                    continue;
                }
                JSONObject o = new JSONObject();
                String ka = a.touch ? "clickable" : "text";
                String kb = b.touch ? "clickable" : "text";
                o.put("kind", ka.compareTo(kb) <= 0 ? ka + "-" + kb : kb + "-" + ka); // always alphabetical: clickable-clickable, clickable-text, text-text
                o.put("a", label(a.view));
                o.put("b", label(b.view));
                o.put("w_px", hit.width());
                o.put("h_px", hit.height());
                o.put("w_dp", Math.round(hit.width() / density * 10f) / 10f);
                o.put("h_dp", Math.round(hit.height() / density * 10f) / 10f);
                out.put(o);
            }
        }
    }

    /** A view that is, or sits inside, a floating overlay: the app tags the overlay view with the tag "overlay". */
    private static boolean inOverlay(View v) {
        View cur = v;
        while (cur != null) {
            if ("overlay".equals(cur.getTag())) {
                return true;
            }
            android.view.ViewParent p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        return false;
    }

    private static boolean coversMostOfWindow(Item it, int windowArea) {
        Rect r = it.rects.get(0);
        return (long) r.width() * r.height() * 10L >= (long) windowArea * 6L;
    }

    private static Rect firstOverlap(Item a, Item b) {
        for (Rect ra : a.rects) {
            for (Rect rb : b.rects) {
                Rect x = new Rect(ra);
                if (x.intersect(rb) && x.width() >= OVERLAP_MIN_PX && x.height() >= OVERLAP_MIN_PX) {
                    return x;
                }
            }
        }
        return null;
    }

    private static String label(View v) {
        String s = "";
        if (v instanceof TextView && ((TextView) v).getText() != null) {
            s = ((TextView) v).getText().toString();
        }
        if (s.isEmpty() && v.getContentDescription() != null) {
            s = v.getContentDescription().toString();
        }
        if (s.isEmpty()) {
            s = "(" + v.getClass().getSimpleName() + ")";
        }
        return s.length() > 40 ? s.substring(0, 40) : s;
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
        // a word broken in the middle because its box is too narrow ("Librar" / "y"): the text is all there, but it reads as a bug
        CharSequence all = tv.getText();
        for (int i = 0; i < lines - 1; i++) {
            int end = layout.getLineEnd(i);
            if (end > 0 && end < all.length()) {
                char before = all.charAt(end - 1);
                char after = all.charAt(end);
                if (!Character.isWhitespace(before) && !Character.isWhitespace(after) && "-\u2010\u2011\u2012\u2013\u2014/".indexOf(before) < 0) {
                    kinds.put("word-split");
                    break;
                }
            }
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
