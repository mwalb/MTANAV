package tz.mtanav.auth;

public final class PhoneUtils {
    private PhoneUtils() {}

    /**
     * Normalizes Tanzanian phone numbers (07..., 06..., 255..., +255..., 00255...)
     * to strict E.164 format: +255XXXXXXXXX.
     */
    public static String normalizeTzPhone(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return "";
        String stripped = trimmed.startsWith("+255") ? trimmed.substring(4) : trimmed;
        String digits = stripped.replaceAll("[^0-9]", "");
        if (digits.startsWith("00255")) {
            digits = digits.substring(5);
        } else if (digits.startsWith("255") && digits.length() > 9) {
            digits = digits.substring(3);
        }
        digits = digits.replaceFirst("^0+", "");
        if (digits.isEmpty()) return "";
        return "+255" + digits;
    }

    public static String toPhoneDerivedEmail(String normalizedPhone) {
        String digits = normalizedPhone.replaceAll("[^0-9]", "");
        return digits + "@mtanav.tz";
    }

    public static boolean isValidTzPhone(String normalizedPhone) {
        return normalizedPhone != null && normalizedPhone.matches("^\\+255[0-9]{9}$");
    }
}
