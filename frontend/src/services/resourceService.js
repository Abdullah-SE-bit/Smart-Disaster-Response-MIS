import api from './api';

/** UC-10, UC-11, UC-12, UC-13, UC-14 */
export const getInventory        = (params)             => api.get('/resources', { params });
export const requestAllocation   = (data)               => api.post('/resources/allocate', data);
export const approveAllocation   = (id, data)           => api.put(`/resources/approvals/${id}/approve`, data);
export const dispatch            = (allocationId)       => api.put(`/resources/dispatch/${allocationId}`);
export const restock             = (id, data)           => api.post(`/resources/${id}/restock`, data);
