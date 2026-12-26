package com.mahedi;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void hashVerifiesOnlyTheRightPassword() {
        String h = PasswordHasher.hash("secret123");
        assertTrue(PasswordHasher.isHashed(h));
        assertTrue(PasswordHasher.verify("secret123", h));
        assertFalse(PasswordHasher.verify("secret124", h));
        assertFalse(PasswordHasher.verify("", h));
    }

    @Test
    void samePasswordGetsDifferentSalt() {
        assertNotEquals(PasswordHasher.hash("1234"), PasswordHasher.hash("1234"));
    }

    @Test
    void legacyPlainTextStillWorks() {
        assertFalse(PasswordHasher.isHashed("1234"));
        assertTrue(PasswordHasher.verify("1234", "1234"));
        assertFalse(PasswordHasher.verify("12345", "1234"));
    }

    @Test
    void garbageHashIsRejected() {
        assertFalse(PasswordHasher.verify("x", "pbkdf2$notanumber$abc$def"));
        assertFalse(PasswordHasher.verify("x", null));
        assertFalse(PasswordHasher.verify(null, "x"));
    }

    @Test
    void adminAuthenticatesThroughPolymorphicCall() {
        User u = new Admin("mahe", "Md Mahedi Hassan", "01700000000", PasswordHasher.hash("pass99"));
        assertTrue(u.authenticate("mahe", "pass99"));
        assertFalse(u.authenticate("other", "pass99"));
        assertEquals("System Admin", u.getRole());
    }
}
