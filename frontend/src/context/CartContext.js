import React, { createContext, useContext, useState, useCallback } from 'react';
import { fetchCart, addToCart, updateCartQuantity, removeFromCart } from '../api/api';

const CartContext = createContext(null);

export function CartProvider({ children }) {
  const [cartItems, setCartItems] = useState([]);

  const refreshCart = useCallback(async () => {
    try {
      const res = await fetchCart();
      setCartItems(res.data);
    } catch {
      setCartItems([]); // e.g. not logged in yet
    }
  }, []);

  const addItem = async (menuItemId, quantity = 1) => {
    const res = await addToCart(menuItemId, quantity);
    setCartItems(res.data);
  };

  const updateQuantity = async (menuItemId, quantity) => {
    const res = await updateCartQuantity(menuItemId, quantity);
    setCartItems(res.data);
  };

  const removeItem = async (menuItemId) => {
    const res = await removeFromCart(menuItemId);
    setCartItems(res.data);
  };

  const clearLocalCart = () => setCartItems([]);

  const cartTotal = cartItems.reduce(
    (sum, item) => sum + Number(item.price) * item.quantity,
    0
  );

  const cartCount = cartItems.reduce((sum, item) => sum + item.quantity, 0);

  return (
    <CartContext.Provider
      value={{
        cartItems,
        refreshCart,
        addItem,
        updateQuantity,
        removeItem,
        clearLocalCart,
        cartTotal,
        cartCount,
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  return useContext(CartContext);
}
