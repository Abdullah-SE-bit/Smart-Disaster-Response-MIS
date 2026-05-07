import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { logout as logoutApi } from '../../services/authService';
import { useAuth } from '../../context/AuthContext';

function LogoutButton() {
  const { logout } = useAuth();
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);

  const handleLogout = async () => {
    setBusy(true);
    try {
      await logoutApi();
    } catch {
      // Client-side logout should still proceed if the token has already expired.
    } finally {
      logout();
      navigate('/login', { replace: true });
      setBusy(false);
    }
  };

  return (
    <button
      type="button"
      onClick={handleLogout}
      disabled={busy}
      style={{
        border: '1px solid rgba(255,255,255,0.35)',
        background: 'rgba(255,255,255,0.08)',
        color: 'var(--nav-text)',
        borderRadius: 999,
        padding: '10px 16px',
        cursor: busy ? 'wait' : 'pointer'
      }}
    >
      {busy ? 'Signing out...' : 'Logout'}
    </button>
  );
}

export default LogoutButton;
