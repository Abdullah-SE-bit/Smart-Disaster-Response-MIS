import React from 'react';
import Navbar from '../components/common/Navbar';
import IncidentsDashboard from '../components/emergency/IncidentsDashboard';
import ReportDetail from '../components/emergency/ReportDetail';
import TeamStatusUpdate from '../components/teams/TeamStatusUpdate';

/** Field Officer Dashboard — UC-05, UC-06, UC-09 */
function FieldOfficerDashboard() {
  return (
    <div><Navbar />
      <main style={{ padding: 24 }}>
        <h2>Field Officer Dashboard</h2>
        <IncidentsDashboard />
        <ReportDetail />
        <TeamStatusUpdate />
      </main>
    </div>
  );
}
export default FieldOfficerDashboard;
