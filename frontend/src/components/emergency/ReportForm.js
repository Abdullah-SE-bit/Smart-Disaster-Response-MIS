import React, { useState, useEffect } from 'react';

/**
 * UC-04: Submit new emergency report
 * TODO: Implement full UI for this component.
 */
function ReportForm() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>ReportForm</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Submit new emergency report UI here */}
      <p style={{ color: '#888' }}>[ UC-04 — Submit new emergency report — stub ]</p>
    </div>
  );
}

export default ReportForm;
