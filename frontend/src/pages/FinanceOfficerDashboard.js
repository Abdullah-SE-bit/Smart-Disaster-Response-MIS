import React from 'react';
import Navbar from '../components/common/Navbar';
import DonationForm from '../components/finance/DonationForm';
import ExpenseForm from '../components/finance/ExpenseForm';
import FinancialApprovals from '../components/finance/FinancialApprovals';
import FinancialDashboard from '../components/finance/FinancialDashboard';
import { useAuth } from '../context/AuthContext';

/** Finance Officer Dashboard - UC-18 to UC-21 */
function FinanceOfficerDashboard() {
  const { auth } = useAuth();

  return (
    <div><Navbar />
      <main style={{ padding: 24 }}>
        <h2>Finance Officer Dashboard</h2>
        <DonationForm />
        <ExpenseForm />
        {auth?.role === 'ADMIN' && <FinancialApprovals />}
        <FinancialDashboard />
      </main>
    </div>
  );
}

export default FinanceOfficerDashboard;
