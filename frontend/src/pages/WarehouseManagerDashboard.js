import React from 'react';
import Navbar from '../components/common/Navbar';
import InventoryDashboard from '../components/resources/InventoryDashboard';
import ApprovalPanel from '../components/resources/ApprovalPanel';
import DispatchButton from '../components/resources/DispatchButton';
import RestockForm from '../components/resources/RestockForm';
import ResourceUtilizationReport from '../components/reports/ResourceUtilizationReport';

/** Warehouse Manager Dashboard — UC-10 to UC-14, UC-26 */
function WarehouseManagerDashboard() {
  return (
    <div><Navbar />
      <main style={{ padding: 24 }}>
        <h2>Warehouse Manager Dashboard</h2>
        <InventoryDashboard />
        <ApprovalPanel />
        <DispatchButton />
        <RestockForm />
        <ResourceUtilizationReport />
      </main>
    </div>
  );
}
export default WarehouseManagerDashboard;
