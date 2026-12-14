import axios from 'axios';

// Base URL of the Java Servlet backend (adjust if your Tomcat context path differs)
const BASE_URL = 'http://localhost:8080/food-ordering-backend/api';

const api = axios.create({
  baseURL: BASE_URL,
  withCredentials: true, // IMPORTANT: sends the JSESSIONID cookie with every request
  headers: { 'Content-Type': 'application/json' },
});

// ---- Auth ----
export const registerUser = (name, email, password) =>
  api.post('/auth/register', { name, email, password });

export const loginUser = (email, password) =>
  api.post('/auth/login', { email, password });

export const logoutUser = () => api.post('/auth/logout');

export const fetchCurrentUser = () => api.get('/auth/me');

// ---- Menu ----
export const fetchMenu = () => api.get('/menu');

// ---- Cart ----
export const fetchCart = () => api.get('/cart');

export const addToCart = (menuItemId, quantity = 1) =>
  api.post('/cart', { menuItemId, quantity });

export const updateCartQuantity = (menuItemId, quantity) =>
  api.put('/cart', { menuItemId, quantity });

export const removeFromCart = (menuItemId) =>
  api.delete('/cart', { params: { menuItemId } });

// ---- Orders ----
export const placeOrder = () => api.post('/orders');

export const fetchMyOrders = () => api.get('/orders');

export const fetchAllOrders = () => api.get('/orders?all=true');

export const advanceOrderStatus = (orderId, status) =>
  api.put(`/orders/${orderId}/status`, { status });

export default api;
