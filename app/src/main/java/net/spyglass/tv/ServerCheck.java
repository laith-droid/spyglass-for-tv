package net.spyglass.tv;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

/** Finds the Spyglass behind a typed address by asking for /api/health. Runs off the main thread. */
final class ServerCheck {
    static final String UNREACHABLE = "Can't reach that address. Check it, and check that this TV is online.";
    static final String NOT_SPYGLASS = "There is no Spyglass at that address. Check it for typing mistakes.";

    /** Either `server` or `error` is set. */
    static final class Result {
        final String server;
        final String error;

        private Result(String server, String error) {
            this.server = server;
            this.error = error;
        }
    }

    // {"ok":true,"app":"Spyglass: ..."}
    private static final Pattern SPYGLASS = Pattern.compile("\"app\"\\s*:\\s*\"Spyglass");
    private static final int TIMEOUT_MS = 10_000;
    private static final int LARGEST_ANSWER = 64 * 1024;

    private ServerCheck() {}

    static Result find(String typed) {
        List<String> tries;
        try {
            tries = ServerAddress.candidates(typed);
        } catch (ServerAddress.Invalid e) {
            return new Result(null, e.problem.message);
        }
        String error = UNREACHABLE;
        for (String server : tries) {
            try {
                String found = ask(server);
                if (found != null) return new Result(found, null);
                error = NOT_SPYGLASS;
            } catch (IOException e) {
                // Try the next address; "not a Spyglass" says more than "nothing there".
            }
        }
        return new Result(null, error);
    }

    /** The address Spyglass answered at (https after a redirect to it), or null for another site. */
    private static String ask(String server) throws IOException {
        HttpURLConnection http = (HttpURLConnection) new URL(server + "/api/health").openConnection();
        try {
            http.setConnectTimeout(TIMEOUT_MS);
            http.setReadTimeout(TIMEOUT_MS);
            http.setRequestProperty("Accept", "application/json");
            http.setInstanceFollowRedirects(false); // Java never follows http to https by itself
            int status = http.getResponseCode();
            if (status >= 301 && status <= 308 && server.startsWith("http://")) {
                String to = http.getHeaderField("Location");
                String secure = to == null ? null : ServerAddress.originOf(to);
                return secure != null && secure.startsWith("https://") && host(secure).equals(host(server))
                    ? ask(secure) : null;
            }
            if (status != 200) return null;
            return SPYGLASS.matcher(read(http.getInputStream())).find() ? server : null;
        } finally {
            http.disconnect();
        }
    }

    private static String host(String origin) {
        return origin.substring(origin.indexOf("://") + 3).split(":")[0];
    }

    private static String read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;
        while ((n = in.read(buffer)) > 0 && out.size() < LARGEST_ANSWER) out.write(buffer, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
