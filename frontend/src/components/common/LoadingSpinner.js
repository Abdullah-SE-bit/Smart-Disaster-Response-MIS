import React from 'react';

/** Reusable loading indicator shown while API calls are in progress */
function LoadingSpinner() {
  return (
    <div style={{ textAlign: 'center', padding: '40px' }}>
      <p>Loading...</p>
    </div>
  );
}

export default LoadingSpinner;
