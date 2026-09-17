package com.multimart.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Chuyển tiếng Việt có dấu thành slug URL: "Áo thun nam Đẹp" -> "ao-thun-nam-dep".
 */
public final class SlugUtil {

    private static final Pattern NON_LATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]+");
    private static final Pattern DASHES = Pattern.compile("-{2,}");

    private SlugUtil() {
    }

    public static String toSlug(String input) {
        if (input == null || input.isBlank()) return "";
        String s = input.trim().replace('đ', 'd').replace('Đ', 'D');
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        s = WHITESPACE.matcher(s).replaceAll("-");
        s = NON_LATIN.matcher(s).replaceAll("");
        s = DASHES.matcher(s).replaceAll("-");
        s = s.replaceAll("^-|-$", "");
        return s.toLowerCase(Locale.ROOT);
    }

    /**
     * Sinh slug duy nhất: nếu slug đã tồn tại thì thêm hậu tố -2, -3, ...
     */
    public static String uniqueSlug(String input, Predicate<String> exists) {
        String base = toSlug(input);
        if (base.isEmpty()) base = "item";
        String candidate = base;
        int i = 2;
        while (exists.test(candidate)) {
            candidate = base + "-" + i++;
        }
        return candidate;
    }
}
