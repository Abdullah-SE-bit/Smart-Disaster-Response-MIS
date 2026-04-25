import React, { useState, useEffect } from 'react';

/**
 * UC-22 / UC-23: Table of pending approval requests
 * TODO: Implement full UI for this component.
 */
function PendingRequestsTable() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>PendingRequestsTable</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Table of pending approval requests UI here */}
      <p style={{ color: '#888' }}>[ UC-22 / UC-23 — Table of pending approval requests — stub ]</p>
    </div>
  );
}

export default PendingRequestsTable;
