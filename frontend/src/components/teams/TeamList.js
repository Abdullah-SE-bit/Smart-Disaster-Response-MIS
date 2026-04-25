import React, { useState, useEffect } from 'react';

/**
 * UC-07: Rescue team list with availability filter
 * TODO: Implement full UI for this component.
 */
function TeamList() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>TeamList</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Rescue team list with availability filter UI here */}
      <p style={{ color: '#888' }}>[ UC-07 — Rescue team list with availability filter — stub ]</p>
    </div>
  );
}

export default TeamList;
