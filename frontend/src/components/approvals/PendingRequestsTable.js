import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import ApprovalReviewModal from './ApprovalReviewModal';
import { getPendingApprovals } from '../../services/approvalService';
import { getErrorMessage } from '../../utils/apiErrors';
import { formatApprovalAge, formatApprovalType, formatDateTime, getApprovalContext } from '../../utils/approvalFormatters';

const REQUEST_TYPE_OPTIONS = ['', 'RESOURCE_DISPATCH', 'TEAM_DEPLOYMENT', 'FINANCIAL'];

function PendingRequestsTable() {
  const [requests, setRequests] = useState([]);
  const [requestType, setRequestType] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [selectedRequest, setSelectedRequest] = useState(null);

  const loadRequests = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await getPendingApprovals(requestType ? { requestType } : undefined);
      setRequests(Array.isArray(response.data) ? response.data : []);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load pending approval requests.'));
      setRequests([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadRequests();
  }, [requestType]);

  const summary = useMemo(() => ({
    total: requests.length,
    escalated: requests.filter((request) => request.escalated).length,
    finance: requests.filter((request) => request.requestType === 'FINANCIAL').length,
    operations: requests.filter((request) => request.requestType !== 'FINANCIAL').length
  }), [requests]);

  const handleSubmitted = async (decision, request) => {
    setSelectedRequest(null);
    setSuccess(
      decision === 'APPROVED'
        ? `Approval request #${request.requestId} approved.`
        : `Approval request #${request.requestId} rejected.`
    );
    await loadRequests();
  };

  return (
    <section style={panelStyle}>
      <div style={headerRowStyle}>
        <div>
          <div style={eyebrowStyle}>UC-22 / UC-23</div>
          <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Approval queue</h3>
          <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
            Review cross-module requests, flag overdue items, and execute the approved action from one queue.
          </p>
        </div>

        <div style={metricGridStyle}>
          <MetricCard label="Pending" value={summary.total} />
          <MetricCard label="Escalated" value={summary.escalated} tone={summary.escalated ? 'danger' : 'default'} />
          <MetricCard label="Operational" value={summary.operations} />
          <MetricCard label="Financial" value={summary.finance} />
        </div>
      </div>

      <div style={filterRowStyle}>
        <label style={{ minWidth: 240 }}>
          <span style={labelStyle}>Request type</span>
          <select value={requestType} onChange={(event) => setRequestType(event.target.value)} style={inputStyle}>
            <option value="">All request types</option>
            {REQUEST_TYPE_OPTIONS.filter(Boolean).map((option) => (
              <option key={option} value={option}>
                {formatApprovalType(option)}
              </option>
            ))}
          </select>
        </label>
        <button type="button" onClick={loadRequests} style={secondaryButtonStyle}>Refresh</button>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      {loading ? (
        <LoadingSpinner />
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                {['Request', 'Type', 'Context', 'Requester', 'Pending', 'Approver', 'Action'].map((heading) => (
                  <th key={heading} style={headerCellStyle}>{heading}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {requests.length === 0 ? (
                <tr>
                  <td colSpan={7} style={{ padding: '18px 10px', color: '#64748b' }}>
                    There are no pending approval requests for the current filter.
                  </td>
                </tr>
              ) : (
                requests.map((request) => {
                  const context = getApprovalContext(request);
                  return (
                    <tr key={request.requestId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                      <td style={cellStyle}>
                        <div style={{ fontWeight: 700, color: '#0f172a' }}>#{request.requestId}</div>
                        <div style={{ marginTop: 4, fontSize: 13, color: '#64748b' }}>{formatDateTime(request.requestedAt)}</div>
                      </td>
                      <td style={cellStyle}>
                        <div>{formatApprovalType(request.requestType)}</div>
                        {request.escalated ? <span style={badgeStyle('danger')}>Escalated</span> : <span style={badgeStyle('pending')}>Pending</span>}
                      </td>
                      <td style={cellStyle}>
                        <div style={{ fontWeight: 700, color: '#0f172a' }}>{context.title}</div>
                        <div style={{ marginTop: 4, color: '#64748b' }}>{context.subtitle || 'No additional context'}</div>
                      </td>
                      <td style={cellStyle}>{request.requesterName || `User #${request.requestedBy}`}</td>
                      <td style={cellStyle}>{formatApprovalAge(request.pendingAgeMinutes)}</td>
                      <td style={cellStyle}>{request.approverRole || 'N/A'}</td>
                      <td style={cellStyle}>
                        <button type="button" onClick={() => setSelectedRequest(request)} style={primaryButtonStyle}>
                          Review
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      )}

      <ApprovalReviewModal
        request={selectedRequest}
        onClose={() => setSelectedRequest(null)}
        onSubmitted={handleSubmitted}
      />
    </section>
  );
}

function MetricCard({ label, value, tone = 'default' }) {
  return (
    <div style={metricCardStyle(tone)}>
      <div style={{ color: '#64748b', fontSize: 12, textTransform: 'uppercase', letterSpacing: '0.08em' }}>{label}</div>
      <div style={{ marginTop: 6, fontSize: 24, fontWeight: 700, color: '#0f172a' }}>{value}</div>
    </div>
  );
}

const panelStyle = {
  background: '#ffffff',
  borderRadius: 24,
  padding: 24,
  boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)'
};

const headerRowStyle = {
  display: 'flex',
  justifyContent: 'space-between',
  alignItems: 'flex-start',
  gap: 24,
  flexWrap: 'wrap',
  marginBottom: 20
};

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

const metricGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(120px, 1fr))',
  gap: 12,
  flex: '1 1 420px',
  maxWidth: 520,
  width: '100%'
};

const filterRowStyle = {
  display: 'flex',
  alignItems: 'end',
  justifyContent: 'space-between',
  gap: 16,
  flexWrap: 'wrap',
  marginBottom: 18
};

const labelStyle = {
  display: 'block',
  marginBottom: 6,
  fontWeight: 600,
  color: '#0f172a'
};

const inputStyle = {
  width: '100%',
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '12px 14px',
  fontSize: 15,
  fontFamily: 'inherit'
};

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '10px 14px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700,
  cursor: 'pointer'
};

const secondaryButtonStyle = {
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '12px 16px',
  background: '#ffffff',
  color: '#0f172a',
  fontWeight: 600,
  cursor: 'pointer'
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

const metricCardStyle = (tone) => ({
  background: tone === 'danger' ? '#fff1f2' : '#f8fafc',
  borderRadius: 18,
  padding: '14px 16px'
});

const badgeStyle = (tone) => ({
  display: 'inline-flex',
  alignItems: 'center',
  borderRadius: 999,
  padding: '6px 10px',
  fontSize: 12,
  fontWeight: 700,
  marginTop: 8,
  background: tone === 'danger' ? '#fee2e2' : '#fef3c7',
  color: tone === 'danger' ? '#b91c1c' : '#b45309'
});

export default PendingRequestsTable;
