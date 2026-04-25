import React, { useState, useEffect } from 'react';

/**
 * UC-05: Filterable, sortable incidents table
 * TODO: Implement full UI for this component.
 */
function IncidentsDashboard() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>IncidentsDashboard</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Filterable, sortable incidents table UI here */}
      <p style={{ color: '#888' }}>[ UC-05 — Filterable, sortable incidents table — stub ]</p>
    </div>
  );
}

export default IncidentsDashboard;
