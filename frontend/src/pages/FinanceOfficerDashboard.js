import React from 'react';
import Navbar from '../components/common/Navbar';
import DonationForm from '../components/finance/DonationForm';
import ExpenseForm from '../components/finance/ExpenseForm';
import FinancialApprovals from '../components/finance/FinancialApprovals';
import FinancialDashboard from '../components/finance/FinancialDashboard';
import ApprovalHistory from '../components/approvals/ApprovalHistory';
import { useAuth } from '../context/AuthContext';

/** Finance Officer Dashboard — UC-18 to UC-21, UC-24 */
function FinanceOfficerDashboard() {
  const { auth } = useAuth();
  const isAdmin  = auth?.role === 'ADMIN';

  return (
    <div style={{ minHeight: '100vh', background: '#f8fafc' }}>
      <Navbar />

      <main style={{ padding: 24 }}>
        <section style={heroStyle}>
          <div style={eyebrowStyle}>Finance Console</div>
          <h1 style={{ margin: '10px 0 12px', fontSize: 36, color: '#0f172a' }}>
            Financial management
          </h1>
          <p style={{ margin: 0, color: '#475569', maxWidth: 820, lineHeight: 1.7 }}>
            Record donations and expenses, track the financial position of active operations,
            and review the full approval history for all financial transactions.
          </p>
        </section>

        <div style={{ display: 'grid', gap: 24 }}>
          <DonationForm />
          <ExpenseForm />

          {/* Financial approval queue — visible to Admin only (approver role) */}
          {isAdmin && <FinancialApprovals />}

          <FinancialDashboard />

          {/* UC-24: Approval history — Finance Officers see their own requests;
                    Admins see all financial records */}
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

export default FinanceOfficerDashboard;
