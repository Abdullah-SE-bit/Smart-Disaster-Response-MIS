import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import PrivateRoute from './components/common/PrivateRoute';
import LoginPage from './components/auth/LoginPage';
import AdminDashboard from './pages/AdminDashboard';
import OperatorDashboard from './pages/OperatorDashboard';
import FieldOfficerDashboard from './pages/FieldOfficerDashboard';
import WarehouseManagerDashboard from './pages/WarehouseManagerDashboard';
import FinanceOfficerDashboard from './pages/FinanceOfficerDashboard';

/**
 * Root component — sets up AuthProvider and React Router.
 * PrivateRoute enforces role-based access on each dashboard route.
 */
function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/admin"     element={<PrivateRoute roles={['ADMIN']}><AdminDashboard /></PrivateRoute>} />
          <Route path="/operator"  element={<PrivateRoute roles={['OPERATOR','ADMIN']}><OperatorDashboard /></PrivateRoute>} />
          <Route path="/field"     element={<PrivateRoute roles={['FIELD_OFFICER','ADMIN']}><FieldOfficerDashboard /></PrivateRoute>} />
          <Route path="/warehouse" element={<PrivateRoute roles={['WAREHOUSE_MANAGER','ADMIN']}><WarehouseManagerDashboard /></PrivateRoute>} />
          <Route path="/finance"   element={<PrivateRoute roles={['FINANCE_OFFICER','ADMIN']}><FinanceOfficerDashboard /></PrivateRoute>} />
          <Route path="*" element={<Navigate to="/login" />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
