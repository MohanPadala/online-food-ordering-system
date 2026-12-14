package com.foodapp.servlet;

import com.foodapp.dao.CartDao;
import com.foodapp.util.JsonUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

/**
 * GET    /api/cart               -> current user's cart
 * POST   /api/cart                { menuItemId, quantity }  -> add/increment
 * PUT    /api/cart                { menuItemId, quantity }  -> set exact quantity
 * DELETE /api/cart?menuItemId=5  -> remove one item
 *
 * All operations require a logged-in session.
 */
@WebServlet("/api/cart")
public class CartServlet extends HttpServlet {

    private final CartDao cartDao = new CartDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer userId = SessionUtil.getLoggedInUserId(req);
        if (userId == null) {
            JsonUtil.writeError(resp, 401, "Login required");
            return;
        }
        try {
            JsonUtil.writeJson(resp, 200, cartDao.getCartForUser(userId));
        } catch (SQLException e) {
            JsonUtil.writeError(resp, 500, "Database error: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer userId = SessionUtil.getLoggedInUserId(req);
        if (userId == null) {
            JsonUtil.writeError(resp, 401, "Login required");
            return;
        }
        CartRequest body = JsonUtil.readBody(req, CartRequest.class);
        if (body == null || body.menuItemId <= 0 || body.quantity <= 0) {
            JsonUtil.writeError(resp, 400, "menuItemId and a positive quantity are required");
            return;
        }
        try {
            cartDao.addOrIncrement(userId, body.menuItemId, body.quantity);
            JsonUtil.writeJson(resp, 200, cartDao.getCartForUser(userId));
        } catch (SQLException e) {
            JsonUtil.writeError(resp, 500, "Database error: " + e.getMessage());
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer userId = SessionUtil.getLoggedInUserId(req);
        if (userId == null) {
            JsonUtil.writeError(resp, 401, "Login required");
            return;
        }
        CartRequest body = JsonUtil.readBody(req, CartRequest.class);
        if (body == null || body.menuItemId <= 0 || body.quantity < 0) {
            JsonUtil.writeError(resp, 400, "menuItemId and a non-negative quantity are required");
            return;
        }
        try {
            if (body.quantity == 0) {
                cartDao.removeItem(userId, body.menuItemId);
            } else {
                cartDao.updateQuantity(userId, body.menuItemId, body.quantity);
            }
            JsonUtil.writeJson(resp, 200, cartDao.getCartForUser(userId));
        } catch (SQLException e) {
            JsonUtil.writeError(resp, 500, "Database error: " + e.getMessage());
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer userId = SessionUtil.getLoggedInUserId(req);
        if (userId == null) {
            JsonUtil.writeError(resp, 401, "Login required");
            return;
        }
        String param = req.getParameter("menuItemId");
        if (param == null) {
            JsonUtil.writeError(resp, 400, "menuItemId query param is required");
            return;
        }
        try {
            int menuItemId = Integer.parseInt(param);
            cartDao.removeItem(userId, menuItemId);
            JsonUtil.writeJson(resp, 200, cartDao.getCartForUser(userId));
        } catch (NumberFormatException nfe) {
            JsonUtil.writeError(resp, 400, "menuItemId must be a number");
        } catch (SQLException e) {
            JsonUtil.writeError(resp, 500, "Database error: " + e.getMessage());
        }
    }

    private static class CartRequest {
        int menuItemId;
        int quantity;
    }
}
