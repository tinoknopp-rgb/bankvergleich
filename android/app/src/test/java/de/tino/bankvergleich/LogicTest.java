package de.tino.bankvergleich;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class LogicTest {
    @Test public void version() {
        assertEquals(23, Logic.versionOf("v1.23"));
        assertEquals(0, Logic.versionOf("kaputt"));
        assertEquals(0, Logic.versionOf(null));
    }
    @Test public void dataUrl() {
        assertEquals("https://raw.githubusercontent.com/tinoknopp-rgb/bankvergleich/main/code/data.json", Logic.dataUrl("tinoknopp-rgb/bankvergleich-Updates"));
        assertEquals("", Logic.dataUrl(""));
    }
    @Test public void model() {
        assertEquals("gemini-flash-latest", Logic.safeModel("x/../y"));
        assertEquals("gemini-3.8-flash", Logic.safeModel(" gemini-3.8-flash "));
    }
    @Test public void titles() {
        assertEquals("[⭐ Bewertung ★★★★☆] Super", Logic.ratingTitle(4, " Super "));
        assertEquals("[⭐ Bewertung ★☆☆☆☆] Bankvergleich", Logic.ratingTitle(0, ""));
        assertEquals("[🐞 Fehler] Fehler in Bankvergleich", Logic.bugTitle(null));
    }
}
