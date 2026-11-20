package com.sheshbazar;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** English and Bangla bundles must contain the same keys, and every message must be a valid MessageFormat. */
class I18nBundleTest {

    private static Properties load(String name) throws IOException {
        Properties p = new Properties();
        try (InputStream in = I18nBundleTest.class.getClassLoader().getResourceAsStream(name)) {
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return p;
    }

    @Test
    void bundlesHaveTheSameKeys() throws IOException {
        Set<String> en = new TreeSet<>(load("messages_en.properties").stringPropertyNames());
        Set<String> bn = new TreeSet<>(load("messages_bn.properties").stringPropertyNames());
        Set<String> onlyEn = new TreeSet<>(en);
        onlyEn.removeAll(bn);
        Set<String> onlyBn = new TreeSet<>(bn);
        onlyBn.removeAll(en);
        assertEquals(Set.of(), onlyEn, "missing Bangla translations");
        assertEquals(Set.of(), onlyBn, "keys only in Bangla");
        assertTrue(en.size() > 400);
    }

    @Test
    void parameterisedMessagesAreValidAndUseTheSamePlaceholders() throws IOException {
        Properties en = load("messages_en.properties");
        Properties bn = load("messages_bn.properties");
        for (String key : en.stringPropertyNames()) {
            String e = en.getProperty(key);
            String b = bn.getProperty(key);
            if (e.contains("{0}")) {
                assertDoesNotThrow(() -> new MessageFormat(e), key);
                assertDoesNotThrow(() -> new MessageFormat(b), key);
                for (int i = 0; i < 4; i++) {
                    assertEquals(e.contains("{" + i + "}"), b.contains("{" + i + "}"), key + " placeholder {" + i + "}");
                }
                // A single apostrophe would silently swallow placeholders in MessageFormat.
                assertFalse(e.replace("''", "").contains("'"), key + " has an unescaped apostrophe");
            }
        }
    }

    @Test
    void banglaBundleReallyIsBangla() throws IOException {
        String nav = load("messages_bn.properties").getProperty("nav.home");
        assertTrue(nav.codePoints().anyMatch(cp -> Character.UnicodeBlock.of(cp) == Character.UnicodeBlock.BENGALI));
    }
}
