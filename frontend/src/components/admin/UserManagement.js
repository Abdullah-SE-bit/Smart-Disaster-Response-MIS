import React, { useEffect, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { useAuth } from '../../context/AuthContext';
import { createUser, deactivateUser, getAllUsers, updateUser } from '../../services/userService';
import { getErrorMessage } from '../../utils/apiErrors';
import { ROLE_LABELS, ROLES } from '../../utils/roleHelpers';

const EMPTY_FORM = {
  fullName: '',
  email: '',
  username: '',
  role: 'OPERATOR',
  temporaryPassword: ''
};

function UserManagement() {
  const { auth } = useAuth();
  const [users, setUsers] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingUserId, setEditingUserId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadUsers = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await getAllUsers();
      setUsers(response.data);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Failed to load user accounts.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadUsers();
  }, []);

  const resetForm = () => {
    setForm(EMPTY_FORM);
    setEditingUserId(null);
  };

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError('');
    setSuccess('');

    const payload = {
      fullName: form.fullName,
      email: form.email,
      username: form.username,
      role: form.role
    };

    try {
      if (editingUserId) {
        await updateUser(editingUserId, payload);
        setSuccess('User details updated.');
      } else {
        const response = await createUser({
          ...payload,
          temporaryPassword: form.temporaryPassword
        });
        const successParts = [
          `User account created successfully. User ID: ${response.data.userId}.`,
          response.data.onboardingMessage
        ];

        if (response.data.temporaryPassword) {
          successParts.push(`Temporary password: ${response.data.temporaryPassword}`);
        }

        setSuccess(successParts.filter(Boolean).join(' '));
      }

      resetForm();
      await loadUsers();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to save the user account.'));
    } finally {
      setSaving(false);
    }
  };

  const startEditing = (user) => {
    setSuccess('');
    setError('');
    setEditingUserId(user.userId);
    setForm({
      fullName: user.fullName,
      email: user.email,
      username: user.username,
      role: user.role,
      temporaryPassword: ''
    });
  };

  const handleDeactivate = async (user) => {
    const confirmed = window.confirm(`Deactivate ${user.fullName || user.username}?`);
    if (!confirmed) {
      return;
    }

    setError('');
    setSuccess('');

    try {
      await deactivateUser(user.userId);
      setSuccess('User account deactivated.');
      await loadUsers();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to deactivate the user account.'));
    }
  };

  const activeCount = users.filter((user) => user.active).length;

  return (
    <section
      style={{
        display: 'grid',
        gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
        gap: 24,
        alignItems: 'start'
      }}
    >
      <div
        style={{
          background: '#ffffff',
          borderRadius: 24,
          padding: 24,
          boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)'
        }}
      >
        <div style={{ marginBottom: 18 }}>
          <div style={{ fontSize: 12, letterSpacing: '0.14em', textTransform: 'uppercase', color: '#1d4ed8' }}>
            UC-03
          </div>
          <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>
            {editingUserId ? 'Edit user account' : 'Create user account'}
          </h3>
          <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
            Create accounts, assign roles, and deactivate access without exposing password hashes.
          </p>
        </div>

        <AlertBanner message={error} type="error" />
        <AlertBanner message={success} type="success" />

        <form onSubmit={handleSubmit}>
          <label style={{ display: 'block', marginBottom: 14 }}>
            <span style={{ display: 'block', marginBottom: 6, fontWeight: 600, color: '#0f172a' }}>Full name</span>
            <input
              name="fullName"
              value={form.fullName}
              onChange={handleChange}
              required
              style={inputStyle}
            />
          </label>

          <label style={{ display: 'block', marginBottom: 14 }}>
            <span style={{ display: 'block', marginBottom: 6, fontWeight: 600, color: '#0f172a' }}>Email</span>
            <input
              type="email"
              name="email"
              value={form.email}
              onChange={handleChange}
              required
              style={inputStyle}
            />
          </label>

          <label style={{ display: 'block', marginBottom: 14 }}>
            <span style={{ display: 'block', marginBottom: 6, fontWeight: 600, color: '#0f172a' }}>Username</span>
            <input
              name="username"
              value={form.username}
              onChange={handleChange}
              required
              style={inputStyle}
            />
          </label>

          <label style={{ display: 'block', marginBottom: 18 }}>
            <span style={{ display: 'block', marginBottom: 6, fontWeight: 600, color: '#0f172a' }}>Role</span>
            <select
              name="role"
              value={form.role}
              onChange={handleChange}
              style={inputStyle}
            >
              {ROLES.map((role) => (
                <option key={role} value={role}>
                  {ROLE_LABELS[role]}
                </option>
              ))}
            </select>
          </label>

          {!editingUserId && (
            <label style={{ display: 'block', marginBottom: 18 }}>
              <span style={{ display: 'block', marginBottom: 6, fontWeight: 600, color: '#0f172a' }}>
                Temporary password
              </span>
              <input
                type="password"
                name="temporaryPassword"
                value={form.temporaryPassword}
                onChange={handleChange}
                placeholder="Leave blank to auto-generate"
                style={inputStyle}
              />
              <div style={{ marginTop: 8, color: '#64748b', fontSize: 13, lineHeight: 1.5 }}>
                If provided, it must be at least 8 characters long and include a number. If left blank, the backend
                generates one. When SMTP is unavailable, the generated password is returned here once so you can share
                it securely with the user.
              </div>
            </label>
          )}

          <div style={{ display: 'flex', gap: 12 }}>
            <button type="submit" disabled={saving} style={primaryButtonStyle}>
              {saving ? 'Saving...' : editingUserId ? 'Update user' : 'Create user'}
            </button>
            {editingUserId && (
              <button type="button" onClick={resetForm} style={secondaryButtonStyle}>
                Cancel
              </button>
            )}
          </div>
        </form>
      </div>

      <div
        style={{
          background: '#ffffff',
          borderRadius: 24,
          padding: 24,
          boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)'
        }}
      >
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'flex-start',
            gap: 16,
            marginBottom: 20
          }}
        >
          <div>
            <h3 style={{ margin: 0, fontSize: 26, color: '#0f172a' }}>Current user accounts</h3>
            <p style={{ margin: '8px 0 0', color: '#475569' }}>
              {activeCount} active of {users.length} total accounts
            </p>
          </div>
          <div
            style={{
              background: '#eff6ff',
              color: '#1d4ed8',
              borderRadius: 16,
              padding: '10px 14px',
              fontWeight: 700
            }}
          >
            Signed in as {auth?.fullName}
          </div>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse' }}>
              <thead>
                <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                  {['Name', 'Username', 'Role', 'Status', 'Created', 'Actions'].map((heading) => (
                    <th key={heading} style={{ padding: '12px 10px', color: '#475569', fontSize: 13 }}>
                      {heading}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {users.map((user) => (
                  <tr key={user.userId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                    <td style={cellStyle}>
                      <div style={{ fontWeight: 700, color: '#0f172a' }}>{user.fullName}</div>
                      <div style={{ color: '#64748b', fontSize: 13 }}>{user.email}</div>
                    </td>
                    <td style={cellStyle}>{user.username}</td>
                    <td style={cellStyle}>{ROLE_LABELS[user.role] || user.role}</td>
                    <td style={cellStyle}>
                      <span
                        style={{
                          display: 'inline-flex',
                          alignItems: 'center',
                          borderRadius: 999,
                          padding: '6px 10px',
                          fontSize: 12,
                          fontWeight: 700,
                          background: user.active ? '#dcfce7' : '#f1f5f9',
                          color: user.active ? '#166534' : '#475569'
                        }}
                      >
                        {user.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td style={cellStyle}>{formatDate(user.createdAt)}</td>
                    <td style={cellStyle}>
                      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                        <button type="button" onClick={() => startEditing(user)} style={secondaryButtonStyle}>
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDeactivate(user)}
                          disabled={!user.active || user.userId === auth?.userId}
                          style={{
                            ...dangerButtonStyle,
                            opacity: !user.active || user.userId === auth?.userId ? 0.55 : 1,
                            cursor: !user.active || user.userId === auth?.userId ? 'not-allowed' : 'pointer'
                          }}
                        >
                          Deactivate
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}

const inputStyle = {
  width: '100%',
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '12px 14px',
  fontSize: 15
};

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '12px 16px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700,
  cursor: 'pointer'
};

const secondaryButtonStyle = {
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '12px 16px',
  background: '#ffffff',
  color: '#0f172a',
  fontWeight: 600,
  cursor: 'pointer'
};

const dangerButtonStyle = {
  border: '1px solid #fecaca',
  borderRadius: 14,
  padding: '12px 16px',
  background: '#fff1f2',
  color: '#b91c1c',
  fontWeight: 700
};

const cellStyle = {
  padding: '14px 10px',
  verticalAlign: 'top',
  color: '#0f172a'
};

function formatDate(value) {
  if (!value) {
    return 'N/A';
  }

  return new Date(value).toLocaleString();
}

export default UserManagement;
