import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  CheckSquare,
  BookOpen,
  Calendar,
  Timer,
  Sparkles,
  BarChart3,
  User,
  Bell,
  Search,
  Sun,
  Moon,
  Menu,
  X,
  Flame,
  LogOut,
  FileText,
  Clock,
  Target,
  Users,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { LanguageCode } from '../i18n/translations';

export const Layout: React.FC = () => {
  const { user, theme, toggleTheme, language, setLanguage, logout, t } = useAuth();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const navigate = useNavigate();

  const navItems = [
    { to: '/dashboard', label: t('dashboard'), icon: LayoutDashboard },
    { to: '/tasks', label: t('tasks'), icon: CheckSquare },
    { to: '/notes', label: t('notes'), icon: FileText },
    { to: '/study', label: t('study'), icon: BookOpen },
    { to: '/calendar', label: t('calendar'), icon: Calendar },
    { to: '/timetable', label: t('timetable'), icon: Clock },
    { to: '/focus', label: t('focus'), icon: Timer },
    { to: '/goals', label: t('goals'), icon: Target },
    { to: '/groups', label: t('studyGroups'), icon: Users },
    { to: '/ai', label: t('aiAssistant'), icon: Sparkles },
    { to: '/progress', label: t('progress'), icon: BarChart3 },
    { to: '/profile', label: t('profileSettings'), icon: User },
  ];

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    if (searchQuery.trim()) {
      navigate(`/search?q=${encodeURIComponent(searchQuery.trim())}`);
    }
  };

  return (
    <div className="min-h-screen flex bg-[#F8F9FC] dark:bg-[#12131A]">
      {/* Mobile overlay */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 bg-black/40 z-30 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* Sidebar */}
      <aside
        className={`fixed lg:static inset-y-0 left-0 z-40 w-64 bg-white dark:bg-[#1E202B] border-r border-slate-200 dark:border-slate-800 flex flex-col transition-transform duration-200 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        }`}
      >
        <div className="h-16 px-5 flex items-center justify-between border-b border-slate-200 dark:border-slate-800">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-[#6C63FF] flex items-center justify-center text-white font-bold shadow-sm">
              S
            </div>
            <div>
              <div className="font-bold text-slate-900 dark:text-white leading-tight">StudySpark</div>
              <div className="text-[11px] text-slate-500 dark:text-slate-400">Plan Smart. Study Better.</div>
            </div>
          </div>
          <button onClick={() => setSidebarOpen(false)} className="lg:hidden p-1 text-slate-500">
            <X className="w-5 h-5" />
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto p-3 space-y-1">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                onClick={() => setSidebarOpen(false)}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-[#6C63FF] text-white shadow-sm'
                      : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
                  }`
                }
              >
                <Icon className="w-4 h-4 shrink-0" />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="p-3 border-t border-slate-200 dark:border-slate-800">
          <button
            onClick={() => {
              logout();
              navigate('/login');
            }}
            className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium text-red-500 hover:bg-red-50 dark:hover:bg-red-950/30 transition-colors"
          >
            <LogOut className="w-4 h-4" />
            <span>{t('logout')}</span>
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-16 bg-white dark:bg-[#1E202B] border-b border-slate-200 dark:border-slate-800 px-4 lg:px-6 flex items-center justify-between gap-4 sticky top-0 z-20">
          <div className="flex items-center gap-3 flex-1 max-w-md">
            <button
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden p-2 rounded-xl hover:bg-slate-100 dark:hover:bg-slate-800"
              aria-label="Open menu"
            >
              <Menu className="w-5 h-5" />
            </button>
            <form onSubmit={handleSearch} className="relative flex-1">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder={t('search') + ' tasks, notes, subjects...'}
                className="w-full pl-9 pr-4 py-2 rounded-xl bg-slate-100 dark:bg-[#12131A] text-sm border border-transparent focus:border-[#6C63FF] focus:bg-white dark:focus:bg-[#12131A] focus:outline-none"
              />
            </form>
          </div>

          <div className="flex items-center gap-2 sm:gap-3">
            <div className="hidden sm:flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-50 dark:bg-amber-950/30 text-amber-600 dark:text-amber-400 text-xs font-semibold">
              <Flame className="w-4 h-4" />
              <span>{user?.currentStreak || 0}d</span>
              <span className="text-slate-400">•</span>
              <span>Lvl {user?.level || 1}</span>
            </div>

            <select
              value={language}
              onChange={(e) => setLanguage(e.target.value as LanguageCode)}
              className="px-2.5 py-1.5 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-medium border-none focus:outline-none"
              aria-label="Language"
            >
              <option value="en">EN</option>
              <option value="te">తెలుగు</option>
              <option value="hi">हिंदी</option>
            </select>

            <button
              onClick={toggleTheme}
              className="p-2 rounded-xl hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-600 dark:text-slate-300"
              aria-label="Toggle theme"
            >
              {theme === 'dark' ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>

            <button
              onClick={() => navigate('/notifications')}
              className="p-2 rounded-xl hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-600 dark:text-slate-300 relative"
              aria-label="Notifications"
            >
              <Bell className="w-4 h-4" />
            </button>

            <button
              onClick={() => navigate('/profile')}
              className="w-8 h-8 rounded-full bg-[#6C63FF] text-white text-xs font-bold flex items-center justify-center"
              title={user?.fullName}
            >
              {user?.fullName?.charAt(0)?.toUpperCase() || 'S'}
            </button>
          </div>
        </header>

        <main className="flex-1 p-4 lg:p-6 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
