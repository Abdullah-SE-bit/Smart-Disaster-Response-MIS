import api from './api';

export const getInventory = (params) => api.get('/resources', { params });
export const getAllocations = (params) => api.get('/resources/allocations', { params });
export const requestAllocation = (data) => api.post('/resources/allocate', data);
export const reviewAllocation = (id, data) => api.put(`/resources/approvals/${id}/review`, data);
export const approveAllocation = (id, data = {}) => api.put(`/resources/approvals/${id}/review`, {
  decision: 'APPROVED',
  ...data
});
export const dispatch = (allocationId) => api.put(`/resources/dispatch/${allocationId}`);
export const restock = (id, data) => api.post(`/resources/${id}/restock`, data);
