import api from './api';

/** UC-22, UC-23, UC-24 */
export const getPendingApprovals = (params) => api.get('/approvals/history', { params: { status: 'PENDING', ...params } });
export const reviewApproval      = (id, data) => api.put(`/approvals/${id}/review`, data);
export const getHistory          = (params) => api.get('/approvals/history', { params });
