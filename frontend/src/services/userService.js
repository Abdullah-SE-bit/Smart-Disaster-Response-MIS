import api from './api';

export const createUser = (data) => api.post('/admin/users', data);
export const getAllUsers = () => api.get('/admin/users');
export const updateUser = (userId, data) => api.put(`/admin/users/${userId}`, data);
export const deactivateUser = (userId) => api.delete(`/admin/users/${userId}/deactivate`);
