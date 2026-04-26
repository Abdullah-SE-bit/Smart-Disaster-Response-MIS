import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { getDefaultRouteForRole } from '../../utils/roleHelpers';

function PrivateRoute({ children, roles }) {
  const { auth } = useAuth();
  const location = useLocation();

  if (!auth) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  if (roles && !roles.includes(auth.role)) {
    return <Navigate to={getDefaultRouteForRole(auth.role)} replace />;
  }

  return children;
}

export default PrivateRoute;
