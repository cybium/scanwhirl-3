package org.scanwhirl.app.gallery;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.scanwhirl.app.R;
import org.scanwhirl.app.ui.AppDialog;
import org.scanwhirl.app.ui.BottomBar;
import org.scanwhirl.app.ui.Buttons;
import org.scanwhirl.app.ui.Chip;
import org.scanwhirl.app.ui.FlowLayout;
import org.scanwhirl.app.ui.IconButton;
import org.scanwhirl.app.ui.IconSwitcher;
import org.scanwhirl.app.ui.ListCard;
import org.scanwhirl.app.ui.SearchField;
import org.scanwhirl.app.ui.Sheet;
import org.scanwhirl.app.ui.Snack;
import org.scanwhirl.app.ui.TextField;
import org.scanwhirl.app.ui.Theme;
import org.scanwhirl.app.ui.TopBar;
import org.scanwhirl.app.ui.Ui;
import org.scanwhirl.app.ui.theme.Tokens;

/** Debug-only gallery: every base component, in every state, on one scrolling screen. */
public class GalleryActivity extends Activity {

    private static final Runnable NOTHING = () -> {};
    private static final int GALLERY_SNACK_MILLIS = 60000;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Theme.init(this);

        ScrollView scroll = new ScrollView(this);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int side = Ui.px(this, Tokens.DP_INSET);
        column.setPaddingRelative(side, Ui.px(this, Tokens.DP_SPACE_2), side, Ui.px(this, Tokens.DP_SPACE_3));
        scroll.addView(column, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        header(column);
        textStyles(section(column, "Text styles"));
        buttons(section(column, "Buttons"));
        iconButtons(section(column, "Icon buttons"));
        chips(section(column, "Chips"));
        fields(section(column, "Fields"));
        cards(section(column, "List cards"));
        topBars(section(column, "Top bars"));
        bottomBar(section(column, "Bottom bar"));
        sheetsAndDialogs(section(column, "Sheets and dialogs"));
        launcherIcon(section(column, "Launcher icon"));

        Ui.screenRoot(this, scroll);
    }

