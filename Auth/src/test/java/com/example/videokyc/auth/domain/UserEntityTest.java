package com.example.videokyc.auth.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserEntityTest {
    @Test
    void emailIsNormalizedForCaseInsensitiveLookup() {
        UserEntity user = new UserEntity(" Test.User@Example.COM ", "encoded-hash");
        assertEquals("test.user@example.com", user.getEmail());
        assertTrue(user.isEnabled());
    }

    @Test
    void blankEmailIsNotAllowed() {
        assertThrows(IllegalArgumentException.class, () -> new UserEntity(" ", "encoded-hash"));
    }
    /** Existing accounts may lack profile fields; credentials and authorization stay unchanged. */
    @Test
    void optionalProfileCanBeUpdatedWithoutChangingIdentity() {
        var user = new UserEntity("fixture@example.invalid", "encoded-hash");
        assertNull(user.getFirstName());
        user.updateProfile(" نام ", " نام خانوادگی ", "+989120000000");
        assertEquals("نام", user.getFirstName());
        assertEquals("نام خانوادگی", user.getLastName());
        assertEquals("+989120000000", user.getMobileNumber());
        assertEquals("encoded-hash", user.getPasswordHash());
        assertTrue(user.getRoles().isEmpty());
    }

    /** Invalid profile data must not partially mutate an existing account. */
    @Test
    void rejectsInvalidProfileAtomically() {
        var user = new UserEntity("fixture@example.invalid", "encoded-hash");
        user.updateProfile("نام", "نام خانوادگی", "09120000000");
        assertThrows(IllegalArgumentException.class, () -> user.updateProfile("تغییر", "نام", "bad"));
        assertThrows(IllegalArgumentException.class, () -> user.updateProfile("x".repeat(81), null, null));
        assertEquals("نام", user.getFirstName());
        assertEquals("09120000000", user.getMobileNumber());
    }
}
