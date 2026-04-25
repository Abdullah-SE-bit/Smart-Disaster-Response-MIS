import React, { useState, useEffect } from 'react';

/**
 * UC-21: Financial summary charts and totals
 * TODO: Implement full UI for this component.
 */
function FinancialDashboard() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>FinancialDashboard</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Financial summary charts and totals UI here */}
      <p style={{ color: '#888' }}>[ UC-21 — Financial summary charts and totals — stub ]</p>
    </div>
  );
}

export default FinancialDashboard;
