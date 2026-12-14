import React, { useEffect, useState } from 'react';
import { useCart } from '../context/CartContext';
import { placeOrder } from '../api/api';
import { useNavigate } from 'react-router-dom';

export default function Cart() {
  const { cartItems, refreshCart, updateQuantity, removeItem, cartTotal, clearLocalCart } = useCart();
  const [placing, setPlacing] = useState(false);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  useEffect(() => {
    refreshCart();
  }, [refreshCart]);

  const handleCheckout = async () => {
    setPlacing(true);
    setError('');
    try {
      const res = await placeOrder();
      clearLocalCart();
      navigate('/orders', { state: { justPlacedOrderId: res.data.id } });
    } catch (err) {
      setError(err.response?.data?.error || 'Checkout failed');
    } finally {
      setPlacing(false);
    }
  };

  if (cartItems.length === 0) {
    return <p style={{ padding: 24 }}>Your cart is empty. Go add something tasty from the menu!</p>;
  }

  return (
    <div style={{ padding: 24, maxWidth: 700, margin: '0 auto' }}>
      <h2>Your Cart</h2>
      {cartItems.map((item) => (
        <div key={item.id} style={rowStyle}>
          <div>
            <strong>{item.itemName}</strong>
            <div style={{ fontSize: 14, color: '#6b7280' }}>₹{Number(item.price).toFixed(2)} each</div>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <button onClick={() => updateQuantity(item.menuItemId, item.quantity - 1)} style={qtyBtn}>-</button>
            <span>{item.quantity}</span>
            <button onClick={() => updateQuantity(item.menuItemId, item.quantity + 1)} style={qtyBtn}>+</button>
            <button onClick={() => removeItem(item.menuItemId)} style={removeBtn}>Remove</button>
          </div>
        </div>
      ))}
      <div style={{ marginTop: 24, textAlign: 'right' }}>
        <h3>Total: ₹{cartTotal.toFixed(2)}</h3>
        {error && <p style={{ color: 'red' }}>{error}</p>}
        <button onClick={handleCheckout} disabled={placing} style={checkoutBtn}>
          {placing ? 'Placing order...' : 'Place Order'}
        </button>
      </div>
    </div>
  );
}

const rowStyle = {
  display: 'flex',
  justifyContent: 'space-between',
  alignItems: 'center',
  padding: '12px 0',
  borderBottom: '1px solid #e5e7eb',
};
const qtyBtn = { width: 28, height: 28, border: '1px solid #d1d5db', background: '#fff', borderRadius: 4, cursor: 'pointer' };
const removeBtn = { color: '#ef4444', background: 'none', border: 'none', cursor: 'pointer' };
const checkoutBtn = { background: '#16a34a', color: '#fff', border: 'none', padding: '10px 20px', borderRadius: 6, cursor: 'pointer', fontSize: 16 };
