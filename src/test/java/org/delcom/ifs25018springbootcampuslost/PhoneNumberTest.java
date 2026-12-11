package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.domain.PhoneNumber;

import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhoneNumberTest {

    @Test
    void normalizesCommonIndonesianFormats() throws ValidationException {
        assertEquals("6281234567890", PhoneNumber.normalize("081234567890"));
        assertEquals("6281234567890", PhoneNumber.normalize("0812-3456-7890"));
        assertEquals("6281234567890", PhoneNumber.normalize("+62 812 3456 7890"));
        assertEquals("6281234567890", PhoneNumber.normalize("6281234567890"));
        assertEquals("6281234567890", PhoneNumber.normalize("81234567890"));
        assertEquals("6281234567890", PhoneNumber.normalize("0062 812 3456 7890"));
    }

    @Test
    void keepsOtherCountryCodesWithPlus() throws ValidationException {
        assertEquals("60123456789", PhoneNumber.normalize("+60123456789"));
    }

    @Test
    void blankMeansRemoveNumber() throws ValidationException {
        assertNull(PhoneNumber.normalize(null));
        assertNull(PhoneNumber.normalize("   "));
    }

    @Test
    void rejectsInvalidNumbers() {
        assertThrows(ValidationException.class, () -> PhoneNumber.normalize("08abc1234567"));
        assertThrows(ValidationException.class, () -> PhoneNumber.normalize("0812345"));
        assertThrows(ValidationException.class, () -> PhoneNumber.normalize("0812345678901234567"));
        assertThrows(ValidationException.class, () -> PhoneNumber.normalize("5123456789012"));
    }

    @Test
    void buildsEncodedWhatsappUrl() {
        String url = PhoneNumber.whatsappUrl("6281234567890", "Halo Budi, \"Dompet\" & ciri?");
        assertTrue(url.startsWith("https://wa.me/6281234567890?text=Halo%20Budi"));
        assertTrue(url.contains("%26"));
        assertEquals("+6281234567890", PhoneNumber.display("6281234567890"));
        assertEquals("", PhoneNumber.display(null));
    }
}
