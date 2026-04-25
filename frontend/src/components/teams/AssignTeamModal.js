import React, { useState, useEffect } from 'react';

/**
 * UC-08: Modal to assign a team to an incident
 * TODO: Implement full UI for this component.
 */
function AssignTeamModal() {
  const [data, setData]     = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError]   = useState('');

  useEffect(() => {
    // TODO: fetch data from the appropriate service on mount
    // Example: const res = await someService.getData(); setData(res.data);
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h3>AssignTeamModal</h3>
      {loading && <p>Loading...</p>}
      {error   && <p style={{ color: 'red' }}>{error}</p>}
      {/* TODO: render Modal to assign a team to an incident UI here */}
      <p style={{ color: '#888' }}>[ UC-08 — Modal to assign a team to an incident — stub ]</p>
    </div>
  );
}

export default AssignTeamModal;
