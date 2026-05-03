import React, { useEffect, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { getAllocations, reviewAllocation } from '../../services/resourceService';
import { getErrorMessage } from '../../utils/apiErrors';

function ApprovalPanel({ refreshToken = 0, onChanged }) {
  const [requests, setRequests] = useState([]);
  const [remarksByApprovalId, setRemarksByApprovalId] = useState({});
  const [loading, setLoading] = useState(true);
  const [savingApprovalId, setSavingApprovalId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadRequests = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await getAllocations({ status: 'PENDING' });
      setRequests(Array.isArray(response.data) ? response.data : []);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load pending resource approvals.'));
      setRequests([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadRequests();
  }, [refreshToken]);

  const handleRemarkChange = (approvalId, value) => {
    setRemarksByApprovalId((current) => ({ ...current, [approvalId]: value }));
  };

  const handleReview = async (request, decision) => {
    if (!request.approvalId) {
      setError('This allocation is missing its approval request link.');
      return;
    }

    const remarks = remarksByApprovalId[request.approvalId] || '';
    if (decision === 'REJECTED' && !remarks.trim()) {
      setError('Enter remarks before rejecting a resource request.');
      return;
    }

    setSavingApprovalId(request.approvalId);
    setError('');
    setSuccess('');

    try {
      await reviewAllocation(request.approvalId, { decision, remarks });
      setSuccess(
        decision === 'APPROVED'
          ? `Allocation #${request.allocationId} approved.`
          : `Allocation #${request.allocationId} rejected.`
      );
      setRemarksByApprovalId((current) => ({ ...current, [request.approvalId]: '' }));
      await loadRequests();
      onChanged?.();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to review the resource request.'));
    } finally {
      setSavingApprovalId(null);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-12</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Pending resource approvals</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Review requests, re-check the live stock position, and either approve the dispatch or reject it with remarks.
        </p>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      {loading ? (
        <LoadingSpinner />
      ) : requests.length === 0 ? (
        <div style={emptyStateStyle}>There are no pending resource approvals.</div>
      ) : (
        <div style={queueStyle}>
          {requests.map((request) => {
            const isSaving = savingApprovalId === request.approvalId;
            const shortage = request.quantityRequested > request.currentQuantity;
            return (
              <article key={request.allocationId} style={requestCardStyle}>
                <div style={requestHeaderStyle}>
                  <div>
                    <div style={{ fontSize: 12, letterSpacing: '0.08em', textTransform: 'uppercase', color: '#64748b' }}>
                      Allocation #{request.allocationId}
                    </div>
                    <h4 style={{ margin: '8px 0 0', fontSize: 22, color: '#0f172a' }}>{request.resourceType}</h4>
                  </div>
                  <span style={badgeStyle(shortage ? 'danger' : 'pending')}>
                    {shortage ? 'Stock changed' : 'Pending'}
                  </span>
                </div>

                <div style={detailGridStyle}>
                  <DetailItem label="Warehouse" value={request.warehouseName} />
                  <DetailItem label="Incident" value={request.reportLocation ? `#${request.reportId} - ${request.reportLocation}` : `#${request.reportId}`} />
                  <DetailItem label="Requester" value={request.requesterName || `User #${request.requestedBy}`} />
                  <DetailItem label="Requested quantity" value={request.quantityRequested} />
                  <DetailItem label="Current stock" value={request.currentQuantity} />
                  <DetailItem label="Threshold" value={request.thresholdLevel} />
                </div>

                <label style={{ display: 'block', marginTop: 18 }}>
                  <span style={labelStyle}>Remarks</span>
                  <textarea
                    rows={3}
                    value={remarksByApprovalId[request.approvalId] || ''}
                    onChange={(event) => handleRemarkChange(request.approvalId, event.target.value)}
                    placeholder="Required when rejecting"
                    style={textareaStyle}
                  />
                </label>

                <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginTop: 16 }}>
                  <button
                    type="button"
                    onClick={() => handleReview(request, 'APPROVED')}
                    disabled={isSaving}
                    style={primaryButtonStyle}
                  >
                    {isSaving ? 'Saving...' : 'Approve'}
                  </button>
                  <button
                    type="button"
                    onClick={() => handleReview(request, 'REJECTED')}
                    disabled={isSaving}
                    style={dangerButtonStyle}
                  >
                    Reject
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
}

function DetailItem({ label, value }) {
  return (
    <div style={detailItemStyle}>
      <div style={{ fontSize: 12, letterSpacing: '0.08em', textTransform: 'uppercase', color: '#64748b' }}>{label}</div>
      <div style={{ marginTop: 6, fontWeight: 700, color: '#0f172a' }}>{value}</div>
    </div>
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

const queueStyle = {
  display: 'grid',
  gap: 18
};

const requestCardStyle = {
  border: '1px solid #e2e8f0',
  borderRadius: 18,
  padding: 20,
  background: '#f8fafc'
};

const requestHeaderStyle = {
  display: 'flex',
  justifyContent: 'space-between',
  alignItems: 'flex-start',
  gap: 16,
  flexWrap: 'wrap'
};

const detailGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))',
  gap: 12,
  marginTop: 18
};

const detailItemStyle = {
  background: '#ffffff',
  borderRadius: 14,
  padding: '14px 16px'
};

const labelStyle = {
  display: 'block',
  marginBottom: 6,
  fontWeight: 600,
  color: '#0f172a'
};

const textareaStyle = {
  width: '100%',
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '12px 14px',
  fontSize: 15,
  fontFamily: 'inherit',
  resize: 'vertical'
};

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '12px 16px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700,
  cursor: 'pointer'
};

const dangerButtonStyle = {
  border: '1px solid #fecaca',
  borderRadius: 14,
  padding: '12px 16px',
  background: '#fff1f2',
  color: '#b91c1c',
  fontWeight: 700,
  cursor: 'pointer'
};

const emptyStateStyle = {
  padding: 24,
  borderRadius: 18,
  background: '#f8fafc',
  color: '#475569'
};

const badgeStyle = (tone) => ({
  display: 'inline-flex',
  alignItems: 'center',
  borderRadius: 999,
  padding: '6px 10px',
  fontSize: 12,
  fontWeight: 700,
  background: tone === 'danger' ? '#fee2e2' : '#fef3c7',
  color: tone === 'danger' ? '#b91c1c' : '#b45309'
});

export default ApprovalPanel;
