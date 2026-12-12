package de.hugoutils.logic;

import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads prices such as "Preis: 12.800$", "$12,800" or "ᴘʀᴇɪꜱ: 1,5M" from tooltip lines. */
public final class PriceParser {
    private static final String NUMBER =
            "(\\d{1,3}(?:[.,'\\u00A0\\u202F]\\d{3})+(?:[.,]\\d{1,2})?(?!\\d)|\\d+(?:[.,]\\d+)?)";
    private static final String SUFFIX = "(?:\\s?(mio|mrd|k|m|b)(?![\\p{L}]))?";

    private static final Pattern KEYWORD = Pattern.compile(
            "(?:preis|price|kosten|cost|sofortkauf)\\s*[:»>=\\-]?\\s*\\$?\\s*" + NUMBER + SUFFIX);
    private static final Pattern DOLLAR_BEFORE = Pattern.compile("\\$\\s*" + NUMBER + SUFFIX);
    private static final Pattern DOLLAR_AFTER = Pattern.compile(NUMBER + SUFFIX + "\\s*\\$");

    private static final String[] IGNORED = {
            "stückpreis", "stueckpreis", "unit price", "pro stück", "pro item", "je stück",
            "/stk", "/stück", "per item", "price each", "kontostand", "guthaben", "balance"
    };

    private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘꞯʀꜱᴛᴜᴠᴡʏᴢ";
    private static final String SMALL_CAPS_PLAIN = "abcdefghijklmnopqrstuvwyz";

    private PriceParser() {
    }

    /** Price of the first line that names a price; lines with only a "$" amount are the fallback. */
    public static OptionalDouble findPrice(List<String> lines) {
        OptionalDouble fallback = OptionalDouble.empty();
        for (String raw : lines) {
            String line = normalize(raw);
            if (isIgnored(line)) {
                continue;
            }
            OptionalDouble keyword = match(KEYWORD, line);
            if (keyword.isPresent()) {
                return keyword;
            }
            if (fallback.isEmpty()) {
                fallback = match(DOLLAR_AFTER, line);
                if (fallback.isEmpty()) {
                    fallback = match(DOLLAR_BEFORE, line);
                }
            }
        }
        return fallback;
    }

    static String normalize(String raw) {
        String line = raw.replaceAll("§.", "").toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(line.length());
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            int index = SMALL_CAPS.indexOf(c);
            out.append(index >= 0 ? SMALL_CAPS_PLAIN.charAt(index) : c);
        }
        return out.toString();
    }

    private static boolean isIgnored(String line) {
        for (String word : IGNORED) {
            if (line.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private static OptionalDouble match(Pattern pattern, String line) {
        Matcher m = pattern.matcher(line);
        if (!m.find()) {
            return OptionalDouble.empty();
        }
        String suffix = m.group(2);
        double value = parseNumber(m.group(1), suffix != null);
        if (suffix != null) {
            value *= switch (suffix) {
                case "k" -> 1_000d;
                case "m", "mio" -> 1_000_000d;
                default -> 1_000_000_000d;
            };
        }
        return OptionalDouble.of(value);
    }

    /** Understands German ("12.800,50") and English ("12,800.50") notation. */
    static double parseNumber(String raw, boolean hasSuffix) {
        String s = raw.replaceAll("['\\u00A0\\u202F]", "");
        int dot = s.lastIndexOf('.');
        int comma = s.lastIndexOf(',');
        if (dot >= 0 && comma >= 0) {
            char grouping = dot > comma ? ',' : '.';
            s = s.replace(String.valueOf(grouping), "").replace(',', '.');
        } else if (dot >= 0 || comma >= 0) {
            char sep = dot >= 0 ? '.' : ',';
            int first = s.indexOf(sep);
            int last = s.lastIndexOf(sep);
            boolean grouping = first != last
                    || (!hasSuffix && s.length() - last - 1 == 3 && first <= 3 && !s.startsWith("0"));
            s = grouping ? s.replace(String.valueOf(sep), "") : s.replace(',', '.');
        }
        return Double.parseDouble(s);
    }
}
