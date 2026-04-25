import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { login as loginApi } from '../../services/authService';

/**
 * UC-01: Login Page
 * Collects username and password, calls auth API, stores JWT, redirects to dashboard.
 */
function LoginPage() {
  const [form, setForm]   = useState({ username: '', password: '' });
  const [error, setError] = useState('');
  const { login }         = useAuth();
  const navigate          = useNavigate();

  const ROLE_ROUTES = {
    ADMIN: '/admin', OPERATOR: '/operator',
    FIELD_OFFICER: '/field', WAREHOUSE_MANAGER: '/warehouse', FINANCE_OFFICER: '/finance'
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const res = await loginApi(form);
      login(res.data);
      navigate(ROLE_ROUTES[res.data.role] || '/login');
    } catch {
      setError('Invalid username or password.');
    }
  };

  return (
    <div style={{ maxWidth: 360, margin: '120px auto', padding: 24, border: '1px solid #000' }}>
      <h2>Disaster Response MIS</h2>
      <p>Login</p>
      {error && <p style={{ color: 'red' }}>{error}</p>}
      <form onSubmit={handleSubmit}>
        <div><label>Username</label>
          <input value={form.username} onChange={e => setForm({...form, username: e.target.value})}
                 style={{ display: 'block', width: '100%', marginBottom: 12 }} />
        </div>
        <div><label>Password</label>
          <input type="password" value={form.password}
                 onChange={e => setForm({...form, password: e.target.value})}
                 style={{ display: 'block', width: '100%', marginBottom: 12 }} />
        </div>
        <button type="submit" style={{ width: '100%' }}>Login</button>
      </form>
    </div>
  );
}

export default LoginPage;
