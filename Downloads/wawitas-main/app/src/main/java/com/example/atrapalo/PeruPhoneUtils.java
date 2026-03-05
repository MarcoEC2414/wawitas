package com.example.atrapalo;

/**
 * Utilidades para números de teléfono de Perú.
 * Formato móvil: +51 9XX XXX XXX (9 dígitos tras el código de país).
 */
public final class PeruPhoneUtils {

    private static final String PERU_COUNTRY_CODE = "51";

    private PeruPhoneUtils() {
    }

    /**
     * Valida y normaliza un número peruano al formato internacional +519XXXXXXXX.
     * Acepta: 987654321, 51987654321, +51987654321, 51 987 654 321
     *
     * @param input Número ingresado por el usuario
     * @return Número normalizado (+519XXXXXXXX) o null si no es válido
     */
    public static String normalize(String input) {
        if (input == null) return null;
        String digits = extractDigits(input);
        if (digits.isEmpty()) return null;

        if (digits.startsWith(PERU_COUNTRY_CODE)) {
            digits = digits.substring(2);
        }
        if (digits.length() == 9 && digits.startsWith("9")) {
            return "+51" + digits;
        }
        return null;
    }

    /**
     * Valida si el número es un móvil peruano válido.
     */
    public static boolean isValid(String input) {
        if (input == null) return false;
        String digits = extractDigits(input);
        if (digits.startsWith(PERU_COUNTRY_CODE)) {
            digits = digits.substring(2);
        }
        return digits.length() == 9 && digits.startsWith("9");
    }

    /**
     * Formato para URL de WhatsApp (solo dígitos, sin +): 519XXXXXXXX
     */
    public static String forWhatsApp(String normalized) {
        if (normalized == null) return null;
        String digits = extractDigits(normalized);
        return (digits.length() == 11 && digits.startsWith(PERU_COUNTRY_CODE)) ? digits : null;
    }

    /**
     * Formatea el número para mostrar al usuario: +51 9XX XXX XXX
     */
    public static String formatForDisplay(String normalized) {
        if (normalized == null) return "";
        String digits = extractDigits(normalized);
        if (digits.length() == 11 && digits.startsWith(PERU_COUNTRY_CODE)) {
            String local = digits.substring(2);
            return "+51 " + local.substring(0, 3) + " " + local.substring(3, 6) + " " + local.substring(6);
        }
        return normalized;
    }

    private static String extractDigits(String input) {
        StringBuilder sb = new StringBuilder();
        for (char c : input.trim().toCharArray()) {
            if (Character.isDigit(c)) sb.append(c);
        }
        return sb.toString();
    }
}
