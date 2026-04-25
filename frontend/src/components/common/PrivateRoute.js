import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

/**
 * UC-30: Role-Based Route Guard.
 * Redirects to /login if not authenticated.
 * Redirects to /login if the user's role is not in the allowed roles list.
 */
function PrivateRoute({ children, roles }) {
  const { auth } = useAuth();
  if (!auth) return <Navigate to="/login" />;
  if (roles && !roles.includes(auth.role)) return <Navigate to="/login" />;
  return children;
}

export default PrivateRoute;
