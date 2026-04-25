import React, { useState, useEffect } from 'react';

/**
 * UC-26: Resource dispatch vs consumed chart
 * TODO: Implement full UI for this component.
 */
function ResourceUtilizationReport() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>ResourceUtilizationReport</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Resource dispatch vs consumed chart UI here */}
      <p style={{ color: '#888' }}>[ UC-26 — Resource dispatch vs consumed chart — stub ]</p>
    </div>
  );
}

export default ResourceUtilizationReport;
