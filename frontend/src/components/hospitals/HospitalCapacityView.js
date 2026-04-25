import React, { useState, useEffect } from 'react';

/**
 * UC-15: Hospital bed availability overview
 * TODO: Implement full UI for this component.
 */
function HospitalCapacityView() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>HospitalCapacityView</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Hospital bed availability overview UI here */}
      <p style={{ color: '#888' }}>[ UC-15 — Hospital bed availability overview — stub ]</p>
    </div>
  );
}

export default HospitalCapacityView;
