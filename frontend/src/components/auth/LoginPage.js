import React, { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { login as loginApi } from '../../services/authService';
import { useAuth } from '../../context/AuthContext';
import { getErrorMessage } from '../../utils/apiErrors';
import { getDefaultRouteForRole } from '../../utils/roleHelpers';

function LoginPage() {
  const [form, setForm] = useState({ username: '', password: '' });
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const { auth, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  if (auth) {
    return <Navigate to={getDefaultRouteForRole(auth.role)} replace />;
  }

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    setSubmitting(true);

    try {
      const response = await loginApi(form);
      const nextAuth = login(response.data);

      const fallbackRoute = getDefaultRouteForRole(nextAuth.role);
      const target = location.state?.from || fallbackRoute;
      navigate(target, { replace: true });
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Invalid username or password.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      style={{
        minHeight: '100vh',
        background: 'radial-gradient(circle at top, rgba(96, 165, 250, 0.18) 0%, var(--bg) 42%, var(--bg) 100%)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: 24
      }}
    >
      <div
        style={{
          width: '100%',
          maxWidth: 960,
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
          gap: 24
        }}
      >
        <section
          style={{
            background: 'linear-gradient(145deg, #0f172a 0%, #1e3a8a 58%, #0284c7 100%)',
            color: '#f8fafc',
            borderRadius: 28,
            padding: 36,
            boxShadow: '0 30px 80px rgba(15, 23, 42, 0.22)'
          }}
        >
          <div style={{ fontSize: 13, letterSpacing: '0.18em', textTransform: 'uppercase', color: '#93c5fd' }}>
            DRDB
          </div>
          <h1 style={{ fontSize: 'clamp(2.2rem, 5vw, 3.6rem)', lineHeight: 1.02, margin: '14px 0 18px' }}>
            Disaster Response
            <br />
            Management Information System
          </h1>
          <p style={{ maxWidth: 520, lineHeight: 1.7, color: '#dbeafe', marginBottom: 26 }}>
            Phase 1 secures the platform with JWT-based login, role-based access control,
            password hashing, token blacklisting, and administrative user management.
          </p>
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))',
              gap: 14
            }}
          >
            {[
              'UC-30 Role-based access',
              'UC-31 Password protection',
              'UC-01 Secure login',
              'UC-02 Token logout',
              'UC-03 User administration'
            ].map((item) => (
              <div
                key={item}
                style={{
                  border: '1px solid rgba(191, 219, 254, 0.22)',
                  borderRadius: 18,
                  padding: '14px 16px',
                  background: 'rgba(15, 23, 42, 0.18)',
                  backdropFilter: 'blur(8px)'
                }}
              >
                {item}
              </div>
            ))}
          </div>
        </section>

        <section
          style={{
            background: 'var(--surface)',
            borderRadius: 28,
            padding: 32,
            boxShadow: '0 24px 60px rgba(15, 23, 42, 0.12)'
          }}
        >
          <div style={{ marginBottom: 22 }}>
            <h2 style={{ margin: 0, fontSize: 28, color: 'var(--text)' }}>Sign in</h2>
            <p style={{ margin: '10px 0 0', color: 'var(--muted)', lineHeight: 1.6 }}>
              Use the bootstrap administrator credentials configured in{' '}
              <code>backend/src/main/resources/application.properties</code>
              {' '}on first startup.
            </p>
          </div>

          {error && (
            <div
              style={{
                background: '#fee2e2',
                color: '#991b1b',
                borderRadius: 14,
                padding: '12px 14px',
                marginBottom: 18
              }}
            >
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit}>
            <label style={{ display: 'block', marginBottom: 16 }}>
              <span style={{ display: 'block', marginBottom: 8, color: 'var(--text)', fontWeight: 600 }}>Username</span>
              <input
                name="username"
                value={form.username}
                onChange={handleChange}
                autoComplete="username"
                required
                style={{
                  width: '100%',
                  border: '1px solid var(--border)',
                  borderRadius: 14,
                  padding: '14px 16px',
                  fontSize: 16,
                  background: 'var(--surface)',
                  color: 'var(--text)'
                }}
              />
            </label>

            <label style={{ display: 'block', marginBottom: 22 }}>
              <span style={{ display: 'block', marginBottom: 8, color: 'var(--text)', fontWeight: 600 }}>Password</span>
              <input
                type="password"
                name="password"
                value={form.password}
                onChange={handleChange}
                autoComplete="current-password"
                required
                style={{
                  width: '100%',
                  border: '1px solid var(--border)',
                  borderRadius: 14,
                  padding: '14px 16px',
                  fontSize: 16,
                  background: 'var(--surface)',
                  color: 'var(--text)'
                }}
              />
            </label>

            <button
              type="submit"
              disabled={submitting}
              style={{
                width: '100%',
                border: 0,
                borderRadius: 14,
                padding: '14px 18px',
                background: 'linear-gradient(135deg, #1d4ed8 0%, #0f172a 100%)',
                color: '#f8fafc',
                fontSize: 16,
                fontWeight: 700,
                cursor: submitting ? 'wait' : 'pointer'
              }}
            >
              {submitting ? 'Signing in...' : 'Login'}
            </button>
          </form>
        </section>
      </div>
    </div>
  );
}

export default LoginPage;
