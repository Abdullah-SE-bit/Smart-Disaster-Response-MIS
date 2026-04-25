import React, { useState, useEffect } from 'react';

/**
 * UC-19: Record disaster response expense
 * TODO: Implement full UI for this component.
 */
function ExpenseForm() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>ExpenseForm</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Record disaster response expense UI here */}
      <p style={{ color: '#888' }}>[ UC-19 — Record disaster response expense — stub ]</p>
    </div>
  );
}

export default ExpenseForm;
