import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { logout as logoutApi } from '../../services/authService';

/**
 * UC-02: Logout Button
 * Calls logout API to blacklist the token, then clears local session.
 */
function LogoutButton() {
  const { logout } = useAuth();
  const navigate   = useNavigate();

  const handleLogout = async () => {
    try { await logoutApi(); } catch { /* ignore network errors */ }
    logout();
    navigate('/login');
  };

  return <button onClick={handleLogout}>Logout</button>;
}

export default LogoutButton;
