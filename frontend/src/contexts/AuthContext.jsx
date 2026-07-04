import { createContext, useContext, useState, useEffect } from 'react';
import { login as apiLogin, getMe } from '../api/auth';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('buzzmeet_user');
    return saved ? JSON.parse(saved) : null;
  });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = localStorage.getItem('buzzmeet_token');
    if (token && !user) {
      getMe()
        .then((data) => {
          setUser(data);
          localStorage.setItem('buzzmeet_user', JSON.stringify(data));
        })
        .catch(() => {
          localStorage.removeItem('buzzmeet_token');
          localStorage.removeItem('buzzmeet_user');
          setUser(null);
        })
        .finally(() => setLoading(false));
    } else {
      setLoading(false);
    }
  }, []);

  async function login(email, password) {
    const data = await apiLogin(email, password);
    localStorage.setItem('buzzmeet_token', data.accessToken);
    const me = {
      employeeId: data.employeeId,
      email: data.email,
      roles: data.roles,
      firstName: data.firstName,
      lastName: data.lastName,
      title: data.title,
    };
    // Fetch full profile
    try {
      const profile = await getMe();
      Object.assign(me, profile);
    } catch {
      // use login response data
    }
    setUser(me);
    localStorage.setItem('buzzmeet_user', JSON.stringify(me));
    return me;
  }

  function logout() {
    localStorage.removeItem('buzzmeet_token');
    localStorage.removeItem('buzzmeet_user');
    setUser(null);
  }

  function hasRole(role) {
    return user?.roles?.includes(role) || false;
  }

  function isAdmin() {
    return hasRole('ROLE_ADMIN');
  }

  function isManager() {
    return hasRole('ROLE_ADMIN') || hasRole('ROLE_MANAGER');
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, logout, hasRole, isAdmin, isManager }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
