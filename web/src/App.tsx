import React from 'react';
import { HashRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { Layout } from './components/Layout';
import { OnboardingPage, LoginPage, SignupPage, ForgotPasswordFlowPage } from './pages/AuthPages';
import { DashboardPage } from './pages/DashboardPage';
import { TasksPage } from './pages/TasksPage';
import { FocusPage } from './pages/FocusPage';
import { NotesPage } from './pages/NotesPage';
import { StudyHubPage } from './pages/StudyHubPage';
import { CalendarPlannerPage, TimetablePage } from './pages/CalendarPlannerPage';
import { AiHubPage } from './pages/AiHubPage';
import { ProgressPage } from './pages/ProgressPage';
import { GoalsPage, StudyGroupsPage } from './pages/GoalsGroupsPages';
import { ProfileSettingsPage } from './pages/ProfileSettingsPage';
import { NotificationsPage, SearchPage } from './pages/SearchNotificationsPages';

const ProtectedRoute: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { token } = useAuth();
  if (!token) return <Navigate to="/login" replace />;
  return <>{children}</>;
};

export function App() {
  return (
    <AuthProvider>
      <HashRouter>
        <Routes>
          <Route path="/onboarding" element={<OnboardingPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/signup" element={<SignupPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordFlowPage />} />

          <Route
            path="/"
            element={
              <ProtectedRoute>
                <Layout />
              </ProtectedRoute>
            }
          >
            <Route index element={<Navigate to="/dashboard" replace />} />
            <Route path="dashboard" element={<DashboardPage />} />
            <Route path="tasks" element={<TasksPage />} />
            <Route path="notes" element={<NotesPage />} />
            <Route path="study" element={<StudyHubPage />} />
            <Route path="calendar" element={<CalendarPlannerPage />} />
            <Route path="timetable" element={<TimetablePage />} />
            <Route path="focus" element={<FocusPage />} />
            <Route path="goals" element={<GoalsPage />} />
            <Route path="groups" element={<StudyGroupsPage />} />
            <Route path="ai" element={<AiHubPage />} />
            <Route path="progress" element={<ProgressPage />} />
            <Route path="profile" element={<ProfileSettingsPage />} />
            <Route path="notifications" element={<NotificationsPage />} />
            <Route path="search" element={<SearchPage />} />
          </Route>

          <Route path="*" element={<Navigate to="/login" replace />} />
        </Routes>
      </HashRouter>
    </AuthProvider>
  );
}

export default App;
