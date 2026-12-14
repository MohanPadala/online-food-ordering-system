package com.foodapp.servlet;

import com.foodapp.dao.MenuDao;
import com.foodapp.util.JsonUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

/**
 * GET /api/menu -> list all available menu items.
 * Public endpoint - no login required to browse the menu.
 */
@WebServlet("/api/menu")
public class MenuServlet extends HttpServlet {

    private final MenuDao menuDao = new MenuDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            JsonUtil.writeJson(resp, 200, menuDao.findAllAvailable());
        } catch (SQLException e) {
            JsonUtil.writeError(resp, 500, "Database error: " + e.getMessage());
        }
    }
}
