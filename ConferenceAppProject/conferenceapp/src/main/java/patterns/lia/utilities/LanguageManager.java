package patterns.lia.utilities;

import java.text.MessageFormat;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;

/**
 * Subject in the Observer pattern: holds the current language and notifies
 * listeners when it changes. Singleton pattern: there is one shared instance
 * (private constructor, get())
 */
public final class LanguageManager {

    public static final Locale ENGLISH = Locale.CANADA;
    public static final Locale FRENCH = Locale.CANADA_FRENCH;

    private static final String BUNDLE_NAME = "i18n.messages";

    //singleton:
    private static final LanguageManager INSTANCE = new LanguageManager();

    //LinkedHashSet: a screen can only be registered once, and listeners are notified in the order they registered
    private final Set<LanguageListener> listeners = new LinkedHashSet<>();
    private Locale locale;
    private ResourceBundle bundle;

    private LanguageManager() {
        setLocaleWithoutNotifying(ENGLISH);
    }

    public static LanguageManager get() {
        return INSTANCE;
    }

    public Locale getLocale() {
        return locale;
    }

    public ResourceBundle getBundle() {
        return bundle;
    }

    public void addListener(LanguageListener listener) {
        listeners.add(listener);
    }

    public void removeListener(LanguageListener listener) {
        listeners.remove(listener);
    }

    //changes the language and notifies every listener
    //loops over a copy because a screen removes itself from the set while reloading
    public void setLocale(Locale newLocale) {
        setLocaleWithoutNotifying(newLocale);
        new ArrayList<>(listeners).forEach(listener -> listener.onLanguageChanged(bundle));
    }

    //switches between English and French
    public void toggle() {
        setLocale(locale.equals(ENGLISH) ? FRENCH : ENGLISH);
    }

    //text for a key in the current language
    public String get(String key) {
        return bundle.getString(key);
    }

    //text for a key with values filled in
    public String format(String key, Object... args) {
        return new MessageFormat(bundle.getString(key), locale).format(args);
    }

    //text for a key that may or may not have values, like from a ValidationException
    //only messages with values go through MessageFormat, so the others can use a normal apostrophe
    public String message(String key, Object... args) {
        return args == null || args.length == 0 ? get(key) : format(key, args);
    }

    public String formatDateTime(LocalDateTime value) {
        if (value == null) {
            return "";
        }
        return value.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale));
    }

    public String formatNumber(double value) {
        return NumberFormat.getNumberInstance(locale).format(value);
    }

    //0.75 becomes "75 %" in French and "75%" in English
    public String formatPercent(double ratio) {
        return NumberFormat.getPercentInstance(locale).format(ratio);
    }

    private void setLocaleWithoutNotifying(Locale newLocale) {
        this.locale = newLocale;
        this.bundle = ResourceBundle.getBundle(BUNDLE_NAME, newLocale);
    }
}
