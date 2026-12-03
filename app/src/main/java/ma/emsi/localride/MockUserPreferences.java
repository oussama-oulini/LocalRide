/*
 * Projet : LocalRide
 * Fichier : MockUserPreferences.java
 * Description : Préférences locales de notification et note de démonstration
 * Responsable(s) :
 * - Nouamane KHARAS
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import android.content.Context;
import android.content.SharedPreferences;

public final class MockUserPreferences {
    private static final String PREFERENCES = "localride_mock_preferences";
    private static final String KEY_VIBRATION = "vibration_enabled";
    private static final String KEY_NOTIFICATIONS = "notifications_enabled";
    private static final String KEY_RATING = "user_rating";

    private MockUserPreferences() { }

    public static boolean isVibrationEnabled(Context context) {
        return preferences(context).getBoolean(KEY_VIBRATION, true);
    }

    public static void setVibrationEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEY_VIBRATION, enabled).apply();
    }

    public static boolean areNotificationsEnabled(Context context) {
        return preferences(context).getBoolean(KEY_NOTIFICATIONS, true);
    }

    public static void setNotificationsEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply();
    }

    public static float getRating(Context context, float defaultValue) {
        return preferences(context).getFloat(KEY_RATING, defaultValue);
    }

    public static void setRating(Context context, float rating) {
        preferences(context).edit().putFloat(KEY_RATING, Math.max(0f, Math.min(5f, rating))).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }
}
