import React, { createContext, useContext, useState } from 'react';
import { readAuthFromToken } from '../utils/jwt';

const AuthContext = createContext(null);

const AUTH_KEYS = ['token', 'role', 'fullName', 'userId'];

const clearStoredAuth = () => {
  AUTH_KEYS.forEach((key) => localStorage.removeItem(key));
};

const readStoredAuth = () => {
  const token = localStorage.getItem('token');
  if (!token) {
    return null;
  }

  const tokenAuth = readAuthFromToken(token);
  if (!tokenAuth) {
    clearStoredAuth();
    return null;
  }

  return {
    ...tokenAuth,
    fullName: localStorage.getItem('fullName')
  };
};

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(readStoredAuth);

  const login = (authData) => {
    const tokenAuth = readAuthFromToken(authData.token);
    if (!tokenAuth) {
      throw new Error('Invalid authentication token');
    }

    localStorage.setItem('token', authData.token);
    localStorage.setItem('fullName', authData.fullName);
    localStorage.removeItem('role');
    localStorage.removeItem('userId');

    const nextAuth = {
      ...tokenAuth,
      fullName: authData.fullName
    };

    setAuth(nextAuth);
    return nextAuth;
  };

  const logout = () => {
    clearStoredAuth();
    setAuth(null);
  };

  return (
    <AuthContext.Provider value={{ auth, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
