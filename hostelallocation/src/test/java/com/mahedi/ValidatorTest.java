package com.mahedi;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ValidatorTest {

    @Test
    void studentIds() {
        assertTrue(Validator.isValidStudentId("251-15-577"));
        assertTrue(Validator.isValidStudentId("251-15-1000"));
        assertFalse(Validator.isValidStudentId("251-15-57"));
        assertFalse(Validator.isValidStudentId("25115577"));
        assertFalse(Validator.isValidStudentId("abc-15-577"));
        assertFalse(Validator.isValidStudentId(null));
    }

    @Test
    void names() {
        assertTrue(Validator.isValidName("Md. Mahedi Hassan"));
        assertTrue(Validator.isValidName("Rahman-Khan"));
        assertFalse(Validator.isValidName("R2D2"));
        assertFalse(Validator.isValidName(" "));
        assertFalse(Validator.isValidName(".Dot"));
    }

    @Test
    void credits() {
        assertEquals(0, Validator.parseCredits("0"));
        assertEquals(200, Validator.parseCredits(" 200 "));
        assertEquals(-1, Validator.parseCredits("201"));
        assertEquals(-1, Validator.parseCredits("-3"));
        assertEquals(-1, Validator.parseCredits("12.5"));
        assertEquals(-1, Validator.parseCredits("ten"));
    }

    @Test
    void roomsPhonesUsernames() {
        assertTrue(Validator.isValidRoomNumber("NB-211"));
        assertTrue(Validator.isValidRoomNumber("305"));
        assertFalse(Validator.isValidRoomNumber("NB 211"));
        assertFalse(Validator.isValidRoomNumber("NB--211"));

        assertTrue(Validator.isValidPhone("01712345678"));
        assertTrue(Validator.isValidPhone("+8801712345678"));
        assertTrue(Validator.isValidPhone("01712-345678"));
        assertFalse(Validator.isValidPhone("0171234567"));
        assertFalse(Validator.isValidPhone("01212345678"));

        assertTrue(Validator.isValidUsername("thunder_999"));
        assertFalse(Validator.isValidUsername("ab"));
        assertFalse(Validator.isValidUsername("has space"));
        assertTrue(Validator.isStrongEnough("123456"));
        assertFalse(Validator.isStrongEnough("12345"));
    }

    @Test
    void csvEscaping() {
        assertEquals("plain", Csv.escape("plain"));
        assertEquals("\"Khan, Asif\"", Csv.escape("Khan, Asif"));
        assertEquals("\"say \"\"hi\"\"\"", Csv.escape("say \"hi\""));
        assertEquals("'=SUM(A1)", Csv.escape("=SUM(A1)"));
        assertEquals("-5", Csv.escape("-5"));
        assertEquals("a,\"b,c\",", Csv.row("a", "b,c", null));
    }
}
