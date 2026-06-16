package com.mehmetyildiz.dutypharmacy.util;

import java.nio.charset.StandardCharsets;

public final class TurkishTextNormalizer {

    private TurkishTextNormalizer() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }

        String normalized = value.replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
        if (normalized.isEmpty()) {
            return normalized;
        }

        return looksCorrupted(normalized) ? repairMojibake(normalized) : normalized;
    }

    private static String repairMojibake(String value) {
        String repaired = new String(value.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8)
                .replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();

        if (repaired.isEmpty()) {
            return value;
        }

        return score(repaired) >= score(value) ? repaired : value;
    }

    private static boolean looksCorrupted(String value) {
        return value.contains("Ã")
                || value.contains("Â")
                || value.contains("Ä")
                || value.contains("Å")
                || value.contains("â")
                || value.contains("�");
    }

    private static int score(String value) {
        int score = 0;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if ("çğıöşüÇĞİÖŞÜ".indexOf(current) >= 0) {
                score += 2;
            }
            if ("ÃÂÄÅâ�".indexOf(current) >= 0) {
                score -= 3;
            }
        }
        return score;
    }
}
