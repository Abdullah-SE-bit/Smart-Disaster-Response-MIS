import React, { useEffect, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import { approveTransaction } from '../../services/financeService';
import { getPendingApprovals } from '../../services/approvalService';
import { getErrorMessage } from '../../utils/apiErrors';

function FinancialApprovals() {
  const [requests, setRequests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [actionLoadingId, setActionLoadingId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadPending = async () => {
    setLoading(true);
    setError('');
    try {
      const response = await getPendingApprovals({ requestType: 'FINANCIAL' });
      setRequests(Array.isArray(response.data) ? response.data : []);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load pending financial approvals.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPending();
  }, []);

  const handleApprove = async (requestId) => {
    setActionLoadingId(requestId);
    setError('');
    setSuccess('');
    try {
      await approveTransaction(requestId, { decision: 'APPROVED', remarks: 'Approved by administrator' });
      setSuccess(`Approval request #${requestId} completed.`);
      await loadPending();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to approve this transaction.'));
    } finally {
      setActionLoadingId(null);
    }
  };

  return (
    <section style={panelStyle}>
      <h3 style={headingStyle}>Financial Approvals</h3>
      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />
      {loading ? <p>Loading...</p> : (
        requests.length === 0 ? <p style={{ margin: 0, color: '#64748b' }}>No pending financial approvals.</p> : (
          <table style={tableStyle}>
            <thead>
              <tr>
                <th style={thStyle}>Request</th>
                <th style={thStyle}>Transaction ID</th>
                <th style={thStyle}>Requested By</th>
                <th style={thStyle}>Requested At</th>
                <th style={thStyle}>Action</th>
              </tr>
            </thead>
            <tbody>
              {requests.map((request) => (
                <tr key={request.requestId}>
                  <td style={tdStyle}>#{request.requestId}</td>
                  <td style={tdStyle}>#{request.referenceId}</td>
                  <td style={tdStyle}>{request.requestedBy}</td>
                  <td style={tdStyle}>{request.requestedAt ? new Date(request.requestedAt).toLocaleString() : '-'}</td>
                  <td style={tdStyle}>
                    <button
                      type="button"
                      disabled={actionLoadingId === request.requestId}
                      onClick={() => handleApprove(request.requestId)}
                      style={buttonStyle}
                    >
                      {actionLoadingId === request.requestId ? 'Approving...' : 'Approve'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )
      )}
    </section>
  );
}

const panelStyle = { background: '#fff', padding: 20, borderRadius: 12, border: '1px solid #e2e8f0', marginBottom: 16 };
const headingStyle = { margin: '0 0 12px', color: '#0f172a' };
const tableStyle = { width: '100%', borderCollapse: 'collapse' };
const thStyle = { textAlign: 'left', borderBottom: '1px solid #e2e8f0', padding: '8px 6px', color: '#334155' };
const tdStyle = { borderBottom: '1px solid #f1f5f9', padding: '8px 6px', color: '#0f172a' };
const buttonStyle = { border: 0, borderRadius: 8, padding: '8px 10px', fontWeight: 700, background: '#166534', color: '#fff' };

export default FinancialApprovals;
