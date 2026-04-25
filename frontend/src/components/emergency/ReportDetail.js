import React, { useState, useEffect } from 'react';

/**
 * UC-06: Report detail view with status update
 * TODO: Implement full UI for this component.
 */
function ReportDetail() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>ReportDetail</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Report detail view with status update UI here */}
      <p style={{ color: '#888' }}>[ UC-06 — Report detail view with status update — stub ]</p>
    </div>
  );
}

export default ReportDetail;
