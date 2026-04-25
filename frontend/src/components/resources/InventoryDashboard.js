import React, { useState, useEffect } from 'react';

/**
 * UC-10: Warehouse inventory with low-stock alerts
 * TODO: Implement full UI for this component.
 */
function InventoryDashboard() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>InventoryDashboard</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Warehouse inventory with low-stock alerts UI here */}
      <p style={{ color: '#888' }}>[ UC-10 — Warehouse inventory with low-stock alerts — stub ]</p>
    </div>
  );
}

export default InventoryDashboard;
