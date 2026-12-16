package ru.university.lindenread;

import static org.junit.Assert.*;

import android.webkit.WebViewClient;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import ru.university.lindenread.reader.engine.ReaderWebView;
import ru.university.lindenread.reader.engine.ReaderWebViewController;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReadingMode;

@RunWith(AndroidJUnit4.class)
public class ReaderNavigationInstrumentedTest {
    @Test public void scrollAndPagedModesKeepReadingProgress() throws Exception {
        ReaderWebView[] view = new ReaderWebView[1];
        ReaderWebViewController[] controller = new ReaderWebViewController[1];
        List<String> paragraphs = new ArrayList<>();
        for (int i = 0; i < 180; i++) paragraphs.add("<p>Paragraph " + i + " with enough text to continue on the next page. "
                + "A long sentence keeps the reader layout measurable and allows both scrolling and pagination to be checked.</p>");
        CountDownLatch firstLoad = new CountDownLatch(1);
        try (ActivityScenario<ReaderTestActivity> scenario = ActivityScenario.launch(ReaderTestActivity.class)) {
        scenario.onActivity(activity -> {
            view[0] = new ReaderWebView(activity);
            activity.setContentView(view[0]);
            view[0].setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(android.webkit.WebView webView, String url) { controller[0].onPageFinished(); }
            });
            controller[0] = new ReaderWebViewController(view[0]);
            controller[0].setReadyListener(firstLoad::countDown);
            ReaderConfig config = new ReaderConfig();
            config.setReadingMode(ReadingMode.SCROLL);
            controller[0].setDocument(paragraphs, null, config);
        });
        assertTrue("scroll document should finish loading", firstLoad.await(5, TimeUnit.SECONDS));

        CountDownLatch pageLoad = new CountDownLatch(1);
        CountDownLatch finalLayout = new CountDownLatch(1);
        scenario.onActivity(activity -> {
            assertTrue("scroll mode range=" + view[0].getVerticalRange() + " content=" + view[0].getContentHeight() + " height=" + view[0].getHeight(), view[0].getVerticalRange() > view[0].getHeight());
            int scrollPages = controller[0].getPageCount();
            assertTrue("scroll should expose logical viewport pages", scrollPages > 1);
            controller[0].seekToPage(Math.min(3, scrollPages - 1));
            assertEquals("seekbar index in scroll mode is a logical page", Math.min(3, scrollPages - 1), controller[0].getCurrentPosition().getPageIndex());
            assertTrue("scroll locator preserves exact offset", controller[0].getCurrentPosition().getLocator().startsWith("scroll:"));
            controller[0].seekToPercent(42f);
            controller[0].setReadyListener(pageLoad::countDown);
            controller[0].setReadingMode(ReadingMode.PAGED);
        });
        assertTrue("paged document should finish loading", pageLoad.await(5, TimeUnit.SECONDS));
        scenario.onActivity(activity -> {
            float percent = controller[0].getCurrentPosition().getPercent();
            assertTrue("switching mode should keep approximate position: percent=" + percent + " pages=" + controller[0].getPageCount() + " range=" + view[0].getHorizontalRange() + " width=" + view[0].getWidth(), Math.abs(percent - 42f) < 12f);
            assertTrue("paged layout should expose multiple pages", controller[0].getPageCount() > 1);
            controller[0].seekToPage(2);
            assertEquals("paged seek selects requested logical page", 2, controller[0].getCurrentPosition().getPageIndex());
            int before = controller[0].getCurrentPosition().getPageIndex();
            controller[0].turnPage(1);
            assertEquals(before + 1, controller[0].getCurrentPosition().getPageIndex());
            controller[0].setReadyListener(finalLayout::countDown);
            controller[0].setReadingMode(ReadingMode.SCROLL);
            controller[0].setReadingMode(ReadingMode.PAGED);
        });
        assertTrue("rapid mode changes should complete with the latest layout", finalLayout.await(5, TimeUnit.SECONDS));
        }
    }
}
