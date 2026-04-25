import React from 'react';
import { useAuth } from '../../context/AuthContext';
import LogoutButton from '../auth/LogoutButton';

/**
 * Top navigation bar — shows app title, logged-in user, and logout button.
 * Visible on all authenticated pages.
 */
function Navbar() {
  const { auth } = useAuth();
  return (
    <nav style={{ background: '#000', color: '#fff', padding: '12px 24px',
                  display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
      <strong>Smart Disaster Response MIS</strong>
      <span>{auth?.fullName} &nbsp;|&nbsp; {auth?.role}</span>
      <LogoutButton />
    </nav>
  );
}

export default Navbar;
