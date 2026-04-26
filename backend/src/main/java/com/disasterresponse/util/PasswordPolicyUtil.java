package com.disasterresponse.util;

/**
 * Shared password policy checks for phase-1 security requirements.
 */
public final class PasswordPolicyUtil {

    private PasswordPolicyUtil() {}

    public static boolean isValid(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }

        boolean hasDigit = false;

        for (char ch : password.toCharArray()) {
            if (Character.isDigit(ch)) {
                hasDigit = true;
            }
        }

        return hasDigit;
    }

    public static String getPolicyDescription() {
        return "Password must be at least 8 characters and include at least one number";
    }
}
