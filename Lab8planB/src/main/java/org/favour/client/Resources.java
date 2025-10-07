package org.favour.client;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.*;

public class Resources {

    private static Locale currentLocale;
    private static ResourceBundle messages;

    // ADD THESE FIELDS AND STATIC INITIALIZER BLOCK
    private static Map<String, Locale> supportedLocales = new LinkedHashMap<>();

    static {
        // Initialize the map with your supported locales
        supportedLocales.put("English (US)", new Locale("en", "US"));
        supportedLocales.put("Русский", new Locale("ru"));
        supportedLocales.put("Português", new Locale("pt"));
        supportedLocales.put("Italiano", new Locale("it"));
        // Add any other locales your application supports
    }

    // Existing constructor (if any) or simply ensure currentLocale is initialized
    // It's usually better to initialize currentLocale via setLocale() or in start() of MainApplication
    // For now, let's ensure a default if it's accessed before explicit setting.
    // If not already set, default to US English
    static {
        if (currentLocale == null) {
            setLocale(new Locale("en", "US"));
        }
    }


    public static void setLocale(Locale locale) {
        currentLocale = locale;
        messages = ResourceBundle.getBundle("locales.messages", currentLocale);
    }

    public static Locale getCurrentLocale() {
        return currentLocale;
    }

    public static String getString(String key) {
        try {
            return messages.getString(key);
        } catch (MissingResourceException e) {
            System.err.println("Missing resource key: " + key + " for locale " + currentLocale);
            return "!" + key + "!"; // Return a marker if key is missing
        }
    }

    public static String getFormattedString(String key, Object... args) {
        String format = getString(key);
        return String.format(format, args);
    }

    public static NumberFormat getNumberFormat() {
        return NumberFormat.getNumberInstance(currentLocale);
    }

    public static DateTimeFormatter getDateTimeFormatter() {
        // You can adjust the format style as needed (e.g., SHORT, MEDIUM, LONG, FULL)
        return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(currentLocale);
    }

    // ADD THESE METHODS
    public static Map<String, Locale> getSupportedLocales() {
        return supportedLocales;
    }

    public static String getDisplayNameForLocale(Locale locale) {
        for (Map.Entry<String, Locale> entry : supportedLocales.entrySet()) {
            if (entry.getValue().equals(locale)) {
                return entry.getKey();
            }
        }
        // Fallback: If for some reason the locale is not in our map, try to return its display name
        // or a default, but this should ideally not happen if locale is part of supportedLocales.
        return locale.getDisplayName(Locale.US); // Fallback to English display name
    }
}