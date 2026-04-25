import React from 'react';
import Navbar from '../components/common/Navbar';
import DonationForm from '../components/finance/DonationForm';
import ExpenseForm from '../components/finance/ExpenseForm';
import FinancialApprovals from '../components/finance/FinancialApprovals';
import FinancialDashboard from '../components/finance/FinancialDashboard';

/** Finance Officer Dashboard — UC-18 to UC-21 */
function FinanceOfficerDashboard() {
  return (
    <div><Navbar />
      <main style={{ padding: 24 }}>
        <h2>Finance Officer Dashboard</h2>
        <DonationForm />
        <ExpenseForm />
        <FinancialApprovals />
        <FinancialDashboard />
      </main>
    </div>
  );
}
export default FinanceOfficerDashboard;
