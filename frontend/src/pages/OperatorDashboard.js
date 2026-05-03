import React, { useState } from 'react';
import EmergencyWorkspace from '../components/emergency/EmergencyWorkspace';
import Navbar from '../components/common/Navbar';
import TeamList from '../components/teams/TeamList';
import AssignTeamModal from '../components/teams/AssignTeamModal';
import HospitalCapacityView from '../components/hospitals/HospitalCapacityView';
import AdmitPatientModal from '../components/hospitals/AdmitPatientModal';
import DischargeButton from '../components/hospitals/DischargeButton';
import RequestAllocationForm from '../components/resources/RequestAllocationForm';

function OperatorDashboard() {
  const [selectedReport, setSelectedReport] = useState(null);
  const [teamRefreshToken, setTeamRefreshToken] = useState(0);
  const [hospitalRefreshToken, setHospitalRefreshToken] = useState(0);

  return (
    <div style={{ minHeight: '100vh', background: '#f8fafc' }}>
      <Navbar />

      <main style={{ padding: 24 }}>
        <EmergencyWorkspace
          eyebrow="Operator Console"
          title="Emergency reporting and incident control"
          description="Submit new incidents, review the live incident board, and advance each report through the allowed status path without leaving the operator workflow."
          showForm
          onSelectionChange={setSelectedReport}
        />

        <section style={{ marginTop: 24 }}>
          <div style={{ marginBottom: 14 }}>
            <div style={{ fontSize: 12, letterSpacing: '0.14em', textTransform: 'uppercase', color: '#1d4ed8' }}>
              Connected workflows
            </div>
            <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Operational follow-through</h3>
          </div>

          <div style={{ display: 'grid', gap: 24 }}>
            <TeamList refreshToken={teamRefreshToken} />
            <AssignTeamModal
              selectedReport={selectedReport}
              onChanged={() => setTeamRefreshToken((current) => current + 1)}
            />
            <HospitalCapacityView refreshToken={hospitalRefreshToken} />
            <AdmitPatientModal
              selectedReport={selectedReport}
              onChanged={() => setHospitalRefreshToken((current) => current + 1)}
            />
            <DischargeButton
              refreshToken={hospitalRefreshToken}
              onChanged={() => setHospitalRefreshToken((current) => current + 1)}
            />
            <RequestAllocationForm selectedReport={selectedReport} />
          </div>
        </section>
      </main>
    </div>
  );
}

export default OperatorDashboard;
