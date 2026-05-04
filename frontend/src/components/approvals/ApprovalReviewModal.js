import React, { useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import { reviewApproval } from '../../services/approvalService';
import { getErrorMessage } from '../../utils/apiErrors';
import { formatApprovalType, formatDateTime, getApprovalContext } from '../../utils/approvalFormatters';

function ApprovalReviewModal({ request, onClose, onSubmitted }) {
  const [remarks, setRemarks] = useState('');
  const [submittingDecision, setSubmittingDecision] = useState('');
  const [error, setError] = useState('');

  const context = useMemo(() => getApprovalContext(request), [request]);

  if (!request) {
    return null;
  }

  const handleReview = async (decision) => {
    if (decision === 'REJECTED' && !remarks.trim()) {
      setError('Enter remarks before rejecting this approval request.');
      return;
    }

    setSubmittingDecision(decision);
    setError('');

    try {
      await reviewApproval(request.requestId, { decision, remarks: remarks.trim() });
      onSubmitted?.(decision, request);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to review this approval request.'));
    } finally {
      setSubmittingDecision('');
    }
  };

  return (
    <div style={overlayStyle} role="dialog" aria-modal="true">
      <div style={modalStyle}>
        <div style={headerStyle}>
          <div>
            <div style={eyebrowStyle}>Review request</div>
            <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>{context.title}</h3>
            <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
              {context.subtitle || 'Inspect the request context, add remarks if needed, and record the decision.'}
            </p>
          </div>
          <button type="button" onClick={onClose} style={closeButtonStyle}>Close</button>
        </div>

        <AlertBanner message={error} type="error" />

        <div style={detailGridStyle}>
          <DetailItem label="Request" value={`#${request.requestId}`} />
          <DetailItem label="Type" value={formatApprovalType(request.requestType)} />
          <DetailItem label="Requester" value={request.requesterName || `User #${request.requestedBy}`} />
          <DetailItem label="Requested at" value={formatDateTime(request.requestedAt)} />
          <DetailItem label="Approver role" value={request.approverRole || 'N/A'} />
          <DetailItem label="Status" value={request.status} />

          {request.reportId ? <DetailItem label="Incident" value={`#${request.reportId}${request.reportLocation ? ` - ${request.reportLocation}` : ''}`} /> : null}
          {request.resourceType ? <DetailItem label="Resource" value={request.resourceType} /> : null}
          {request.quantityRequested != null ? <DetailItem label="Requested qty" value={request.quantityRequested} /> : null}
          {request.currentQuantity != null ? <DetailItem label="Current stock" value={request.currentQuantity} /> : null}
          {request.teamName ? <DetailItem label="Team" value={request.teamName} /> : null}
          {request.teamType ? <DetailItem label="Team type" value={request.teamType} /> : null}
          {request.transactionType ? <DetailItem label="Transaction" value={request.transactionType} /> : null}
          {request.transactionAmount != null ? <DetailItem label="Amount" value={`PKR ${Number(request.transactionAmount).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`} /> : null}
        </div>

        {request.transactionDescription ? (
          <div style={noteBlockStyle}>
            <div style={noteLabelStyle}>Description</div>
            <div style={{ color: '#0f172a', lineHeight: 1.6 }}>{request.transactionDescription}</div>
          </div>
        ) : null}

        <label style={{ display: 'block', marginTop: 18 }}>
          <span style={labelStyle}>Remarks</span>
          <textarea
            rows={4}
            value={remarks}
            onChange={(event) => setRemarks(event.target.value)}
            placeholder="Required when rejecting"
            style={textareaStyle}
          />
        </label>

        <div style={actionRowStyle}>
          <button
            type="button"
            onClick={() => handleReview('APPROVED')}
            disabled={Boolean(submittingDecision)}
            style={primaryButtonStyle}
          >
            {submittingDecision === 'APPROVED' ? 'Approving...' : 'Approve'}
          </button>
          <button
            type="button"
            onClick={() => handleReview('REJECTED')}
            disabled={Boolean(submittingDecision)}
            style={dangerButtonStyle}
          >
            {submittingDecision === 'REJECTED' ? 'Rejecting...' : 'Reject'}
          </button>
        </div>
      </div>
    </div>
  );
}

function DetailItem({ label, value }) {
  return (
    <div style={detailCardStyle}>
      <div style={detailLabelStyle}>{label}</div>
      <div style={{ marginTop: 6, fontWeight: 700, color: '#0f172a' }}>{value || 'N/A'}</div>
    </div>
  );
}

const overlayStyle = {
  position: 'fixed',
  inset: 0,
  background: 'rgba(15, 23, 42, 0.55)',
  display: 'flex',
  alignItems: 'center',
  justifyContent: 'center',
  padding: 20,
  zIndex: 1000
};

const modalStyle = {
  width: 'min(860px, 100%)',
  maxHeight: 'calc(100vh - 40px)',
  overflowY: 'auto',
  background: '#ffffff',
  borderRadius: 24,
  padding: 24,
  boxShadow: '0 24px 60px rgba(15, 23, 42, 0.24)'
};

const headerStyle = {
  display: 'flex',
  justifyContent: 'space-between',
  alignItems: 'flex-start',
  gap: 16,
  marginBottom: 20
};

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

const detailGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))',
  gap: 12
};

const detailCardStyle = {
  background: '#f8fafc',
  borderRadius: 16,
  padding: '14px 16px'
};

const detailLabelStyle = {
  fontSize: 12,
  letterSpacing: '0.08em',
  textTransform: 'uppercase',
  color: '#64748b'
};

const noteBlockStyle = {
  marginTop: 18,
  background: '#f8fafc',
  borderRadius: 16,
  padding: 16
};

const noteLabelStyle = {
  marginBottom: 6,
  fontSize: 12,
  letterSpacing: '0.08em',
  textTransform: 'uppercase',
  color: '#64748b'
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

const actionRowStyle = {
  display: 'flex',
  gap: 12,
  flexWrap: 'wrap',
  marginTop: 20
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

const closeButtonStyle = {
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '10px 14px',
  background: '#ffffff',
  color: '#0f172a',
  fontWeight: 600,
  cursor: 'pointer'
};

export default ApprovalReviewModal;
