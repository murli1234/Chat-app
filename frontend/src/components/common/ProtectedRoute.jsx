import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

export const ProtectedRoute = ({ children }) => {
  const { user, token, loading } = useAuth();
  
  if (loading) {
    return (
      <div style={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#0f172a', fontFamily: 'sans-serif' }}>
        Loading...
      </div>
    );
  }
  if (!token || !user) return <Navigate to="/login" replace />;
  
  return children;
};
