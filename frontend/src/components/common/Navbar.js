import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import LogoutButton from '../auth/LogoutButton';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';
import { getDefaultRouteForRole, ROLE_LABELS } from '../../utils/roleHelpers';

function Navbar() {
  const { auth } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const location = useLocation();
  const isAdmin = auth?.role === 'ADMIN';

  const adminTabs = [
    { label: 'Admin', path: '/admin' },
    { label: 'Operator', path: '/operator' },
    { label: 'Field', path: '/field' },
    { label: 'Warehouse', path: '/warehouse' },
    { label: 'Finance', path: '/finance' }
  ];

  return (
    <nav
      style={{
        background: 'linear-gradient(135deg, var(--nav-grad-1) 0%, var(--nav-grad-2) 100%)',
        color: 'var(--nav-text)',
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
          style={{ color: 'var(--nav-text)', textDecoration: 'none', fontWeight: 700, letterSpacing: '0.03em' }}
        >
          DRDB Disaster Response MIS
        </Link>
        <div style={{ fontSize: 12, color: 'var(--nav-muted)', marginTop: 4 }}>
          Incident operations, protected access, and administrative control
        </div>

        {isAdmin && (
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 10 }}>
            {adminTabs.map((tab) => {
              const active = location.pathname === tab.path;
              return (
                <Link
                  key={tab.path}
                  to={tab.path}
                  style={{
                    textDecoration: 'none',
                    fontSize: 12,
                    fontWeight: 700,
                    letterSpacing: '0.08em',
                    textTransform: 'uppercase',
                    padding: '8px 10px',
                    borderRadius: 999,
                    border: active ? '1px solid rgba(255,255,255,0.55)' : '1px solid rgba(255,255,255,0.20)',
                    color: 'var(--nav-text)',
                    background: active ? 'rgba(255,255,255,0.14)' : 'rgba(255,255,255,0.06)'
                  }}
                >
                  {tab.label}
                </Link>
              );
            })}
          </div>
        )}
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
        <button
          type="button"
          onClick={toggleTheme}
          style={{
            border: '1px solid rgba(255,255,255,0.28)',
            background: 'rgba(255,255,255,0.10)',
            color: 'var(--nav-text)',
            borderRadius: 999,
            padding: '10px 12px',
            cursor: 'pointer',
            fontWeight: 700,
            letterSpacing: '0.04em'
          }}
          aria-label="Toggle dark mode"
          title="Toggle dark mode"
        >
          {theme === 'dark' ? 'Light' : 'Dark'}
        </button>
        <div style={{ textAlign: 'right' }}>
          <div style={{ fontWeight: 600 }}>{auth?.fullName}</div>
          <div style={{ fontSize: 12, color: 'rgba(219,234,254,0.92)' }}>{ROLE_LABELS[auth?.role] || auth?.role}</div>
        </div>
        <LogoutButton />
      </div>
    </nav>
  );
}

export default Navbar;
