import React, { useEffect, useState, useCallback } from 'react';
import { fetchAllOrders, advanceOrderStatus } from '../api/api';

// Mirrors the backend's OrderDao.ALLOWED_TRANSITIONS so the UI only ever
// offers buttons for legal next steps - the server still re-validates.
const NEXT_STATUS = {
  PENDING: ['PREPARING', 'CANCELLED'],
  PREPARING: ['OUT_FOR_DELIVERY', 'CANCELLED'],
  OUT_FOR_DELIVERY: ['DELIVERED'],
  DELIVERED: [],
  CANCELLED: [],
};

export default function StaffPanel() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadOrders = useCallback(() => {
    fetchAllOrders()
      .then((res) => setOrders(res.data))
      .catch(() => setError('Could not load orders'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    loadOrders();
    const interval = setInterval(loadOrders, 5000);
    return () => clearInterval(interval);
  }, [loadOrders]);

  const handleAdvance = async (orderId, newStatus) => {
    try {
      await advanceOrderStatus(orderId, newStatus);
      loadOrders();
    } catch (err) {
      setError(err.response?.data?.error || 'Could not update status');
    }
  };

  if (loading) return <p style={{ padding: 24 }}>Loading orders...</p>;

  return (
    <div style={{ padding: 24, maxWidth: 900, margin: '0 auto' }}>
      <h2>Staff Panel — All Orders</h2>
      {error && <p style={{ color: 'red' }}>{error}</p>}
      <table style={{ width: '100%', borderCollapse: 'collapse' }}>
        <thead>
          <tr style={{ textAlign: 'left', borderBottom: '2px solid #e5e7eb' }}>
            <th style={th}>Order</th>
            <th style={th}>Total</th>
            <th style={th}>Status</th>
            <th style={th}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {orders.map((order) => (
            <tr key={order.id} style={{ borderBottom: '1px solid #f3f4f6' }}>
              <td style={td}>#{order.id}</td>
              <td style={td}>₹{Number(order.totalAmount).toFixed(2)}</td>
              <td style={td}>{order.status.replace(/_/g, ' ')}</td>
              <td style={td}>
                {NEXT_STATUS[order.status].map((next) => (
                  <button
                    key={next}
                    onClick={() => handleAdvance(order.id, next)}
                    style={{ ...actionBtn, marginRight: 6 }}
                  >
                    {next === 'CANCELLED' ? 'Cancel' : `Mark ${next.replace(/_/g, ' ')}`}
                  </button>
                ))}
                {NEXT_STATUS[order.status].length === 0 && <span style={{ color: '#9ca3af' }}>—</span>}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

const th = { padding: '8px 4px' };
const td = { padding: '8px 4px' };
const actionBtn = {
  background: '#1f2937',
  color: '#fff',
  border: 'none',
  padding: '6px 10px',
  borderRadius: 6,
  cursor: 'pointer',
  fontSize: 12,
};
