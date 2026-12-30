package net.spyglass.tv;

import android.content.Context;
import android.content.SharedPreferences;

/** The one Spyglass this TV uses. */
final class Server {
    private static final String KEY = "server";

    private Server() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("spyglass", Context.MODE_PRIVATE);
    }

    /**
     * The address chosen on this TV, else the one a private build was made with (config.local), else null:
     * a public build asks first. A private build's address is saved, so the public app can replace it later
     * without asking.
     */
    static String get(Context context) {
        String chosen = prefs(context).getString(KEY, null);
        if (chosen != null) return chosen;
        if (BuildConfig.START_URL.isEmpty()) return null;
        String built = ServerAddress.originOf(BuildConfig.START_URL);
        if (built != null) set(context, built);
        return built;
    }

    static void set(Context context, String origin) {
        prefs(context).edit().putString(KEY, origin).apply();
    }

    /** TV mode is asked for by name: Spyglass only recognises a Fire TV by itself. */
    static String page(String origin) {
        return origin + "/?tv=1";
    }
}
