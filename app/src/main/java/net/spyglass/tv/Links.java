package net.spyglass.tv;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Where a link in Spyglass leads on a TV. A page is never handed to a web browser. */
final class Links {
    enum Kind {
        /** A page of this Spyglass: stays in the window. */
        INSIDE,
        /** The Jellyfin TV app, on the title in `value` when the link names one. */
        JELLYFIN,
        /** A trailer: the YouTube TV app, `value` is the video id. */
        YOUTUBE,
        /** An intent: link, checked again before it is used. */
        INTENT,
        BLOCKED
    }

    static final class Link {
        final Kind kind;
        final String value;

        Link(Kind kind, String value) {
            this.kind = kind;
            this.value = value;
        }
    }

    // Jellyfin's web address of a title: .../web/#/details?id=<32 hex digits>
    private static final Pattern JELLYFIN_TITLE =
        Pattern.compile("^https?://[^#]*#[^#]*[?&]id=([0-9a-fA-F]{32})(?:&.*)?$");
    private static final Pattern YOUTUBE_VIDEO =
        Pattern.compile("^https://(?:www\\.)?youtube\\.com/watch\\?v=([A-Za-z0-9_-]{6,20})(?:&.*)?$");

    private Links() {}

    static Link of(String url, String server) {
        if (url.startsWith("intent:")) return new Link(Kind.INTENT, url);
        if (server.equals(ServerAddress.originOf(url))) return new Link(Kind.INSIDE, url);
        Matcher video = YOUTUBE_VIDEO.matcher(url);
        if (video.matches()) return new Link(Kind.YOUTUBE, video.group(1));
        Matcher title = JELLYFIN_TITLE.matcher(url);
        if (title.matches()) return new Link(Kind.JELLYFIN, dashed(title.group(1)));
        return new Link(Kind.BLOCKED, null);
    }

    /** The Jellyfin TV app only reads an id written 8-4-4-4-12. */
    static String dashed(String id) {
        return id.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5");
    }
}
