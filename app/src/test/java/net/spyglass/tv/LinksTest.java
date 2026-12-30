package net.spyglass.tv;

import static org.junit.Assert.assertEquals;

import net.spyglass.tv.Links.Kind;
import org.junit.Test;

public class LinksTest {
    private static final String SERVER = "https://spyglass.example.com";

    private static void check(String url, Kind kind, String value) {
        Links.Link link = Links.of(url, SERVER);
        assertEquals(url, kind, link.kind);
        assertEquals(url, value, link.value);
    }

    @Test
    public void spyglassPagesStayInside() {
        check(SERVER + "/?tv=1", Kind.INSIDE, SERVER + "/?tv=1");
        check(SERVER + "/#/spyglass/movie/101", Kind.INSIDE, SERVER + "/#/spyglass/movie/101");
    }

    @Test
    public void anotherSiteNeverOpensInTheWindow() {
        check("https://example.com/", Kind.BLOCKED, null);
        check("http://spyglass.example.com/", Kind.BLOCKED, null); // the same name without encryption
        check("https://spyglass.example.com:8443/", Kind.BLOCKED, null); // another server on that machine
        check("https://spyglass.example.com.example.net/", Kind.BLOCKED, null);
        check("https://spyglass.example.com@example.net/", Kind.BLOCKED, null);
        check("file:///sdcard/x", Kind.BLOCKED, null);
        check("javascript:alert(1)", Kind.BLOCKED, null);
        check("market://details?id=x", Kind.BLOCKED, null);
    }

    @Test
    public void aJellyfinWebLinkOpensTheTitleInTheJellyfinApp() {
        check("https://jellyfin.example.com/web/#/details?id=0123456789abcdef0123456789abcdef&serverId=x",
            Kind.JELLYFIN, "01234567-89ab-cdef-0123-456789abcdef");
    }

    @Test
    public void aTrailerOpensInTheYouTubeApp() {
        check("https://www.youtube.com/watch?v=abcDEF_12-3", Kind.YOUTUBE, "abcDEF_12-3");
        check("https://www.youtube.com/redirect?q=x", Kind.BLOCKED, null);
    }

    @Test
    public void intentLinksAreMarkedForTheirOwnCheck() {
        check("intent://#Intent;package=org.jellyfin.androidtv;end", Kind.INTENT,
            "intent://#Intent;package=org.jellyfin.androidtv;end");
    }
}
