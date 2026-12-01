
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import patterns.lia.utilities.LanguageListener;
import patterns.lia.utilities.LanguageManager;

class LanguageManagerTest {

    private LanguageManager lang;

    @BeforeEach
    void setUp() {
        lang = LanguageManager.get();
        lang.setLocale(LanguageManager.ENGLISH);
    }

    @AfterEach
    void tearDown() {
        lang.setLocale(LanguageManager.ENGLISH);
    }

    //singleton
    @Test
    void testSingleton() {
        assertSame(LanguageManager.get(), LanguageManager.get());
    }

    //switching
    @Test
    void testToggleToFrench() {
        lang.toggle();

        assertEquals(LanguageManager.FRENCH, lang.getLocale());
        assertEquals("Courriel ou mot de passe incorrect.", lang.get("validation.login.invalid"));
    }

    @Test
    void testToggleBackToEnglish() {
        lang.toggle();
        lang.toggle();

        assertEquals(LanguageManager.ENGLISH, lang.getLocale());
        assertEquals("Incorrect email or password.", lang.get("validation.login.invalid"));
    }

    @Test
    void testBundleMatchesLocale() {
        lang.setLocale(LanguageManager.FRENCH);
        assertEquals("Titre", lang.getBundle().getString("column.title"));
    }

    @Test
    void testEveryKeyTranslated() {
        ResourceBundle english = ResourceBundle.getBundle("i18n.messages", LanguageManager.ENGLISH);
        ResourceBundle french = ResourceBundle.getBundle("i18n.messages", LanguageManager.FRENCH);

        assertEquals(english.keySet(), french.keySet());
    }

    //observer
    @Test
    void testListenerNotified() {
        List<ResourceBundle> received = new ArrayList<>();
        LanguageListener listener = received::add;
        lang.addListener(listener);

        lang.toggle();
        lang.removeListener(listener);

        assertEquals(1, received.size());
        assertEquals("Titre", received.get(0).getString("column.title"));
    }

    @Test
    void testRemovedListenerNotNotified() {
        List<ResourceBundle> received = new ArrayList<>();
        LanguageListener listener = received::add;
        lang.addListener(listener);
        lang.removeListener(listener);

        lang.toggle();

        assertTrue(received.isEmpty());
    }

    @Test
    void testListenerAddedOnce() {
        List<ResourceBundle> received = new ArrayList<>();
        LanguageListener listener = received::add;
        lang.addListener(listener);
        lang.addListener(listener);

        lang.toggle();
        lang.removeListener(listener);

        assertEquals(1, received.size());
    }

    //messages with values
    @Test
    void testFormatWithArgs() {
        assertEquals("Age must be a number between 16 and 120.", lang.format("validation.age.range", 16, 120));
    }

    @Test
    void testMessageWithoutArgs() {
        assertEquals("Please fill in every field.", lang.message("validation.required"));
    }

    @Test
    void testMessageWithArgs() {
        assertEquals("Password must be at least 6 characters.", lang.message("validation.password.short", 6));
    }

    //locale-sensitive formatting
    @Test
    void testPercentEnglish() {
        assertEquals("75%", lang.formatPercent(0.75));
    }

    @Test
    void testPercentFrench() {
        lang.setLocale(LanguageManager.FRENCH);
        //non-breaking space before the % sign
        assertTrue(lang.formatPercent(0.75).matches("75\\h%"));
    }

    @Test
    void testNumberEnglish() {
        assertEquals("1,234.5", lang.formatNumber(1234.5));
    }

    @Test
    void testNumberFrench() {
        lang.setLocale(LanguageManager.FRENCH);
        assertTrue(lang.formatNumber(1234.5).matches("1\\h234,5"));
    }

    @Test
    void testDateTimeEnglish() {
        String text = lang.formatDateTime(LocalDateTime.of(2027, 3, 10, 14, 30));

        assertTrue(text.contains("Mar"));
        assertTrue(text.contains("2027"));
    }

    @Test
    void testDateTimeFrench() {
        LocalDateTime date = LocalDateTime.of(2027, 3, 10, 14, 30);
        String english = lang.formatDateTime(date);
        lang.setLocale(LanguageManager.FRENCH);
        String french = lang.formatDateTime(date);

        assertTrue(french.contains("mars"));
        assertTrue(french.contains("14"));
        assertNotEquals(english, french);
    }

    @Test
    void testNullDateTime() {
        assertEquals("", lang.formatDateTime(null));
    }
}
