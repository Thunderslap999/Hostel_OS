package com.mahedi;

/** Input rules shared by every form, kept in one place so they can be unit-tested. */
public final class Validator {
    private Validator() {}

    public static final int MAX_CREDITS = 200;

    // DIU IDs look like 251-15-577; demo data and newer batches use 4-5 digit serials
    public static boolean isValidStudentId(String id) {
        return id != null && id.matches("^\\d{3}-\\d{2}-\\d{3,5}$");
    }

    // Letters plus the punctuation real names use: "Md. Mahedi Hassan", "O'Neil", "Rahman-Khan"
    public static boolean isValidName(String name) {
        return name != null && name.matches("^[A-Za-z][A-Za-z .'-]{1,59}$");
    }

    // Returns the credits, or -1 when the text is not a whole number from 0 to MAX_CREDITS
    public static int parseCredits(String text) {
        if (text == null) return -1;
        try {
            int credits = Integer.parseInt(text.trim());
            return (credits >= 0 && credits <= MAX_CREDITS) ? credits : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // e.g. NB-211, AB4-502, 305
    public static boolean isValidRoomNumber(String room) {
        return room != null && room.matches("^[A-Za-z0-9]{1,6}(-[A-Za-z0-9]{1,6})?$");
    }

    // Bangladeshi mobile: 01XXXXXXXXX, optionally with +88 / 88 prefix
    public static boolean isValidPhone(String phone) {
        return phone != null && phone.replaceAll("[\\s-]", "").matches("^(\\+?88)?01[3-9]\\d{8}$");
    }

    public static boolean isValidUsername(String username) {
        return username != null && username.matches("^[A-Za-z0-9_.]{3,30}$");
    }

    public static boolean isStrongEnough(String password) {
        return password != null && password.length() >= 6;
    }
}
