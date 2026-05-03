import React, { useEffect, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { dispatch, getAllocations } from '../../services/resourceService';
import { getErrorMessage } from '../../utils/apiErrors';

function DispatchButton({ refreshToken = 0, onChanged }) {
  const [queue, setQueue] = useState([]);
  const [loading, setLoading] = useState(true);
  const [dispatchingId, setDispatchingId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadQueue = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await getAllocations({ status: 'APPROVED' });
      setQueue(Array.isArray(response.data) ? response.data : []);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load the dispatch queue.'));
      setQueue([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadQueue();
  }, [refreshToken]);

  const handleDispatch = async (item) => {
    setDispatchingId(item.allocationId);
    setError('');
    setSuccess('');

    try {
      await dispatch(item.allocationId);
      setSuccess(`Allocation #${item.allocationId} dispatched successfully.`);
      await loadQueue();
      onChanged?.();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to dispatch the approved allocation.'));
    } finally {
      setDispatchingId(null);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-13</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Dispatch queue</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Approved allocations are ready for physical preparation and dispatch from the warehouse.
        </p>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      {loading ? (
        <LoadingSpinner />
      ) : queue.length === 0 ? (
        <div style={emptyStateStyle}>There are no approved allocations waiting for dispatch.</div>
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                {['Allocation', 'Resource', 'Warehouse', 'Incident', 'Quantity', 'Stock', 'Action'].map((heading) => (
                  <th key={heading} style={headerCellStyle}>{heading}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {queue.map((item) => {
                const isDispatching = dispatchingId === item.allocationId;
                const lowStock = item.currentQuantity <= item.thresholdLevel;
                return (
                  <tr key={item.allocationId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                    <td style={cellStyle}>#{item.allocationId}</td>
                    <td style={cellStyle}>
                      <div style={{ fontWeight: 700, color: '#0f172a' }}>{item.resourceType}</div>
                      <div style={{ color: '#64748b', fontSize: 13 }}>Requested by {item.requesterName || `User #${item.requestedBy}`}</div>
                    </td>
                    <td style={cellStyle}>{item.warehouseName}</td>
                    <td style={cellStyle}>{item.reportLocation ? `#${item.reportId} - ${item.reportLocation}` : `#${item.reportId}`}</td>
                    <td style={cellStyle}>{item.quantityRequested}</td>
                    <td style={cellStyle}>
                      <div style={{ fontWeight: 700, color: '#0f172a' }}>{item.currentQuantity}</div>
                      <div style={{ color: lowStock ? '#b91c1c' : '#64748b', fontSize: 13 }}>
                        Threshold {item.thresholdLevel}
                      </div>
                    </td>
                    <td style={cellStyle}>
                      <button
                        type="button"
                        onClick={() => handleDispatch(item)}
                        disabled={isDispatching}
                        style={{
                          ...primaryButtonStyle,
                          opacity: isDispatching ? 0.7 : 1,
                          cursor: isDispatching ? 'not-allowed' : 'pointer'
                        }}
                      >
                        {isDispatching ? 'Dispatching...' : 'Mark dispatched'}
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

const panelStyle = {
  background: '#ffffff',
  borderRadius: 24,
  padding: 24,
  boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)'
};

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

const emptyStateStyle = {
  padding: 24,
  borderRadius: 18,
  background: '#f8fafc',
  color: '#475569'
};

const headerCellStyle = {
  padding: '12px 10px',
  color: '#475569',
  fontSize: 13
};

const cellStyle = {
  padding: '14px 10px',
  verticalAlign: 'top',
  color: '#0f172a'
};

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '12px 16px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700
};

export default DispatchButton;
