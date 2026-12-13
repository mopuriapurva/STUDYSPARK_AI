import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  CheckCircle2,
  Clock,
  Flame,
  Sparkles,
  BookOpen,
  Calendar,
  Plus,
  Timer,
  AlertCircle,
  Trophy,
} from 'lucide-react';
import { api, getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';

interface DashboardData {
  todayTasks: any[];
  todayClasses: any[];
  upcomingExams: any[];
  pendingAssignmentsCount: number;
  totalTasks: number;
  completedTasks: number;
  overdueTasks: number;
  todayStudyMinutes: number;
  dailyGoalMinutes: number;
  dailyProgressPercent: number;
  productivityScore: number;
  currentStreak: number;
  xpPoints: number;
  level: number;
  unreadNotifications: number;
}

export const DashboardPage: React.FC = () => {
  const { user, t } = useAuth();
  const [data, setData] = useState<DashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api
      .get<DashboardData>('/analytics/dashboard')
      .then((res) => setData(res.data))
      .catch((err) => setError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return <div className="p-8 text-center text-slate-500">Loading your dashboard...</div>;
  }

  return (
    <div id="dashboard" className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">
            {t('welcomeBack')}, {user?.fullName?.split(' ')[0] || 'Student'}
          </h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Here is your academic overview for today.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link to="/tasks" className="btn-primary">
            <Plus className="w-4 h-4" /> Add Task
          </Link>
          <Link to="/focus" className="btn-secondary">
            <Timer className="w-4 h-4" /> Start Focus
          </Link>
          <Link to="/ai" className="btn-secondary">
            <Sparkles className="w-4 h-4 text-[#6C63FF]" /> Ask AI
          </Link>
        </div>
      </div>

      {error && <div className="error">{error}</div>}

      {/* Top Metrics */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="card p-5">
          <div className="flex items-center justify-between mb-2">
            <span className="text-xs font-medium text-slate-500">{t('productivityScore')}</span>
            <Trophy className="w-4 h-4 text-[#6C63FF]" />
          </div>
          <div className="text-2xl font-bold">{data?.productivityScore ?? 0}%</div>
          <div className="w-full h-2 bg-slate-100 dark:bg-slate-800 rounded-full mt-3 overflow-hidden">
            <div
              className="h-full bg-[#6C63FF] rounded-full"
              style={{ width: `${data?.productivityScore ?? 0}%` }}
            />
          </div>
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between mb-2">
            <span className="text-xs font-medium text-slate-500">{t('dailyGoal')}</span>
            <Clock className="w-4 h-4 text-emerald-500" />
          </div>
          <div className="text-2xl font-bold">
            {data?.todayStudyMinutes ?? 0}{' '}
            <span className="text-sm font-normal text-slate-500">/ {data?.dailyGoalMinutes ?? 120} min</span>
          </div>
          <div className="w-full h-2 bg-slate-100 dark:bg-slate-800 rounded-full mt-3 overflow-hidden">
            <div
              className="h-full bg-emerald-500 rounded-full"
              style={{ width: `${data?.dailyProgressPercent ?? 0}%` }}
            />
          </div>
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between mb-2">
            <span className="text-xs font-medium text-slate-500">{t('studyStreak')}</span>
            <Flame className="w-4 h-4 text-amber-500" />
          </div>
          <div className="text-2xl font-bold">{data?.currentStreak ?? 0} Days</div>
          <p className="text-xs text-slate-500 mt-2">
            Level {data?.level ?? 1} • {data?.xpPoints ?? 0} XP
          </p>
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between mb-2">
            <span className="text-xs font-medium text-slate-500">Tasks & Assignments</span>
            <CheckCircle2 className="w-4 h-4 text-indigo-500" />
          </div>
          <div className="text-2xl font-bold">
            {data?.completedTasks ?? 0} / {data?.totalTasks ?? 0}
          </div>
          <p className="text-xs text-slate-500 mt-2">
            {data?.pendingAssignmentsCount ?? 0} pending assignments •{' '}
            <span className={data?.overdueTasks ? 'text-red-500 font-medium' : ''}>
              {data?.overdueTasks ?? 0} overdue
            </span>
          </p>
        </div>
      </div>

      {/* Main Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Today's Tasks */}
        <div className="card p-5 lg:col-span-2">
          <div className="flex items-center justify-between mb-4">
            <h2 className="font-semibold flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 text-[#6C63FF]" />
              {t('todayTasks')}
            </h2>
            <Link to="/tasks" className="text-xs text-[#6C63FF] font-medium hover:underline">
              View all
            </Link>
          </div>
          {data?.todayTasks?.length ? (
            <div className="space-y-2.5">
              {data.todayTasks.map((task) => (
                <div
                  key={task.id}
                  className="flex items-center justify-between p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] border border-slate-200/60 dark:border-slate-800"
                >
                  <div>
                    <div className="text-sm font-medium">{task.title}</div>
                    <div className="text-xs text-slate-500">
                      {task.category} • Priority: {task.priority}
                      {task.dueDate ? ` • Due ${task.dueDate}` : ''}
                    </div>
                  </div>
                  <span className="text-xs px-2.5 py-1 rounded-lg bg-[#6C63FF]/10 text-[#6C63FF] font-medium">
                    {task.status}
                  </span>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-sm text-slate-500 py-6 text-center">No pending tasks for today. Great job!</p>
          )}
        </div>

        {/* Today's Classes & Upcoming Exams */}
        <div className="space-y-6">
          <div className="card p-5">
            <div className="flex items-center justify-between mb-4">
              <h2 className="font-semibold flex items-center gap-2">
                <BookOpen className="w-4 h-4 text-[#6C63FF]" />
                {t('upcomingClasses')}
              </h2>
              <Link to="/timetable" className="text-xs text-[#6C63FF] font-medium hover:underline">
                Timetable
              </Link>
            </div>
            {data?.todayClasses?.length ? (
              <div className="space-y-2">
                {data.todayClasses.map((cls) => (
                  <div key={cls.id} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] text-sm">
                    <div className="font-medium">{cls.title}</div>
                    <div className="text-xs text-slate-500">
                      {cls.startTime} - {cls.endTime} {cls.room ? `• ${cls.room}` : ''}
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <p className="text-xs text-slate-500">No classes scheduled today.</p>
            )}
          </div>

          <div className="card p-5">
            <div className="flex items-center justify-between mb-4">
              <h2 className="font-semibold flex items-center gap-2">
                <Calendar className="w-4 h-4 text-amber-500" />
                {t('upcomingExams')}
              </h2>
              <Link to="/calendar" className="text-xs text-[#6C63FF] font-medium hover:underline">
                Exam Planner
              </Link>
            </div>
            {data?.upcomingExams?.length ? (
              <div className="space-y-2">
                {data.upcomingExams.map((ex) => (
                  <div key={ex.id} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] text-sm flex justify-between items-center">
                    <div>
                      <div className="font-medium">{ex.title}</div>
                      <div className="text-xs text-slate-500">{ex.examDate}</div>
                    </div>
                    <span className="text-xs font-semibold text-[#6C63FF]">{ex.readinessPercent}% ready</span>
                  </div>
                ))}
              </div>
            ) : (
              <p className="text-xs text-slate-500">No upcoming exams added.</p>
            )}
          </div>

          {(data?.unreadNotifications ?? 0) > 0 && (
            <Link to="/notifications" className="card p-4 flex items-center gap-3 hover:border-[#6C63FF] transition-colors">
              <AlertCircle className="w-5 h-5 text-[#6C63FF]" />
              <div className="text-xs font-medium">
                You have {data?.unreadNotifications} unread notification(s)
              </div>
            </Link>
          )}
        </div>
      </div>
    </div>
  );
};
