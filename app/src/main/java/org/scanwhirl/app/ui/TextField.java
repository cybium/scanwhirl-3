package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * A labelled input box with a rounded rectangle outline, plus an error line underneath.
 * The outline turns accent on focus and error while a message is shown.
 */
public final class TextField extends LinearLayout {

    private final LinearLayout box;
    private final EditText input;
    private final TextView errorView;
    private final Palette palette;
    private boolean failed;

    public TextField(Context c, CharSequence hint) {
        super(c);
        palette = Theme.palette();
        setOrientation(VERTICAL);

        box = new LinearLayout(c);
        box.setOrientation(HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setMinimumHeight(Ui.px(c, Tokens.DP_TARGET));
        int padX = Ui.px(c, Tokens.DP_SPACE_2);
        box.setPaddingRelative(padX, 0, padX, 0);
        box.setBackground(outline(false));
        addView(box, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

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
        lp.gravity = Gravity.CENTER_VERTICAL;
        box.addView(input, lp);

        errorView = Ui.text(c, Ui.Role.CAPTION, "");
        Ui.setError(errorView);
        errorView.setVisibility(GONE);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ep.topMargin = Ui.px(c, Tokens.DP_SPACE_1);
        addView(errorView, ep);

        input.setOnFocusChangeListener((v, hasFocus) -> box.setBackground(outline(hasFocus)));
    }

    public EditText editText() {
        return input;
    }

    /** Shows the CAPTION error line and paints the outline error; null or empty clears both. */
    public void setError(CharSequence message) {
        boolean show = message != null && message.length() > 0;
        failed = show;
        if (show) {
            errorView.setText(message);
            errorView.setVisibility(VISIBLE);
        } else {
            errorView.setText("");
            errorView.setVisibility(GONE);
        }
        box.setBackground(outline(input.hasFocus()));
    }

    private Drawable outline(boolean focused) {
        int stroke = failed ? palette.error : focused ? palette.accent : palette.fieldBorder;
        float strokeDp = focused ? Tokens.DP_FOCUS : Tokens.DP_HAIRLINE;
        return Ui.rounded(getContext(), palette.field, stroke, strokeDp, Tokens.DP_R2);
    }
}
