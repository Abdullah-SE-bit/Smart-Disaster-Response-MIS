import React from 'react';
import { Link } from 'react-router-dom';
import LogoutButton from '../auth/LogoutButton';
import { useAuth } from '../../context/AuthContext';
import { getDefaultRouteForRole, ROLE_LABELS } from '../../utils/roleHelpers';

function Navbar() {
  const { auth } = useAuth();

  return (
    <nav
      style={{
        background: 'linear-gradient(135deg, #0f172a 0%, #1d4ed8 100%)',
        color: '#f8fafc',
        padding: '18px 28px',
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
        gap: 16
      }}
    >
      <div>
        <Link
          to={getDefaultRouteForRole(auth?.role)}
          style={{ color: '#f8fafc', textDecoration: 'none', fontWeight: 700, letterSpacing: '0.03em' }}
        >
          DRDB Disaster Response MIS
        </Link>
        <div style={{ fontSize: 12, color: '#bfdbfe', marginTop: 4 }}>
          Incident operations, protected access, and administrative control
        </div>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
        <div style={{ textAlign: 'right' }}>
          <div style={{ fontWeight: 600 }}>{auth?.fullName}</div>
          <div style={{ fontSize: 12, color: '#dbeafe' }}>{ROLE_LABELS[auth?.role] || auth?.role}</div>
        </div>
        <LogoutButton />
      </div>
    </nav>
  );
}

export default Navbar;
