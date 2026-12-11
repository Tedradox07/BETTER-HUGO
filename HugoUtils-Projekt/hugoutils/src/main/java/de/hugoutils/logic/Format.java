package de.hugoutils.logic;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class Format {
    private Format() {
    }

    /** 1728 becomes "1.728" in German and "1,728" in English; at most two decimals. */
    public static String number(double value, boolean german) {
        DecimalFormat format = new DecimalFormat("#,##0.##",
                DecimalFormatSymbols.getInstance(german ? Locale.GERMANY : Locale.US));
        return format.format(value);
    }

    /** Seconds as "4.2s" or "3:07". */
    public static String time(double seconds) {
        if (seconds < 10) {
            return String.format(Locale.ROOT, "%.1fs", Math.max(0, seconds));
        }
        long total = (long) Math.ceil(seconds);
        if (total < 60) {
            return total + "s";
        }
        return String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60);
    }
}
