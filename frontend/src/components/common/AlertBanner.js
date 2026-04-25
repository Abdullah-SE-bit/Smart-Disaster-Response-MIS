import React from 'react';

/**
 * Reusable alert banner.
 * Props: message (string), type ('error' | 'warning' | 'success' | 'info')
 */
function AlertBanner({ message, type = 'info' }) {
  if (!message) return null;
  const colors = { error: '#fee2e2', warning: '#fef3c7', success: '#d1fae5', info: '#dbeafe' };
  return (
    <div style={{ background: colors[type], padding: '10px 16px',
                  borderRadius: '4px', margin: '8px 0', fontWeight: 'bold' }}>
      {message}
    </div>
  );
}

export default AlertBanner;
