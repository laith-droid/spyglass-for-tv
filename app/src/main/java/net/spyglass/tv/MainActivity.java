package net.spyglass.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import android.widget.Toast;
import java.net.URISyntaxException;

/** A full-screen window onto Spyglass for Fire TV, Android TV and Google TV. The screens are the web app's TV mode. */
public class MainActivity extends Activity {
    static final String JELLYFIN = "org.jellyfin.androidtv";
    private static final String JELLYFIN_START = "org.jellyfin.androidtv.ui.startup.StartupActivity";
    private static final String[] YOUTUBE = {"com.google.android.youtube.tv", "com.amazon.firetv.youtube"};

    // Newer web views ignore window.close() from a page, so the page's Close button asks for this address instead.
    private static final String CLOSE = "spyglass-tv:close";
    private static final String CLOSE_BY_APP = "window.close = function () { location.href = '" + CLOSE + "'; };";

    private WebView web;
    private View offline;
    private String server;
    private boolean failed;
    private boolean resumed;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        server = Server.get(this);
        if (server == null) {
            // Back to the same address screen, with what was typed, when the app was left halfway.
            startActivity(new Intent(this, AddressActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
            return;
        }
        setContentView(R.layout.main);
        web = findViewById(R.id.web);
        offline = findViewById(R.id.offline);
        ((TextView) findViewById(R.id.offline_text)).setText(
            getString(R.string.offline_text, ServerAddress.label(server)));
        findViewById(R.id.retry).setOnClickListener(view -> open());
        findViewById(R.id.change).setOnClickListener(view -> changeServer());

        web.setBackgroundColor(getColor(R.color.abyss));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        // The TV's own user agent stays: Spyglass knows a Fire TV by it. The app's name is added.
        settings.setUserAgentString(settings.getUserAgentString() + " SpyglassTV/" + BuildConfig.VERSION_NAME);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        web.setWebViewClient(new Pages());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onCloseWindow(WebView view) { finish(); } // where the web view still allows it
        });
        web.requestFocus(View.FOCUS_DOWN);
        if (state == null || web.restoreState(state) == null) open();
    }

    private void open() {
        failed = false;
        offline.setVisibility(View.GONE);
        web.setVisibility(View.VISIBLE);
        web.requestFocus(View.FOCUS_DOWN);
        web.loadUrl(Server.page(server));
    }

    private void showOffline() {
        failed = true;
        web.setVisibility(View.INVISIBLE);
        offline.setVisibility(View.VISIBLE);
        findViewById(R.id.retry).requestFocus();
    }

    private void changeServer() {
        startActivity(new Intent(this, AddressActivity.class));
    }

    private final class Pages extends WebViewClient {
        @Override
        public void onPageFinished(WebView view, String url) {
            view.evaluateJavascript(CLOSE_BY_APP, null);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (CLOSE.equals(request.getUrl().toString())) { // "Close Spyglass?", Close
                finish();
                return true;
            }
            Links.Link link = Links.of(request.getUrl().toString(), server);
            switch (link.kind) {
                case INSIDE: return false;
                case INTENT: openIntent(link.value); return true;
                case JELLYFIN: openJellyfin(link.value); return true;
                case YOUTUBE: openTrailer(link.value); return true;
                default: say(R.string.no_link); return true;
            }
        }

        @Override
        public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            handler.cancel(); // never past a bad certificate
            showOffline();
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame()) showOffline();
        }

        @Override
        public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
            // A proxy answers for a Spyglass that is down.
            if (request.isForMainFrame() && response.getStatusCode() >= 500) showOffline();
        }

        @Override
        public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            // A TV short of memory stops the page's process. Without this the whole app would crash.
            ((ViewGroup) view.getParent()).removeView(view);
            view.destroy();
            web = null;
            // Behind another app (a film is playing in Jellyfin) it waits until the person comes back.
            if (resumed) recreate();
            return true;
        }
    }

    /** Only the Jellyfin TV app is ever opened by an intent link. Its component and ItemId extra open the title. */
    private void openIntent(String url) {
        try {
            Intent intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
            String named = intent.getPackage();
            if (intent.getComponent() != null) {
                if (named != null && !named.equals(intent.getComponent().getPackageName())) return;
                named = intent.getComponent().getPackageName();
            }
            if (!JELLYFIN.equals(named)) return;
            intent.setSelector(null);
            // No access to anything of this app goes along.
            intent.removeFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
            start(intent, R.string.no_jellyfin);
        } catch (URISyntaxException e) {
            say(R.string.no_link);
        }
    }

    private void openJellyfin(String title) {
        start(new Intent(Intent.ACTION_MAIN).setClassName(JELLYFIN, JELLYFIN_START).putExtra("ItemId", title),
            R.string.no_jellyfin);
    }

    private void openTrailer(String video) {
        Uri link = Uri.parse("https://www.youtube.com/watch?v=" + video);
        for (String app : YOUTUBE) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, link).setPackage(app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            } catch (ActivityNotFoundException | SecurityException e) {
                // Try the other one.
            }
        }
        say(R.string.no_youtube);
    }

    private void start(Intent intent, int missing) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException e) {
            say(missing);
        }
    }

    private void say(int text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    // Holding Back (or the Menu button, where the remote has one) opens the app's own menu.
    @Override
    public boolean onKeyLongPress(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_BACK) {
            showMenu();
            return true;
        }
        return super.onKeyLongPress(code, event);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_MENU) {
            // Kept from the page, which would otherwise act on Back before it is known to be held.
            return event.dispatch(this, getWindow().getDecorView().getKeyDispatcherState(), this);
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_BACK) {
            event.startTracking();
            return true;
        }
        return super.onKeyDown(code, event);
    }

    @Override
    public boolean onKeyUp(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_MENU) {
            showMenu();
            return true;
        }
        if (code == KeyEvent.KEYCODE_BACK) {
            if (event.isTracking() && !event.isCanceled()) back();
            return true;
        }
        return super.onKeyUp(code, event);
    }

    private void showMenu() {
        String[] items = {getString(R.string.reload), getString(R.string.change_server), getString(R.string.close)};
        new AlertDialog.Builder(this, R.style.Dialog)
            .setTitle(ServerAddress.label(server))
            .setItems(items, (dialog, which) -> {
                if (which == 0) open();
                else if (which == 1) changeServer();
                else finish();
            })
            .show();
    }

    /** Spyglass goes one level up; only when it has nothing left does the app close. */
    private void back() {
        if (failed || web == null) {
            finish();
            return;
        }
        web.evaluateJavascript(
            "(function(){try{return window.spyglassBack?!!window.spyglassBack():null;}catch(e){return null;}})()",
            handled -> {
                if ("true".equals(handled)) return;
                // null: the page is not Spyglass's own (yet), so the window's history decides.
                if ("null".equals(handled) && web != null && web.canGoBack()) web.goBack();
                else finish();
            });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null && !failed) web.saveState(out);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (server != null && web == null) recreate();
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
