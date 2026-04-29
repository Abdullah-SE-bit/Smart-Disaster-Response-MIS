import React from 'react';
import AuditLogViewer from '../components/admin/AuditLogViewer';
import UserManagement from '../components/admin/UserManagement';
import Navbar from '../components/common/Navbar';

function AdminDashboard() {
  return (
    <div style={{ minHeight: '100vh', background: '#f8fafc' }}>
      <Navbar />

      <main style={{ padding: 24 }}>
        <section
          style={{
            background: '#ffffff',
            borderRadius: 24,
            padding: 28,
            boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)',
            marginBottom: 24
          }}
        >
          <div style={{ fontSize: 12, letterSpacing: '0.14em', textTransform: 'uppercase', color: '#1d4ed8' }}>
            Administrator Console
          </div>
          <h1 style={{ margin: '10px 0 12px', fontSize: 36, color: '#0f172a' }}>Security foundation dashboard</h1>
          <p style={{ margin: 0, color: '#475569', maxWidth: 780, lineHeight: 1.7 }}>
            The first implementation pass covers UC-30, UC-31, UC-01, UC-02, and UC-03:
            role-based access control, password protection, login, logout, and account administration.
          </p>
        </section>

        <div style={{ display: 'grid', gap: 24 }}>
          <UserManagement />
          <AuditLogViewer />
        </div>
      </main>
    </div>
  );
}

export default AdminDashboard;