    private void header(LinearLayout column) {
        LinearLayout row = row();
        row.addView(Ui.text(this, Ui.Role.TITLE, "Component gallery"),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        boolean dark = Theme.isDark();
        IconButton toggle = IconButton.soft(this,
                dark ? R.drawable.ic_sun : R.drawable.ic_moon,
                dark ? "Switch to light theme" : "Switch to dark theme",
                () -> {
                    Theme.setMode(GalleryActivity.this, dark ? Theme.Mode.LIGHT : Theme.Mode.DARK);
                    recreate();
                });
        row.addView(toggle);
        column.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private LinearLayout section(LinearLayout column, String title) {
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.px(this, Tokens.DP_SPACE_3);
        column.addView(s, lp);
        s.addView(Ui.text(this, Ui.Role.SHEET_TITLE, title), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return s;
    }

    private void textStyles(LinearLayout s) {
        addFull(s, Ui.text(this, Ui.Role.DISPLAY, "Display 24"));
        addFull(s, Ui.text(this, Ui.Role.TITLE, "Title 20"));
        addFull(s, Ui.text(this, Ui.Role.SHEET_TITLE, "Sheet title 18"));
        addFull(s, Ui.text(this, Ui.Role.BODY_STRONG, "Body strong 15"));
        addFull(s, Ui.text(this, Ui.Role.BODY, "Body 14"));
        addFull(s, Ui.text(this, Ui.Role.CAPTION, "Caption 12"));
        addFull(s, Ui.text(this, Ui.Role.MICRO, "Micro 11"));
    }

    private void buttons(LinearLayout s) {
        addFull(s, Buttons.primary(this, "Save", 0, NOTHING));
        addFull(s, Buttons.primary(this, "Done", R.drawable.ic_check, NOTHING));
        TextView off = Buttons.primary(this, "Save", 0, NOTHING);
        off.setEnabled(false);
        addFull(s, off);
        addFull(s, Buttons.secondary(this, "Share", 0, NOTHING));
        addFull(s, Buttons.secondary(this, "Share", R.drawable.ic_share, NOTHING));
        addFull(s, Buttons.text(this, "Keep editing", 0, NOTHING));
        addFull(s, Buttons.danger(this, "Delete", 0, NOTHING));

        LinearLayout pair = row();
        pair.addView(Buttons.secondary(this, "Save a copy", 0, NOTHING),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams shareLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        shareLp.setMarginStart(Ui.px(this, Tokens.DP_SPACE_1));
        pair.addView(Buttons.primary(this, "Share PDF", 0, NOTHING), shareLp);
        addFull(s, pair);
    }

    private void iconButtons(LinearLayout s) {
        LinearLayout first = row();
        addToRow(first, IconButton.plain(this, R.drawable.ic_back, "Back", NOTHING));
        addToRow(first, IconButton.plain(this, R.drawable.ic_search, "Search", NOTHING));
        addToRow(first, IconButton.plain(this, R.drawable.ic_more, "More actions", NOTHING));
        addToRow(first, IconButton.plain(this, R.drawable.ic_share, "Share", NOTHING));
        addFull(s, first);

        LinearLayout second = row();
        addToRow(second, IconButton.softText(this, "A/अ", "Change language", NOTHING));
        addToRow(second, IconButton.soft(this, R.drawable.ic_plus, "Add", NOTHING));
        addFull(s, second);
    }

    private void chips(LinearLayout s) {
        FlowLayout flow = new FlowLayout(this);
        Chip all = new Chip(this, "All", 5, NOTHING);
        all.setChipSelected(true);
        flow.addView(all);
        flow.addView(new Chip(this, "Study", 1, NOTHING));
        flow.addView(new Chip(this, "Receipts", 3, NOTHING));
        flow.addView(new Chip(this, "+ New folder", -1, NOTHING));
        addFull(s, flow);
    }

    private void fields(LinearLayout s) {
        addFull(s, new SearchField(this, "Search documents"));
        SearchField filled = new SearchField(this, "Search documents");
        filled.editText().setText("Physics");
        addFull(s, filled);
        TextField number = new TextField(this, "e.g. 500");
        number.setError("Enter a whole number from 1 to 150,000.");
        addFull(s, number);
    }

    private void cards(LinearLayout s) {
        addFull(s, card("Rent receipt - October",
                "1 page · 70 KB · 04/12/2026", false));
        addFull(s, card("Admission form 2026-27 for the entrance test, first attempt, signed copy",
                "3 pages · 1.1 MB · 03/12/2026", false));
        addFull(s, card("बिजली का बिल – नवंबर २०२६",
                "1 page · 82 KB · 02/12/2026", false));
        addFull(s, card("Physics notes - Chapter 4",
                "2 pages · 148 KB · 01/12/2026", true));
    }

    private ListCard card(String title, String meta, boolean selected) {
        ListCard card = new ListCard(this);
        card.bind(title, meta, null, NOTHING, NOTHING);
        if (selected) card.setCardSelected(true);
        return card;
    }

    private void topBars(LinearLayout s) {
        addFull(s, TopBar.library(this, R.drawable.ic_scan, "ScanWhirl",
                IconButton.softText(this, "A/अ", "Change language", NOTHING),
                IconButton.soft(this, R.drawable.ic_sun, "Switch theme", NOTHING)));
        addFull(s, TopBar.screen(this, "Compress PDF", NOTHING,
                IconButton.plain(this, R.drawable.ic_more, "More actions", NOTHING)));
        addFull(s, TopBar.screen(this,
                "Admission form 2026-27 for the entrance test, first attempt", NOTHING));
    }

    private void bottomBar(LinearLayout s) {
        BottomBar bar = new BottomBar(this);
        bar.setItems(
                new BottomBar.Item[]{
                        new BottomBar.Item(R.drawable.ic_folder, "Library", NOTHING)
                },
                new BottomBar.Item[]{
                        new BottomBar.Item(R.drawable.ic_grid, "Tools", NOTHING)
                },
                NOTHING);
        bar.select(0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.px(this, Tokens.DP_SPACE_1);
        lp.bottomMargin = Ui.px(this, Tokens.DP_SPACE_1);
        s.addView(bar, lp);
    }

    private void sheetsAndDialogs(LinearLayout s) {
        addFull(s, Buttons.secondary(this, "Show sheet", 0, () -> Sheet.show(this, "Document actions",
                sheetRows(
                        Sheet.row(this, R.drawable.ic_edit, "Rename", false, NOTHING),
                        Sheet.row(this, R.drawable.ic_share, "Share", false, NOTHING),
                        Sheet.row(this, R.drawable.ic_trash, "Move to Trash", false, NOTHING)))));
        addFull(s, Buttons.secondary(this, "Show list sheet", 0, () -> Sheet.show(this, "Sort by",
                sheetRows(
                        Sheet.row(this, 0, "Newest", true, NOTHING),
                        Sheet.row(this, 0, "Oldest", false, NOTHING),
                        Sheet.row(this, 0, "Name", false, NOTHING)))));
        addFull(s, Buttons.secondary(this, "Show dialog", 0, () -> AppDialog.show(this,
                "Discard changes?", "Your edits to this page have not been saved.",
                "Keep editing", "Discard", true, NOTHING)));
        addFull(s, Buttons.secondary(this, "Show snackbar", 0,
                () -> Snack.show(this, "Moved to Trash", "Undo", NOTHING, 0f, GALLERY_SNACK_MILLIS)));
    }

    private void launcherIcon(LinearLayout s) {
        addFull(s, Buttons.secondary(this, "Use Cyan icon", 0,
                () -> IconSwitcher.apply(this, false)));
        addFull(s, Buttons.secondary(this, "Use Gold icon", 0,
                () -> IconSwitcher.apply(this, true)));
    }

    private LinearLayout sheetRows(View... rows) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        for (View row : rows) {
            content.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        return content;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(android.view.Gravity.CENTER_VERTICAL);
        return r;
    }

    private void addFull(LinearLayout parent, View child) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.px(this, Tokens.DP_SPACE_1);
        parent.addView(child, lp);
    }

    private void addToRow(LinearLayout row, View child) {
        if (row.getChildCount() == 0) {
            row.addView(child);
            return;
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(Ui.px(this, Tokens.DP_SPACE_1));
        row.addView(child, lp);
    }
}
