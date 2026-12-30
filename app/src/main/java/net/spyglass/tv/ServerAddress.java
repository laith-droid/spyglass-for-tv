package net.spyglass.tv;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Spyglass address a person types on their TV. Every owner runs their own Spyglass, so a public build
 * knows no address. Checked against testdata/server-addresses.tsv.
 */
final class ServerAddress {
    enum Problem {
        EMPTY("Enter your Spyglass address."),
        NOT_AN_ADDRESS("That isn't a web address. It looks like spyglass.example.com."),
        /** Plain http to somewhere outside the home would send the password in the clear. */
        NEEDS_HTTPS("Use the https:// address. Plain http only works for a server in your home.");

        final String message;

        Problem(String message) { this.message = message; }
    }

    static final class Invalid extends Exception {
        final Problem problem;

        Invalid(Problem problem) {
            super(problem.message);
            this.problem = problem;
        }
    }

    private static final Pattern PARTS =
        Pattern.compile("^(?:(https?)://)?([^\\s/?#@:]+)(?::(\\d{1,5}))?(?:[/?#]\\S*)?$");
    private static final Pattern LABEL = Pattern.compile("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?");

    private ServerAddress() {}

    /**
     * The addresses to try, best first, without a slash at the end. With no scheme, https comes first and
     * http only for a server at home. Path, query and fragment are dropped: Spyglass lives at the root.
     */
    static List<String> candidates(String typed) throws Invalid {
        String text = typed == null ? "" : typed.trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) throw new Invalid(Problem.EMPTY);
        Matcher parts = PARTS.matcher(text);
        if (!parts.matches() || !isPlainHost(parts.group(2))) throw new Invalid(Problem.NOT_AN_ADDRESS);
        String scheme = parts.group(1);
        String host = parts.group(2);
        int port = parts.group(3) == null ? -1 : Integer.parseInt(parts.group(3));
        if (port == 0 || port > 65535) throw new Invalid(Problem.NOT_AN_ADDRESS);

        List<String> out = new ArrayList<>();
        if ("http".equals(scheme)) {
            if (!isAtHome(host)) throw new Invalid(Problem.NEEDS_HTTPS);
        } else {
            out.add(origin("https", host, port));
        }
        if (!"https".equals(scheme) && isAtHome(host)) out.add(origin("http", host, port));
        return out;
    }

    private static String origin(String scheme, String host, int port) {
        int usual = scheme.equals("https") ? 443 : 80;
        return scheme + "://" + host + (port == -1 || port == usual ? "" : ":" + port);
    }

    private static boolean isPlainHost(String host) {
        if (host.length() > 253) return false;
        for (String label : host.split("\\.", -1)) {
            if (!LABEL.matcher(label).matches()) return false;
        }
        // All digits and dots must be a real IPv4 address.
        return !host.matches("[0-9.]+") || octets(host) != null;
    }

    private static int[] octets(String host) {
        String[] parts = host.split("\\.", -1);
        if (parts.length != 4) return null;
        int[] out = new int[4];
        for (int i = 0; i < 4; i++) {
            if (!parts[i].matches("\\d{1,3}")) return null;
            out[i] = Integer.parseInt(parts[i]);
            if (out[i] > 255) return null;
        }
        return out;
    }

    /** A name without a dot, a .local name, or one of the three private IPv4 ranges (RFC 1918). */
    static boolean isAtHome(String host) {
        int[] ip = octets(host);
        if (ip != null) {
            return ip[0] == 10 || (ip[0] == 172 && ip[1] >= 16 && ip[1] <= 31) || (ip[0] == 192 && ip[1] == 168);
        }
        return !host.contains(".") || host.endsWith(".local");
    }

    /** How the address reads on screen: without https://, because that is the normal case. */
    static String label(String origin) {
        return origin.startsWith("https://") ? origin.substring("https://".length()) : origin;
    }

    /** Scheme, host and port of any http(s) address, or null for anything else. */
    static String originOf(String url) {
        Matcher parts = PARTS.matcher(url.trim().toLowerCase(Locale.ROOT));
        if (!parts.matches() || parts.group(1) == null) return null;
        return origin(parts.group(1), parts.group(2), parts.group(3) == null ? -1 : Integer.parseInt(parts.group(3)));
    }
}
