import React, { useEffect, useState } from 'react';
import { fetchMenu } from '../api/api';
import { useCart } from '../context/CartContext';
import { useAuth } from '../context/AuthContext';
import { useNavigate } from 'react-router-dom';

export default function Menu() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const { addItem } = useCart();
  const { user } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    fetchMenu()
      .then((res) => setItems(res.data))
      .finally(() => setLoading(false));
  }, []);

  const handleAdd = async (menuItemId) => {
    if (!user) {
      navigate('/login');
      return;
    }
    await addItem(menuItemId, 1);
  };

  if (loading) return <p style={{ padding: 24 }}>Loading menu...</p>;

  // Group items by category so the page reads like a real menu
  const grouped = items.reduce((acc, item) => {
    (acc[item.category] = acc[item.category] || []).push(item);
    return acc;
  }, {});

  return (
    <div style={{ padding: 24, maxWidth: 900, margin: '0 auto' }}>
      <h2>Menu</h2>
      {Object.entries(grouped).map(([category, categoryItems]) => (
        <div key={category} style={{ marginBottom: 32 }}>
          <h3 style={{ borderBottom: '2px solid #e5e7eb', paddingBottom: 8 }}>{category}</h3>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(250px, 1fr))', gap: 16 }}>
            {categoryItems.map((item) => (
              <div key={item.id} style={cardStyle}>
                <h4 style={{ margin: '0 0 8px' }}>{item.name}</h4>
                <p style={{ fontSize: 14, color: '#6b7280', minHeight: 40 }}>{item.description}</p>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <strong>₹{Number(item.price).toFixed(2)}</strong>
                  <button onClick={() => handleAdd(item.id)} style={buttonStyle}>Add to Cart</button>
                </div>
              </div>
            ))}
          </div>
        </div>
      ))}
    </div>
  );
}

const cardStyle = {
  border: '1px solid #e5e7eb',
  borderRadius: 8,
  padding: 16,
  background: '#fff',
};
const buttonStyle = {
  background: '#16a34a',
  color: '#fff',
  border: 'none',
  padding: '8px 12px',
  borderRadius: 6,
  cursor: 'pointer',
};
