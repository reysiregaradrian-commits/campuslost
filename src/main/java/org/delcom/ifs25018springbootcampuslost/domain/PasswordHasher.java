package org.delcom.ifs25018springbootcampuslost.domain;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Hash kata sandi memakai BCrypt (salted dan adaptif). Salt dibuat acak otomatis sehingga
 * hash dari kata sandi yang sama selalu berbeda; verifikasi wajib lewat {@link #matches}.
 */
public final class PasswordHasher {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        requireNonNull(rawPassword);
        return ENCODER.encode(rawPassword);
    }

    public static boolean matches(String rawPassword, String expectedHash) {
        requireNonNull(rawPassword);
        return ENCODER.matches(rawPassword, expectedHash);
    }

    private static void requireNonNull(String rawPassword) {
        if (rawPassword == null) {
            throw new IllegalArgumentException("Kata sandi tidak boleh null");
        }
    }
}