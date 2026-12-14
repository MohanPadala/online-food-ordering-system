import React, { useEffect, useState, useCallback } from 'react';
import { fetchMyOrders } from '../api/api';

const STATUS_STEPS = ['PENDING', 'PREPARING', 'OUT_FOR_DELIVERY', 'DELIVERED'];

const STATUS_COLORS = {
  PENDING: '#f59e0b',
  PREPARING: '#3b82f6',
  OUT_FOR_DELIVERY: '#8b5cf6',
  DELIVERED: '#16a34a',
  CANCELLED: '#ef4444',
};

export default function Orders() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);

  const loadOrders = useCallback(() => {
    fetchMyOrders()
      .then((res) => setOrders(res.data))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    loadOrders();
    // Simple polling every 5s so status updates made by staff show up
    // without needing WebSockets - good enough for a learning project.
    const interval = setInterval(loadOrders, 5000);
    return () => clearInterval(interval);
  }, [loadOrders]);

  if (loading) return <p style={{ padding: 24 }}>Loading orders...</p>;
  if (orders.length === 0) return <p style={{ padding: 24 }}>You haven't placed any orders yet.</p>;

  return (
    <div style={{ padding: 24, maxWidth: 800, margin: '0 auto' }}>
      <h2>My Orders</h2>
      {orders.map((order) => (
        <div key={order.id} style={cardStyle}>
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <strong>Order #{order.id}</strong>
            <span>₹{Number(order.totalAmount).toFixed(2)}</span>
          </div>
          <div style={{ fontSize: 13, color: '#6b7280', margin: '4px 0 12px' }}>
            {new Date(order.createdAt).toLocaleString()}
          </div>

          {order.status === 'CANCELLED' ? (
            <span style={{ color: STATUS_COLORS.CANCELLED, fontWeight: 'bold' }}>Cancelled</span>
          ) : (
            <div style={{ display: 'flex', gap: 4 }}>
              {STATUS_STEPS.map((step) => {
                const reached = STATUS_STEPS.indexOf(step) <= STATUS_STEPS.indexOf(order.status);
                return (
                  <div key={step} style={{ flex: 1, textAlign: 'center' }}>
                    <div
                      style={{
                        height: 6,
                        borderRadius: 3,
                        background: reached ? STATUS_COLORS[order.status] : '#e5e7eb',
                        marginBottom: 4,
                      }}
                    />
                    <span style={{ fontSize: 11, color: reached ? '#111827' : '#9ca3af' }}>
                      {step.replace(/_/g, ' ')}
                    </span>
                  </div>
                );
              })}
            </div>
          )}

          <details style={{ marginTop: 12 }}>
            <summary style={{ cursor: 'pointer', fontSize: 14 }}>Items</summary>
            <ul style={{ margin: '8px 0 0', paddingLeft: 20 }}>
              {order.items.map((it) => (
                <li key={it.id} style={{ fontSize: 14 }}>
                  {it.itemName} × {it.quantity} — ₹{Number(it.priceAtOrderTime).toFixed(2)} each
                </li>
              ))}
            </ul>
          </details>
        </div>
      ))}
    </div>
  );
}

const cardStyle = {
  border: '1px solid #e5e7eb',
  borderRadius: 8,
  padding: 16,
  marginBottom: 16,
  background: '#fff',
};
