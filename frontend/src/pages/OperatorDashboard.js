import React from 'react';
import Navbar from '../components/common/Navbar';
import IncidentsDashboard from '../components/emergency/IncidentsDashboard';
import ReportForm from '../components/emergency/ReportForm';
import TeamList from '../components/teams/TeamList';
import AssignTeamModal from '../components/teams/AssignTeamModal';
import HospitalCapacityView from '../components/hospitals/HospitalCapacityView';
import AdmitPatientModal from '../components/hospitals/AdmitPatientModal';
import RequestAllocationForm from '../components/resources/RequestAllocationForm';

/** Emergency Operator Dashboard — UC-04 to UC-08, UC-11, UC-15, UC-16 */
function OperatorDashboard() {
  return (
    <div><Navbar />
      <main style={{ padding: 24 }}>
        <h2>Emergency Operator Dashboard</h2>
        <ReportForm />
        <IncidentsDashboard />
        <TeamList />
        <AssignTeamModal />
        <HospitalCapacityView />
        <AdmitPatientModal />
        <RequestAllocationForm />
      </main>
    </div>
  );
}
export default OperatorDashboard;
