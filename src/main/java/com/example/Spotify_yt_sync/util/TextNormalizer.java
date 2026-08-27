package com.example.Spotify_yt_sync.util;

import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * Utility class for normalizing track titles and artist names
 * before comparison. Strips parenthetical info, special characters,
 * accents, and normalizes whitespace.
 */
public final class TextNormalizer {

    // Matches parenthetical content like (feat. X), [Remix], (Deluxe Edition)
    private static final Pattern PARENTHETICAL = Pattern.compile("[\\(\\[].*?[\\)\\]]");

    // Matches non-alphanumeric and non-whitespace characters
    private static final Pattern SPECIAL_CHARS = Pattern.compile("[^a-z0-9\\s]");

    // Matches multiple consecutive whitespace characters
    private static final Pattern EXTRA_WHITESPACE = Pattern.compile("\\s+");

    private TextNormalizer() {
        // Utility class — no instantiation
    }

    /**
     * Normalizes text for comparison:
     * 1. Lowercase
     * 2. Strip accents (café → cafe)
     * 3. Remove parenthetical info: (feat. X), [Remix], etc.
     * 4. Remove special characters
     * 5. Collapse whitespace
     * 6. Trim
     *
     * @param text the input string (may be null)
     * @return normalized string, or empty string if input is null
     */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }

        // Lowercase
        String result = text.toLowerCase();

        // Decompose accented characters and strip diacritical marks
        result = Normalizer.normalize(result, Normalizer.Form.NFD);
        result = result.replaceAll("\\p{M}", ""); // remove combining marks

        // Remove parenthetical content
        result = PARENTHETICAL.matcher(result).replaceAll("");

        // Remove special characters (keep letters, digits, whitespace)
        result = SPECIAL_CHARS.matcher(result).replaceAll("");

        // Collapse whitespace and trim
        result = EXTRA_WHITESPACE.matcher(result).replaceAll(" ").trim();

        return result;
    }

    /**
     * Computes Jaro-Winkler similarity between two strings.
     * Returns a value between 0.0 (no match) and 1.0 (exact match).
     */
    public static double jaroWinklerSimilarity(String s1, String s2) {
        if (s1 == null || s2 == null) {
            return 0.0;
        }
        if (s1.equals(s2)) {
            return 1.0;
        }

        String shorter = s1.length() <= s2.length() ? s1 : s2;
        String longer = s1.length() > s2.length() ? s1 : s2;

        int matchWindow = Math.max(longer.length() / 2 - 1, 0);

        boolean[] shorterMatched = new boolean[shorter.length()];
        boolean[] longerMatched = new boolean[longer.length()];

        int matches = 0;
        int transpositions = 0;

        // Find matches
        for (int i = 0; i < shorter.length(); i++) {
            int start = Math.max(0, i - matchWindow);
            int end = Math.min(i + matchWindow + 1, longer.length());

            for (int j = start; j < end; j++) {
                if (longerMatched[j] || shorter.charAt(i) != longer.charAt(j)) {
                    continue;
                }
                shorterMatched[i] = true;
                longerMatched[j] = true;
                matches++;
                break;
            }
        }

        if (matches == 0) {
            return 0.0;
        }

        // Count transpositions
        int k = 0;
        for (int i = 0; i < shorter.length(); i++) {
            if (!shorterMatched[i]) continue;
            while (!longerMatched[k]) k++;
            if (shorter.charAt(i) != longer.charAt(k)) {
                transpositions++;
            }
            k++;
        }

        double jaro = ((double) matches / shorter.length()
                + (double) matches / longer.length()
                + (double) (matches - transpositions / 2.0) / matches) / 3.0;

        // Winkler adjustment — boost for common prefix (up to 4 chars)
        int prefixLength = 0;
        for (int i = 0; i < Math.min(4, shorter.length()); i++) {
            if (shorter.charAt(i) == longer.charAt(i)) {
                prefixLength++;
            } else {
                break;
            }
        }

        return jaro + (prefixLength * 0.1 * (1 - jaro));
    }
}
