package com.employeehrm.service;

import java.security.SecureRandom;

/** Such as k7pm-x3qd-9war-h5tn. */
public final class TemporaryPassword {
    private static final String LETTERS = "abcdefghjkmnpqrstuvwxyz23456789"; // none that look alike
    private static final SecureRandom RANDOM = new SecureRandom();

    private TemporaryPassword() {}

    public static String next() {
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) password.append('-');
            password.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
        }
        return password.toString();
    }
}
