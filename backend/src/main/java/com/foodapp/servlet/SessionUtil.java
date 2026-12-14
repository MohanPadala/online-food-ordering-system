package com.foodapp.servlet;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Small shared helper so every servlet checks "is someone logged in, and
 * are they allowed here" the same way, instead of duplicating session logic.
 */
public class SessionUtil {

    public static Integer getLoggedInUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) return null;
        return (Integer) session.getAttribute("userId");
    }

    public static String getLoggedInRole(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) return null;
        return (String) session.getAttribute("role");
    }

    public static boolean isStaff(HttpServletRequest req) {
        return "STAFF".equals(getLoggedInRole(req));
    }
}
