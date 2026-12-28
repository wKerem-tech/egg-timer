package io.github.wkeremtech.eggtimer;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** "1h30m", "90s" or "5", which means minutes. */
public final class Span {
    private static final Pattern PARTS = Pattern.compile("(?:(\\d{1,3})h)?(?:(\\d{1,5})m)?(?:(\\d{1,6})s)?");
    private static final int LONGEST = 7 * 24 * 3600;

    private Span() {
    }

    /** Seconds, or -1 when the text is not a time. */
    public static int parse(String text) {
        String clean = text.strip().toLowerCase(Locale.ROOT);
        if (clean.matches("\\d{1,5}")) clean += "m";
        Matcher parts = PARTS.matcher(clean);
        if (clean.isEmpty() || !parts.matches()) return -1;
        long seconds = number(parts.group(1)) * 3600 + number(parts.group(2)) * 60 + number(parts.group(3));
        return seconds < 1 || seconds > LONGEST ? -1 : (int) seconds;
    }

    private static long number(String digits) {
        return digits == null ? 0 : Long.parseLong(digits);
    }

    public static String show(long seconds) {
        return seconds >= 3600 ? "%d:%02d:%02d".formatted(seconds / 3600, seconds / 60 % 60, seconds % 60)
                : "%d:%02d".formatted(seconds / 60, seconds % 60);
    }
}
