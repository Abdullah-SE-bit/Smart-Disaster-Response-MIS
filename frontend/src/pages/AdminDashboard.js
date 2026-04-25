import React from 'react';
import Navbar from '../components/common/Navbar';
import UserManagement from '../components/admin/UserManagement';
import AuditLogViewer from '../components/admin/AuditLogViewer';
import PerformanceMonitor from '../components/admin/PerformanceMonitor';
import IncidentStatistics from '../components/reports/IncidentStatistics';
import ResponseTimeAnalytics from '../components/reports/ResponseTimeAnalytics';

/** Admin Dashboard — all UC access */
function AdminDashboard() {
  return (
    <div><Navbar />
      <main style={{ padding: 24 }}>
        <h2>Administrator Dashboard</h2>
        <UserManagement />
        <IncidentStatistics />
        <ResponseTimeAnalytics />
        <AuditLogViewer />
        <PerformanceMonitor />
      </main>
    </div>
  );
}
export default AdminDashboard;
