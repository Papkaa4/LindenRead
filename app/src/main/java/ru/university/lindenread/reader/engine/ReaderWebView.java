package ru.university.lindenread.reader.engine;

import android.content.Context;
import android.util.AttributeSet;
import android.webkit.WebView;

/** WebView that exposes scroll metrics for reader position tracking. */
public class ReaderWebView extends WebView {
    public interface ScrollListener { void onScrollChanged(); }
    private ScrollListener scrollListener;

    public ReaderWebView(Context context) { super(context); }
    public ReaderWebView(Context context, AttributeSet attrs) { super(context, attrs); }
    public ReaderWebView(Context context, AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); }

    public void setScrollListener(ScrollListener listener) { scrollListener = listener; }
    public int getHorizontalRange() { return computeHorizontalScrollRange(); }
    public int getVerticalRange() { return computeVerticalScrollRange(); }
    public int getHorizontalOffset() { return computeHorizontalScrollOffset(); }
    public int getVerticalOffset() { return computeVerticalScrollOffset(); }

    @Override protected void onScrollChanged(int left, int top, int oldLeft, int oldTop) {
        super.onScrollChanged(left, top, oldLeft, oldTop);
        if (scrollListener != null) scrollListener.onScrollChanged();
    }
}
