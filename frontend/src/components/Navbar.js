import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

export default function Navbar() {
  const { user, logout } = useAuth();
  const { cartCount, clearLocalCart } = useCart();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    clearLocalCart();
    navigate('/login');
  };

  return (
    <nav style={styles.nav}>
      <Link to="/" style={styles.brand}>🍔 FoodApp</Link>
      <div style={styles.links}>
        <Link to="/" style={styles.link}>Menu</Link>
        {user && (
          <>
            <Link to="/cart" style={styles.link}>Cart ({cartCount})</Link>
            <Link to="/orders" style={styles.link}>My Orders</Link>
            {user.role === 'STAFF' && (
              <Link to="/staff" style={styles.link}>Staff Panel</Link>
            )}
          </>
        )}
        {user ? (
          <>
            <span style={styles.userLabel}>Hi, {user.name}</span>
            <button onClick={handleLogout} style={styles.button}>Logout</button>
          </>
        ) : (
          <>
            <Link to="/login" style={styles.link}>Login</Link>
            <Link to="/register" style={styles.link}>Register</Link>
          </>
        )}
      </div>
    </nav>
  );
}

const styles = {
  nav: {
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: '12px 24px',
    background: '#1f2937',
    color: '#fff',
  },
  brand: { color: '#fff', fontWeight: 'bold', fontSize: '20px', textDecoration: 'none' },
  links: { display: 'flex', alignItems: 'center', gap: '16px' },
  link: { color: '#e5e7eb', textDecoration: 'none' },
  userLabel: { color: '#9ca3af', fontSize: '14px' },
  button: {
    background: '#ef4444',
    color: '#fff',
    border: 'none',
    padding: '6px 12px',
    borderRadius: '6px',
    cursor: 'pointer',
  },
};
