package com.foodapp.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Wraps BCrypt so servlets/DAOs never handle raw hashing logic directly.
 */
public class PasswordUtil {

    public static String hash(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(12));
    }

    public static boolean verify(String plainPassword, String hashedPassword) {
        return BCrypt.checkpw(plainPassword, hashedPassword);
    }
}
