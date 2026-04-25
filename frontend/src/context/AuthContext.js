import React, { createContext, useState, useContext } from 'react';

/**
 * AuthContext — stores JWT, role, and user info.
 * Used by PrivateRoute and all service calls.
 * UC-01: login() stores token after successful auth
 * UC-02: logout() clears token from localStorage
 */
const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => {
    // Restore session from localStorage on page refresh
    const token    = localStorage.getItem('token');
    const role     = localStorage.getItem('role');
    const fullName = localStorage.getItem('fullName');
    const userId   = localStorage.getItem('userId');
    return token ? { token, role, fullName, userId } : null;
  });

  const login = (authData) => {
    localStorage.setItem('token',    authData.token);
    localStorage.setItem('role',     authData.role);
    localStorage.setItem('fullName', authData.fullName);
    localStorage.setItem('userId',   authData.userId);
    setAuth(authData);
  };

  const logout = () => {
    localStorage.clear();
    setAuth(null);
  };

  return (
    <AuthContext.Provider value={{ auth, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
