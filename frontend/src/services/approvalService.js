import api from './api';

/** UC-22: Submit a new approval request (triggered by critical actions) */
export const submitApprovalRequest = (requestType, referenceId) =>
  api.post('/approvals', null, { params: { requestType, referenceId } });

/** UC-23: Review (approve or reject) a pending approval request */
export const reviewApproval = (id, data) => api.put(`/approvals/${id}/review`, data);

/** UC-24: Fetch approval history (pending queue when status=PENDING) */
export const getPendingApprovals = (params) =>
  api.get('/approvals/history', { params: { status: 'PENDING', ...params } });

export const getHistory = (params) => api.get('/approvals/history', { params });
