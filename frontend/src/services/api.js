import axios from 'axios';

const apiBaseUrl = process.env.REACT_APP_API_BASE_URL || '/api';

const clearStoredAuth = () => {
  ['token', 'role', 'fullName', 'userId'].forEach((key) => localStorage.removeItem(key));
};

const api = axios.create({ baseURL: apiBaseUrl });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      clearStoredAuth();
      if (window.location.pathname !== '/login') {
        window.location.replace('/login');
      }
    }

    return Promise.reject(error);
  }
);

export default api;
