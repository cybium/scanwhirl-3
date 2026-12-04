package org.fx;

class Screen {
    void one(android.content.Context c) { new AlertDialog.Builder(c).setTitle("x").show(); }
    void two(android.content.Context c) { new ProgressDialog(c).show(); }
    void notADialog() { showDialogLater(); dialogTheme(); } // a method name that merely contains the word
}