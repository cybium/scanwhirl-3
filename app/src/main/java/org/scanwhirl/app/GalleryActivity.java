package org.scanwhirl.app;

import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Layout;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import org.scanwhirl.app.ui.BottomNav;
import org.scanwhirl.app.ui.BottomSheet;
import org.scanwhirl.app.ui.Chip;
import org.scanwhirl.app.ui.ConfirmDialog;
import org.scanwhirl.app.ui.FlowLayout;
import org.scanwhirl.app.ui.HindiStrings;
import org.scanwhirl.app.ui.ListCard;
import org.scanwhirl.app.ui.PrimaryButton;
import org.scanwhirl.app.ui.SecondaryButton;
import org.scanwhirl.app.ui.Tokens;
import org.scanwhirl.app.ui.TopBar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Throw-away measurement screen for ADR-01 toolkit A (Java + programmatic views).
 * It is not part of the product; it exists so the lead can measure the toolkit.
 */
public class GalleryActivity extends ComponentActivity {

    private static final String TAG_CLIP = "SW_CLIP";
    private static final String TAG_TARGET = "SW_TARGET";

    private LinearLayout column;
    private Chip chipAll;
    private Chip chipStudy;
    private Chip chipReceipts;
    private BottomSheet sheet;
    private ConfirmDialog confirmDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setBackgroundDrawable(new ColorDrawable(Tokens.COLOR_BG));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Tokens.COLOR_BG);
        setContentView(root);

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightNavigationBars(false);

        root.addView(new TopBar(this, getString(R.string.gallery_title), v -> finish()),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(column, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        buildColumn();
        reportOnLayoutChange(root);
    }

    private void buildColumn() {
        int inset = Tokens.dpPx(this, Tokens.DP_S3);
        int gap = Tokens.dpPx(this, Tokens.DP_S3);
        column.setPadding(inset, inset, inset, Tokens.dpPx(this, Tokens.DP_S4));

        add(new PrimaryButton(this, getString(R.string.gallery_save), () -> {
        }), Tokens.dpPx(this, Tokens.DP_0));

        add(new SecondaryButton(this, getString(R.string.gallery_keep_editing), () -> {
        }), gap);

        PrimaryButton disabled = new PrimaryButton(this, getString(R.string.gallery_save), () -> {
        });
        disabled.setReason(getString(R.string.gallery_disabled_reason));
        disabled.setButtonEnabled(false);
        add(disabled, gap);

        FlowLayout chips = new FlowLayout(this, Tokens.dpPx(this, Tokens.DP_S2));
        chipAll = new Chip(this, getString(R.string.gallery_chip_all));
        chipStudy = new Chip(this, getString(R.string.gallery_chip_study));
        chipReceipts = new Chip(this, getString(R.string.gallery_chip_receipts));
        chipAll.setOnClickListener(v -> selectChip(chipAll));
        chipStudy.setOnClickListener(v -> selectChip(chipStudy));
        chipReceipts.setOnClickListener(v -> selectChip(chipReceipts));
        chipStudy.setChipSelected(true);
        chips.addView(chipAll, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        chips.addView(chipStudy, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        chips.addView(chipReceipts, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        add(chips, gap);

        String meta = cardMeta();
        String hindiName = HindiStrings.getString(this, R.string.gallery_card_hindi_name);
        add(new ListCard(this, getString(R.string.gallery_card_bill), meta,
                overflow(getString(R.string.gallery_card_bill))), gap);
        add(new ListCard(this, hindiName, meta, overflow(hindiName)), gap);
        add(new ListCard(this, getString(R.string.gallery_card_admission), meta,
                overflow(getString(R.string.gallery_card_admission))), gap);

        add(new SecondaryButton(this, getString(R.string.gallery_open_sheet), this::showSheet), gap);
        add(new SecondaryButton(this, getString(R.string.gallery_open_dialog), this::showDialog), gap);
        add(new BottomNav(this, () -> {
        }, () -> {
        }, () -> {
        }, () -> {
        }), gap);
    }

    private void add(View view, int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = topMargin;
        column.addView(view, params);
    }

    private void selectChip(Chip chosen) {
        chipAll.setChipSelected(chosen == chipAll);
        chipStudy.setChipSelected(chosen == chipStudy);
        chipReceipts.setChipSelected(chosen == chipReceipts);
    }

    private String cardMeta() {
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy", new Locale("en", "IN"));
        return getString(R.string.gallery_card_meta, 2, "158", format.format(new Date()));
    }

    private Runnable overflow(final String name) {
        return () -> Toast.makeText(this,
                getString(R.string.gallery_more_message, name), Toast.LENGTH_SHORT).show();
    }

    private void showSheet() {
        if (sheet != null && sheet.isShowing()) {
            return;
        }
        sheet = new BottomSheet(this,
                getString(R.string.gallery_sheet_title), () -> {
        }, () -> {
        }, () -> {
        });
        sheet.setOnShowListener(dialog -> {
            final View content = sheet.findViewById(android.R.id.content);
            if (content != null) {
                reportOnLayoutChange(content);
            }
        });
        sheet.show();
    }

    private void showDialog() {
        if (confirmDialog != null && confirmDialog.isShowing()) {
            return;
        }
        confirmDialog = new ConfirmDialog(this,
                getString(R.string.gallery_dialog_title),
                getString(R.string.gallery_dialog_body), () -> {
        });
        confirmDialog.setOnShowListener(shown -> {
            final View content = confirmDialog.findViewById(android.R.id.content);
            if (content != null) {
                reportOnLayoutChange(content);
            }
        });
        confirmDialog.show();
    }

    private void reportOnLayoutChange(final View view) {
        view.getViewTreeObserver().addOnGlobalLayoutListener(() -> report(view));
    }

    private static final class Report {
        int texts;
        int clipped;
        int targets;
        int small;
    }

    private void report(View view) {
        Report report = new Report();
        inspect(view, report);
        Log.i(TAG_CLIP, "total=" + report.texts + " clipped=" + report.clipped);
        Log.i(TAG_TARGET, "total=" + report.targets + " small=" + report.small);
    }

    private void inspect(View view, Report report) {
        if (view.getVisibility() != View.VISIBLE) {
            return;
        }
        if (view instanceof TextView) {
            report.texts++;
            if (isClipped((TextView) view)) {
                report.clipped++;
            }
        }
        if (view.isClickable() && view.isEnabled()) {
            report.targets++;
            int touch = Tokens.dpPx(this, Tokens.DP_TOUCH);
            if (view.getMeasuredWidth() < touch || view.getMeasuredHeight() < touch) {
                report.small++;
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                inspect(group.getChildAt(index), report);
            }
        }
    }

    /** Toolkit A rule: a text is clipped when the layout does not fit inside its box. */
    private boolean isClipped(TextView view) {
        Layout layout = view.getLayout();
        if (layout == null) {
            return false;
        }
        int contentWidth = view.getWidth() - view.getPaddingLeft() - view.getPaddingRight();
        int contentHeight = view.getHeight() - view.getPaddingTop() - view.getPaddingBottom();
        if (layout.getHeight() > contentHeight) {
            return true;
        }
        for (int line = 0; line < layout.getLineCount(); line++) {
            if (layout.getEllipsisCount(line) > 0) {
                return true;
            }
            if (layout.getLineWidth(line) > contentWidth) {
                return true;
            }
        }
        return false;
    }
}
