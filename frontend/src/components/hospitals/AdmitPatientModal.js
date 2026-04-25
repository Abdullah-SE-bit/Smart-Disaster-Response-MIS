import React, { useState, useEffect } from 'react';

/**
 * UC-16: Admit patient to a hospital
 * TODO: Implement full UI for this component.
 */
function AdmitPatientModal() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>AdmitPatientModal</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Admit patient to a hospital UI here */}
      <p style={{ color: '#888' }}>[ UC-16 — Admit patient to a hospital — stub ]</p>
    </div>
  );
}

export default AdmitPatientModal;
