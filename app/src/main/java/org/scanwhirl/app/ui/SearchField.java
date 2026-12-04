package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.scanwhirl.app.R;
import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/** The pill search input: leading search icon, then the field. The outline turns accent on focus. */
public final class SearchField extends LinearLayout {

    private final EditText input;
    private final Palette palette;

    public SearchField(Context c, CharSequence hint) {
        super(c);
        palette = Theme.palette();
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(Ui.px(c, Tokens.DP_TARGET));
        int padX = Ui.px(c, Tokens.DP_SPACE_2);
        setPaddingRelative(padX, 0, padX, 0);
        setBackground(outline(false));

        addView(Ui.icon(c, R.drawable.ic_search, palette.muted), iconParams(c));

        input = new EditText(c);
        input.setBackground(null);
        input.setHint(hint);
        input.setHintTextColor(palette.muted);
        input.setTextColor(palette.ink);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.SP_BODY);
        input.setTypeface(Typeface.create(Tokens.FONT_REGULAR, Typeface.NORMAL));
        input.setIncludeFontPadding(false);
        input.setMinHeight(Ui.px(c, Tokens.DP_TARGET));
        input.setMinimumHeight(Ui.px(c, Tokens.DP_TARGET));
        input.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        input.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        lp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_1_5));
        lp.gravity = Gravity.CENTER_VERTICAL;
        addView(input, lp);

        input.setOnFocusChangeListener((v, hasFocus) -> setBackground(outline(hasFocus)));
    }

    public EditText editText() {
        return input;
    }

    private Drawable outline(boolean focused) {
        return Ui.rounded(getContext(), palette.field,
                focused ? palette.accent : palette.fieldBorder,
                focused ? Tokens.DP_FOCUS : Tokens.DP_HAIRLINE,
                Tokens.DP_R_FULL);
    }

    private static LinearLayout.LayoutParams iconParams(Context c) {
        int size = Ui.px(c, Tokens.DP_ICON);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.gravity = Gravity.CENTER_VERTICAL;
        return lp;
    }
}
