package com.foodapp.servlet;

import com.foodapp.dao.UserDao;
import com.foodapp.model.User;
import com.foodapp.util.JsonUtil;
import com.foodapp.util.PasswordUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/**
 * Handles:
 *   POST /api/auth/register
 *   POST /api/auth/login
 *   POST /api/auth/logout
 *   GET  /api/auth/me       (returns current logged-in user, or 401)
 *
 * Uses HttpSession (container-managed, cookie-based) instead of JWT.
 */
@WebServlet(urlPatterns = {"/api/auth/register", "/api/auth/login", "/api/auth/logout", "/api/auth/me"})
public class AuthServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getServletPath();
        try {
            if (path.endsWith("/register")) {
                handleRegister(req, resp);
            } else if (path.endsWith("/login")) {
                handleLogin(req, resp);
            } else if (path.endsWith("/logout")) {
                handleLogout(req, resp);
            } else {
                JsonUtil.writeError(resp, 404, "Not found");
            }
        } catch (SQLException e) {
            JsonUtil.writeError(resp, 500, "Database error: " + e.getMessage());
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (req.getServletPath().endsWith("/me")) {
            HttpSession session = req.getSession(false);
            if (session == null || session.getAttribute("userId") == null) {
                JsonUtil.writeError(resp, 401, "Not logged in");
                return;
            }
            try {
                User u = userDao.findById((int) session.getAttribute("userId"));
                JsonUtil.writeJson(resp, 200, publicView(u));
            } catch (SQLException e) {
                JsonUtil.writeError(resp, 500, "Database error: " + e.getMessage());
            }
        } else {
            JsonUtil.writeError(resp, 404, "Not found");
        }
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp)
            throws IOException, SQLException {
        RegisterRequest body = JsonUtil.readBody(req, RegisterRequest.class);
        if (body == null || isBlank(body.name) || isBlank(body.email) || isBlank(body.password)) {
            JsonUtil.writeError(resp, 400, "name, email and password are required");
            return;
        }
        String hash = PasswordUtil.hash(body.password);
        int newId = userDao.createUser(body.name, body.email, hash);
        if (newId == -1) {
            JsonUtil.writeError(resp, 409, "Email already registered");
            return;
        }
        User created = userDao.findById(newId);
        HttpSession session = req.getSession(true);
        session.setAttribute("userId", created.getId());
        session.setAttribute("role", created.getRole());
        JsonUtil.writeJson(resp, 201, publicView(created));
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp)
            throws IOException, SQLException {
        LoginRequest body = JsonUtil.readBody(req, LoginRequest.class);
        if (body == null || isBlank(body.email) || isBlank(body.password)) {
            JsonUtil.writeError(resp, 400, "email and password are required");
            return;
        }
        User u = userDao.findByEmail(body.email);
        if (u == null || !PasswordUtil.verify(body.password, u.getPasswordHash())) {
            JsonUtil.writeError(resp, 401, "Invalid email or password");
            return;
        }
        HttpSession session = req.getSession(true);
        session.setAttribute("userId", u.getId());
        session.setAttribute("role", u.getRole());
        JsonUtil.writeJson(resp, 200, publicView(u));
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) session.invalidate();
        JsonUtil.writeJson(resp, 200, new Object() {
            public final String message = "Logged out";
        });
    }

    /** Strips the password hash before sending user data to the client. */
    private Object publicView(User u) {
        return new Object() {
            public final int id = u.getId();
            public final String name = u.getName();
            public final String email = u.getEmail();
            public final String role = u.getRole();
        };
    }

    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }

    private static class RegisterRequest {
        String name, email, password;
    }

    private static class LoginRequest {
        String email, password;
    }
}
