import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

/**
 * Wraps a page that requires login. If requireStaff is true, also requires
 * the STAFF role (used for the order-status management panel).
 */
export default function ProtectedRoute({ children, requireStaff = false }) {
  const { user, loading } = useAuth();

  if (loading) return <p style={{ padding: 24 }}>Loading...</p>;
  if (!user) return <Navigate to="/login" replace />;
  if (requireStaff && user.role !== 'STAFF') return <Navigate to="/" replace />;

  return children;
}
