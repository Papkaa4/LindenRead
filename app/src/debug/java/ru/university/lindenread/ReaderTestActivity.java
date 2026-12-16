package ru.university.lindenread;

import android.app.Activity;
import android.os.Bundle;
import android.widget.FrameLayout;

/** Debug-only activity used to exercise the WebView reader controller on device. */
public class ReaderTestActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(new FrameLayout(this));
    }
}
