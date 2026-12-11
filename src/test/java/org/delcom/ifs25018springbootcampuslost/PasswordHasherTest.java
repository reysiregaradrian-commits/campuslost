package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.domain.PasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashIsSaltedBcryptAndMatches() {
        String first = PasswordHasher.hash("rahasia123");
        String second = PasswordHasher.hash("rahasia123");

        assertTrue(first.startsWith("$2"));
        assertEquals60(first);
        assertNotEquals(first, second);
        assertTrue(PasswordHasher.matches("rahasia123", first));
        assertTrue(PasswordHasher.matches("rahasia123", second));
        assertFalse(PasswordHasher.matches("lain-lain", first));
    }

    @Test
    void matchesRejectsNonBcryptOrEmptyHash() {
        String legacySha256 = "2bb80d537b1da3e38bd30361aa855686bde0eacd7162fef6a25fe97bf527a25b";

        assertFalse(PasswordHasher.matches("secret", legacySha256));
        assertFalse(PasswordHasher.matches("secret", ""));
        assertFalse(PasswordHasher.matches("secret", null));
    }

    @Test
    void nullPasswordIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(null));
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.matches(null, "x"));
    }

    private static void assertEquals60(String hash) {
        org.junit.jupiter.api.Assertions.assertEquals(60, hash.length());
    }
}
