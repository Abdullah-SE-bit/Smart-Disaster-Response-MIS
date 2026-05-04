import React, { useState } from 'react';
import Navbar from '../components/common/Navbar';
import InventoryDashboard from '../components/resources/InventoryDashboard';
import ApprovalPanel from '../components/resources/ApprovalPanel';
import DispatchButton from '../components/resources/DispatchButton';
import RestockForm from '../components/resources/RestockForm';
import ResourceUtilizationReport from '../components/reports/ResourceUtilizationReport';
import ApprovalHistory from '../components/approvals/ApprovalHistory';

function WarehouseManagerDashboard() {
  const [resourceRefreshToken, setResourceRefreshToken] = useState(0);

  const handleResourceChanged = () => {
    setResourceRefreshToken((current) => current + 1);
  };

  return (
    <div style={{ minHeight: '100vh', background: '#f8fafc' }}>
      <Navbar />

      <main style={{ padding: 24 }}>
        <section style={heroStyle}>
          <div style={eyebrowStyle}>Warehouse console</div>
          <h2 style={{ margin: '10px 0 12px', fontSize: 34, color: '#0f172a' }}>
            Inventory control and dispatch
          </h2>
          <p style={{ margin: 0, maxWidth: 760, color: '#475569', lineHeight: 1.7 }}>
            Monitor stock, review incoming allocation requests, dispatch approved items, replenish
            depleted resources, and track full resource utilization — all in one workflow.
          </p>
        </section>

        <div style={{ display: 'grid', gap: 24 }}>
          <InventoryDashboard refreshToken={resourceRefreshToken} />
          <ApprovalPanel refreshToken={resourceRefreshToken} onChanged={handleResourceChanged} />
          <DispatchButton refreshToken={resourceRefreshToken} onChanged={handleResourceChanged} />
          <RestockForm refreshToken={resourceRefreshToken} onChanged={handleResourceChanged} />

          {/* UC-26: Resource utilization report (dispatched vs consumed, surplus, low-stock) */}
          <ResourceUtilizationReport />

          {/* UC-24: Approval history — Warehouse Managers see resource dispatch records
                    plus their own requests */}
          <ApprovalHistory />
        </div>
      </main>
    </div>
  );
}

const heroStyle = {
  background: '#ffffff',
  borderRadius: 24,
  padding: 28,
  boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)',
  marginBottom: 24
};

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

export default WarehouseManagerDashboard;
