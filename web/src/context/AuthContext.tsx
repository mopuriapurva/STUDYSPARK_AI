import React, { createContext, useContext, useEffect, useState } from 'react';
import { api } from '../api/client';
import { LanguageCode, translations } from '../i18n/translations';

export interface UserSummary {
  id: number;
  email: string;
  fullName: string;
  role: string;
  avatarUrl?: string;
  bio?: string;
  institution?: string;
  gradeOrSemester?: string;
  targetExam?: string;
  dailyStudyGoalMinutes: number;
  xpPoints: number;
  level: number;
  currentStreak: number;
  longestStreak: number;
  language: LanguageCode;
  themeMode: 'light' | 'dark';
  accentColor: string;
  notificationsEnabled: boolean;
}

interface AuthContextType {
  user: UserSummary | null;
  token: string | null;
  loading: boolean;
  theme: 'light' | 'dark';
  language: LanguageCode;
  t: (key: string) => string;
  login: (email: string, password: string) => Promise<void>;
  signup: (fullName: string, email: string, password: string) => Promise<void>;
  logout: () => void;
  refreshUser: () => Promise<void>;
  toggleTheme: () => Promise<void>;
  setLanguage: (lang: LanguageCode) => Promise<void>;
}

const AuthContext = createContext<AuthContextType | null>(null);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem('studyspark_token'));
  const [user, setUser] = useState<UserSummary | null>(() => {
    const raw = localStorage.getItem('studyspark_user');
    return raw ? JSON.parse(raw) : null;
  });
  const [loading, setLoading] = useState(false);
  const [theme, setTheme] = useState<'light' | 'dark'>(() => {
    return (localStorage.getItem('studyspark_theme') as 'light' | 'dark') || 'light';
  });
  const [language, setLanguageState] = useState<LanguageCode>(() => {
    return (localStorage.getItem('studyspark_lang') as LanguageCode) || 'en';
  });

  useEffect(() => {
    const root = document.documentElement;
    if (theme === 'dark') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    localStorage.setItem('studyspark_theme', theme);
  }, [theme]);

  useEffect(() => {
    if (token) {
      refreshUser().catch(() => {
        logout();
      });
    }
  }, [token]);

  const refreshUser = async () => {
    if (!localStorage.getItem('studyspark_token')) return;
    setLoading(true);
    try {
      const { data } = await api.get<UserSummary>('/users/me');
      setUser(data);
      localStorage.setItem('studyspark_user', JSON.stringify(data));
      if (data.themeMode === 'dark' || data.themeMode === 'light') {
        setTheme(data.themeMode);
      }
      if (data.language) {
        setLanguageState(data.language);
        localStorage.setItem('studyspark_lang', data.language);
      }
    } finally {
      setLoading(false);
    }
  };

  const login = async (email: string, password: string) => {
    const { data } = await api.post('/auth/login', { email, password });
    localStorage.setItem('studyspark_token', data.token);
    localStorage.setItem('studyspark_user', JSON.stringify(data.user));
    setToken(data.token);
    setUser(data.user);
    if (data.user?.themeMode) setTheme(data.user.themeMode);
    if (data.user?.language) setLanguageState(data.user.language);
  };

  const signup = async (fullName: string, email: string, password: string) => {
    const { data } = await api.post('/auth/signup', { fullName, email, password });
    localStorage.setItem('studyspark_token', data.token);
    localStorage.setItem('studyspark_user', JSON.stringify(data.user));
    setToken(data.token);
    setUser(data.user);
  };

  const logout = () => {
    localStorage.removeItem('studyspark_token');
    localStorage.removeItem('studyspark_user');
    setToken(null);
    setUser(null);
  };

  const toggleTheme = async () => {
    const next = theme === 'light' ? 'dark' : 'light';
    setTheme(next);
    if (token) {
      await api.put('/users/me', { themeMode: next }).catch(() => {});
    }
  };

  const setLanguage = async (lang: LanguageCode) => {
    setLanguageState(lang);
    localStorage.setItem('studyspark_lang', lang);
    if (token) {
      await api.put('/users/me', { language: lang }).catch(() => {});
    }
  };

  const t = (key: string) => translations[language]?.[key] || translations.en[key] || key;

  return (
    <AuthContext.Provider
      value={{ user, token, loading, theme, language, t, login, signup, logout, refreshUser, toggleTheme, setLanguage }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
};
