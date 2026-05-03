import React, { useEffect, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { reviewApproval } from '../../services/approvalService';
import { getPendingTeamRequests } from '../../services/teamService';
import { getErrorMessage } from '../../utils/apiErrors';

function TeamApprovalPanel() {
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
      const response = await getPendingTeamRequests();
      setRequests(Array.isArray(response.data) ? response.data : []);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load pending rescue team deployment requests.'));
      setRequests([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadRequests();
  }, []);

  const handleRemarkChange = (approvalId, value) => {
    setRemarksByApprovalId((current) => ({ ...current, [approvalId]: value }));
  };

  const handleReview = async (request, decision) => {
    const remarks = (remarksByApprovalId[request.approvalId] || '').trim();
    if (decision === 'REJECTED' && !remarks) {
      setError('Enter remarks before rejecting a rescue team deployment request.');
      return;
    }

    setSavingApprovalId(request.approvalId);
    setError('');
    setSuccess('');

    try {
      await reviewApproval(request.approvalId, { decision, remarks });
      setSuccess(
        decision === 'APPROVED'
          ? `Deployment request #${request.approvalId} approved for ${request.teamName || `team #${request.teamId}`}.`
          : `Deployment request #${request.approvalId} rejected.`
      );
      setRemarksByApprovalId((current) => ({ ...current, [request.approvalId]: '' }));
      await loadRequests();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to review the rescue team deployment request.'));
    } finally {
      setSavingApprovalId(null);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-08</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Pending rescue team approvals</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Review deployment requests before a rescue team is committed to an incident.
        </p>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      {loading ? (
        <LoadingSpinner />
      ) : requests.length === 0 ? (
        <div style={emptyStateStyle}>There are no pending rescue team deployment requests.</div>
      ) : (
        <div style={queueStyle}>
          {requests.map((request) => {
            const isSaving = savingApprovalId === request.approvalId;
            return (
              <article key={request.approvalId} style={requestCardStyle}>
                <div style={requestHeaderStyle}>
                  <div>
                    <div style={{ fontSize: 12, letterSpacing: '0.08em', textTransform: 'uppercase', color: '#64748b' }}>
                      Request #{request.approvalId}
                    </div>
                    <h4 style={{ margin: '8px 0 0', fontSize: 22, color: '#0f172a' }}>
                      {request.teamName || `Team #${request.teamId}`}
                    </h4>
                  </div>
                  <span style={badgeStyle}>Pending</span>
                </div>

                <div style={detailGridStyle}>
                  <DetailItem label="Requester" value={request.requesterName || `User #${request.requestedBy}`} />
                  <DetailItem label="Team type" value={request.teamType || 'Unspecified'} />
                  <DetailItem label="Current location" value={request.currentLocation || 'Unknown'} />
                  <DetailItem
                    label="Incident"
                    value={request.reportLocation ? `#${request.reportId} - ${request.reportLocation}` : `#${request.reportId}`}
                  />
                  <DetailItem label="Incident status" value={request.reportStatus || 'N/A'} />
                  <DetailItem label="Requested at" value={formatDate(request.requestedAt)} />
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

function formatDate(value) {
  if (!value) {
    return 'N/A';
  }

  return new Date(value).toLocaleString();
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

const badgeStyle = {
  display: 'inline-flex',
  alignItems: 'center',
  borderRadius: 999,
  padding: '6px 10px',
  fontSize: 12,
  fontWeight: 700,
  background: '#fef3c7',
  color: '#b45309'
};

export default TeamApprovalPanel;
