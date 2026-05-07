import React from 'react';
import AuditLogViewer from '../components/admin/AuditLogViewer';
import UserManagement from '../components/admin/UserManagement';
import Navbar from '../components/common/Navbar';
import TeamApprovalPanel from '../components/teams/TeamApprovalPanel';
import PendingRequestsTable from '../components/approvals/PendingRequestsTable';
import ApprovalHistory from '../components/approvals/ApprovalHistory';
import IncidentStatistics from '../components/reports/IncidentStatistics';
import ResponseTimeAnalytics from '../components/reports/ResponseTimeAnalytics';
import PerformanceMonitor from '../components/admin/PerformanceMonitor';

function AdminDashboard() {
  return (
    <div style={{ minHeight: '100vh', background: 'var(--bg)' }}>
      <Navbar />

      <main style={{ padding: 24 }}>
        {/* Hero header */}
        <section style={heroStyle}>
          <div style={eyebrowStyle}>Administrator Console</div>
          <h1 style={{ margin: '10px 0 12px', fontSize: 36, color: 'var(--text)' }}>
            System dashboard
          </h1>
          <p style={{ margin: 0, color: 'var(--muted)', maxWidth: 820, lineHeight: 1.7 }}>
            Full-system oversight: manage users, review and action cross-module approval requests,
            inspect audit trails, and analyse MIS reporting metrics — all from one console.
          </p>
        </section>

        <div style={{ display: 'grid', gap: 24 }}>

          {/* ── Phase 1: User management ── */}
          <UserManagement />

          {/* ── Phase 4: Team approval queue (team deployments) ── */}
          <TeamApprovalPanel />

          {/* ── Phase 6: Unified approval queue (UC-22 / UC-23) ── */}
          <PendingRequestsTable />

          {/* ── Phase 6: MIS — Incident statistics (UC-25) ── */}
          <IncidentStatistics />

          {/* ── Phase 6: MIS — Response time analytics (UC-27) ── */}
          <ResponseTimeAnalytics />

          {/* ── Phase 6: System performance benchmark (UC-29) ── */}
          <PerformanceMonitor />

          {/* ── Phase 6: Approval history (UC-24) ── */}
          <ApprovalHistory />

          {/* ── Phase 1: Audit log ── */}
          <AuditLogViewer />

        </div>
      </main>
    </div>
  );
}

const heroStyle = {
  background: 'var(--surface)',
  borderRadius: 24,
  padding: 28,
  boxShadow: 'var(--shadow-lg)',
  marginBottom: 24
};

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: 'var(--accent)'
};

export default AdminDashboard;
