import React, { useState, useEffect } from 'react';

/**
 * UC-14: Add new stock to warehouse resource
 * TODO: Implement full UI for this component.
 */
function RestockForm() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>RestockForm</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Add new stock to warehouse resource UI here */}
      <p style={{ color: '#888' }}>[ UC-14 — Add new stock to warehouse resource — stub ]</p>
    </div>
  );
}

export default RestockForm;
