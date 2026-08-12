package com.gym.shared.validation;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VietnamPhoneNormalizationTests {
    @Test
    void localAndInternationalFormsNormalizeToTheSameValue() {
        assertEquals("0901234567", Validations.requirePhone("090 123 4567"));
        assertEquals("0901234567", Validations.requirePhone("+84 90 123 4567"));
        assertEquals("0901234567", Validations.requirePhone("84901234567"));
    }

    @Test
    void rejectsNonVietnameseCanonicalForms() {
        assertThrows(DomainException.class, () -> Validations.requirePhone("+12025550123"));
    }
}
