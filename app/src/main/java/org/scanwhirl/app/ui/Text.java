package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.widget.TextView;

/** A text view whose size always comes from an SP token. */
public class Text extends TextView {

    public enum Weight {
        REGULAR,
        MEDIUM,
        SEMIBOLD
    }

    public Text(Context context, CharSequence text, float typeSize, int color, Weight weight) {
        super(context);
        setText(text);
        setTextColor(color);
        setTypeface(typeface(weight));
        Tokens.applyTextSize(this, typeSize);
    }

    public static Typeface typeface(Weight weight) {
        switch (weight) {
            case MEDIUM:
                return Typeface.create("sans-serif-medium", Typeface.NORMAL);
            case SEMIBOLD:
                return Typeface.create("sans-serif-medium", Typeface.BOLD);
            default:
                return Typeface.create("sans-serif", Typeface.NORMAL);
        }
    }
}
