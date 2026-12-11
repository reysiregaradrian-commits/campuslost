package org.delcom.ifs25018springbootcampuslost.domain;

import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Nomor WhatsApp: validasi, normalisasi ke format internasional, dan pembuatan tautan wa.me.
 * Nomor disimpan tanpa tanda plus, contoh 6281234567890.
 */
public final class PhoneNumber {

    private static final int MIN_DIGITS = 10;
    private static final int MAX_DIGITS = 15;

    private PhoneNumber() {
    }

    /**
     * Mengubah masukan pengguna menjadi digit format internasional.
     * Kosong berarti nomor dihapus (mengembalikan null).
     * Menerima 0812..., 812..., 62812..., +62812..., 0062812..., dan +kode negara lain.
     */
    public static String normalize(String raw) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String compact = raw.trim().replaceAll("[\\s\\-().]", "");
        if (!compact.matches("\\+?\\d+")) {
            throw new ValidationException(
                    "Nomor WhatsApp hanya boleh berisi angka, spasi, tanda hubung, atau awalan +.");
        }
        String digits;
        if (compact.startsWith("+")) {
            digits = compact.substring(1);
        } else if (compact.startsWith("00")) {
            digits = compact.substring(2);
        } else if (compact.startsWith("0")) {
            digits = "62" + compact.substring(1);
        } else if (compact.startsWith("62")) {
            digits = compact;
        } else if (compact.startsWith("8")) {
            digits = "62" + compact;
        } else {
            throw new ValidationException(
                    "Awali nomor WhatsApp dengan 08, 62, atau +kode negara. Contoh: 081234567890.");
        }
        if (digits.length() < MIN_DIGITS || digits.length() > MAX_DIGITS) {
            throw new ValidationException(
                    "Nomor WhatsApp tidak valid. Harus 10 sampai 15 digit, contoh: 081234567890.");
        }
        return digits;
    }

    /** Tampilan untuk pengguna, contoh +6281234567890. */
    public static String display(String normalized) {
        return normalized == null || normalized.isBlank() ? "" : "+" + normalized;
    }

    /** Tautan wa.me dengan pesan awal yang sudah di-encode. */
    public static String whatsappUrl(String normalized, String message) {
        String text = URLEncoder.encode(message == null ? "" : message, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return "https://wa.me/" + normalized + "?text=" + text;
    }
}
