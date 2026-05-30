package cc.minis.volumekeyguard;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final String FILE = "volume_key_guard";
    static final String KEY_BLOCK_VOLUME = "block_volume";
    static final String KEY_FLOATING = "floating";

    private Prefs() {}

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static boolean blockVolume(Context c) {
        return sp(c).getBoolean(KEY_BLOCK_VOLUME, false);
    }

    static boolean floating(Context c) {
        return sp(c).getBoolean(KEY_FLOATING, false);
    }

    static void setBlockVolume(Context c, boolean v) {
        sp(c).edit().putBoolean(KEY_BLOCK_VOLUME, v).apply();
    }

    static void setFloating(Context c, boolean v) {
        sp(c).edit().putBoolean(KEY_FLOATING, v).apply();
    }
}
