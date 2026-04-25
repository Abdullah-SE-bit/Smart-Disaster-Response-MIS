import React, { useState, useEffect } from 'react';

/**
 * UC-17: Discharge a patient and free bed
 * TODO: Implement full UI for this component.
 */
function DischargeButton() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>DischargeButton</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Discharge a patient and free bed UI here */}
      <p style={{ color: '#888' }}>[ UC-17 — Discharge a patient and free bed — stub ]</p>
    </div>
  );
}

export default DischargeButton;
