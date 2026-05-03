import api from './api';

/** UC-07, UC-08, UC-09 */
export const getTeams          = (params) => api.get('/teams', { params });
export const assignTeam        = (data)   => api.post('/teams/assign', data);
export const getPendingTeamRequests = () => api.get('/teams/requests/pending');
export const updateTeamStatus  = (id, newStatus) => api.patch(`/teams/${id}/status`, { newStatus });
