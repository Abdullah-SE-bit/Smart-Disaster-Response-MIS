import React from 'react';
import Navbar from '../components/common/Navbar';
import EmergencyWorkspace from '../components/emergency/EmergencyWorkspace';
import TeamStatusUpdate from '../components/teams/TeamStatusUpdate';

/** Field Officer Dashboard - UC-05, UC-06, UC-09 */
function FieldOfficerDashboard() {
  return (
    <div style={{ minHeight: '100vh', background: '#f8fafc' }}>
      <Navbar />

      <main style={{ padding: 24 }}>
        <EmergencyWorkspace
          eyebrow="Field Officer Console"
          title="Active incidents in the field"
          description="Review active incident records, pick up the latest operational detail, and move the report forward when the on-ground situation changes."
        />

        <section style={{ marginTop: 24 }}>
          <div style={{ marginBottom: 14 }}>
            <div style={{ fontSize: 12, letterSpacing: '0.14em', textTransform: 'uppercase', color: '#1d4ed8' }}>
              Team operations
            </div>
            <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Deployment status</h3>
          </div>

          <TeamStatusUpdate />
        </section>
      </main>
    </div>
  );
}

export default FieldOfficerDashboard;
