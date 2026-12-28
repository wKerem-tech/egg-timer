package io.github.wkeremtech.eggtimer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SpanTest {
    @Test
    void readsTimes() {
        assertEquals(600, Span.parse("10m"));
        assertEquals(300, Span.parse("5"));
        assertEquals(90, Span.parse("90s"));
        assertEquals(5400, Span.parse("1h30m"));
        assertEquals(3601, Span.parse("1H1S"));
    }

    @Test
    void refusesNonsense() {
        for (String text : new String[] {"", "0", "0m", "m", "ten", "10x", "-5", "30m1h", "999h", "99999999999s"}) {
            assertEquals(-1, Span.parse(text), text);
        }
    }

    @Test
    void showsTimes() {
        assertEquals("1:30", Span.show(90));
        assertEquals("1:00:05", Span.show(3605));
    }
}
