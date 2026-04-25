import api from './api';

/** UC-03 */
export const createUser     = (data)   => api.post('/admin/users', data);
export const getAllUsers     = ()       => api.get('/admin/users');
export const deactivateUser = (userId) => api.delete(`/admin/users/${userId}/deactivate`);
