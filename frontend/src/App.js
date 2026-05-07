import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import LoginPage from './components/auth/LoginPage';
import PrivateRoute from './components/common/PrivateRoute';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import AdminDashboard from './pages/AdminDashboard';
import FieldOfficerDashboard from './pages/FieldOfficerDashboard';
import FinanceOfficerDashboard from './pages/FinanceOfficerDashboard';
import OperatorDashboard from './pages/OperatorDashboard';
import WarehouseManagerDashboard from './pages/WarehouseManagerDashboard';
import { getDefaultRouteForRole } from './utils/roleHelpers';

function HomeRedirect() {
  const { auth } = useAuth();
  return <Navigate to={auth ? getDefaultRouteForRole(auth.role) : '/login'} replace />;
}

function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<HomeRedirect />} />
            <Route path="/login" element={<LoginPage />} />
            <Route
              path="/admin"
              element={(
                <PrivateRoute roles={['ADMIN']}>
                  <AdminDashboard />
                </PrivateRoute>
              )}
            />
            <Route
              path="/operator"
              element={(
                <PrivateRoute roles={['OPERATOR', 'ADMIN']}>
                  <OperatorDashboard />
                </PrivateRoute>
              )}
            />
            <Route
              path="/field"
              element={(
                <PrivateRoute roles={['FIELD_OFFICER', 'ADMIN']}>
                  <FieldOfficerDashboard />
                </PrivateRoute>
              )}
            />
            <Route
              path="/warehouse"
              element={(
                <PrivateRoute roles={['WAREHOUSE_MANAGER', 'ADMIN']}>
                  <WarehouseManagerDashboard />
                </PrivateRoute>
              )}
            />
            <Route
              path="/finance"
              element={(
                <PrivateRoute roles={['FINANCE_OFFICER', 'ADMIN']}>
                  <FinanceOfficerDashboard />
                </PrivateRoute>
              )}
            />
            <Route path="*" element={<HomeRedirect />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ThemeProvider>
  );
}

export default App;
