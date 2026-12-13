import React, { useEffect, useState } from 'react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, LineChart, Line, CartesianGrid } from 'recharts';
import { Award, Trophy, TrendingUp, CheckSquare, Plus } from 'lucide-react';
import { api } from '../api/client';

export const ProgressPage: React.FC = () => {
  const [perf, setPerf] = useState<any | null>(null);
  const [attendance, setAttendance] = useState<any[]>([]);
  const [subjects, setSubjects] = useState<any[]>([]);
  const [leaderboard, setLeaderboard] = useState<any[]>([]);
  const [achievements, setAchievements] = useState<any[]>([]);

  // Attendance form
  const [attSubjId, setAttSubjId] = useState<number | ''>('');
  const [attDate, setAttDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [attStatus, setAttStatus] = useState('PRESENT');

  // Academic record form
  const [recTitle, setRecTitle] = useState('');
  const [recScore, setRecScore] = useState('');
  const [recMax, setRecMax] = useState('100');

  const load = async () => {
    const [p, att, sub, lb, ach] = await Promise.all([
      api.get('/analytics/performance'),
      api.get('/attendance/summary'),
      api.get('/subjects'),
      api.get('/users/leaderboard'),
      api.get('/users/achievements'),
    ]);
    setPerf(p.data);
    setAttendance(att.data);
    setSubjects(sub.data);
    setLeaderboard(lb.data);
    setAchievements(ach.data);
  };

  useEffect(() => {
    load();
  }, []);

  const addAttendance = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!attSubjId) return;
    await api.post('/attendance', { subjectId: Number(attSubjId), recordDate: attDate, status: attStatus });
    await load();
  };

  const addRecord = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!recTitle.trim() || !recScore) return;
    await api.post('/academics/records', { title: recTitle.trim(), score: Number(recScore), maxScore: Number(recMax) });
    setRecTitle('');
    setRecScore('');
    await load();
  };

  if (!perf) return <div className="p-8 text-center text-slate-500">Loading analytics...</div>;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Academic Performance & Analytics</h1>
        <p className="text-sm text-slate-500">Study hours, strength/weakness report, attendance & leaderboard</p>
      </div>

      {/* Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
        <div className="card p-5">
          <div className="text-xs text-slate-500">Total Study Hours</div>
          <div className="text-2xl font-bold mt-1">{perf.totalStudyHours} hrs</div>
        </div>
        <div className="card p-5">
          <div className="text-xs text-slate-500">Average Quiz Score</div>
          <div className="text-2xl font-bold mt-1">{perf.averageQuizScore}%</div>
        </div>
        <div className="card p-5">
          <div className="text-xs text-slate-500">Exam Readiness</div>
          <div className="text-2xl font-bold mt-1">{perf.examReadinessPercent}%</div>
        </div>
        <div className="card p-5">
          <div className="text-xs text-slate-500">Achievements Unlocked</div>
          <div className="text-2xl font-bold mt-1">{achievements.filter((a) => a.unlocked).length} / {achievements.length}</div>
        </div>
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card p-5">
          <h2 className="font-semibold text-sm mb-4 flex items-center gap-2"><TrendingUp className="w-4 h-4 text-[#6C63FF]" /> Weekly Study Minutes</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={perf.weeklyGraph}>
                <CartesianGrid strokeDasharray="3 3" opacity={0.15} />
                <XAxis dataKey="day" fontSize={12} />
                <YAxis fontSize={12} />
                <Tooltip />
                <Bar dataKey="minutes" fill="#6C63FF" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card p-5">
          <h2 className="font-semibold text-sm mb-4">30-Day Study Trend</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={perf.monthlyGraph}>
                <CartesianGrid strokeDasharray="3 3" opacity={0.15} />
                <XAxis dataKey="date" hide />
                <YAxis fontSize={12} />
                <Tooltip />
                <Line type="monotone" dataKey="minutes" stroke="#6C63FF" strokeWidth={2} dot={false} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Attendance & Marks */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card p-5 space-y-4">
          <h2 className="font-semibold text-sm flex items-center gap-2"><CheckSquare className="w-4 h-4 text-[#6C63FF]" /> Attendance Tracker</h2>
          <form onSubmit={addAttendance} className="flex flex-wrap gap-2">
            <select value={attSubjId} onChange={(e) => setAttSubjId(e.target.value ? Number(e.target.value) : '')} className="input-field flex-1">
              <option value="">Select Subject</option>
              {subjects.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
            </select>
            <input type="date" value={attDate} onChange={(e) => setAttDate(e.target.value)} className="input-field w-36" />
            <select value={attStatus} onChange={(e) => setAttStatus(e.target.value)} className="input-field w-28">
              <option value="PRESENT">Present</option>
              <option value="ABSENT">Absent</option>
              <option value="LATE">Late</option>
            </select>
            <button type="submit" className="btn-primary"><Plus className="w-4 h-4" /></button>
          </form>
          <div className="space-y-2">
            {attendance.map((a) => (
              <div key={a.subjectId} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] flex justify-between text-xs">
                <span className="font-medium">{a.subjectName} ({a.present}/{a.total})</span>
                <span className={`font-bold ${a.percentage < 75 ? 'text-red-500' : 'text-emerald-500'}`}>{a.percentage}%</span>
              </div>
            ))}
          </div>
        </div>

        <div className="card p-5 space-y-4">
          <h2 className="font-semibold text-sm">Academic Marks Tracker</h2>
          <form onSubmit={addRecord} className="flex flex-wrap gap-2">
            <input value={recTitle} onChange={(e) => setRecTitle(e.target.value)} placeholder="Assessment Title" className="input-field flex-1" />
            <input type="number" value={recScore} onChange={(e) => setRecScore(e.target.value)} placeholder="Score" className="input-field w-20" />
            <input type="number" value={recMax} onChange={(e) => setRecMax(e.target.value)} placeholder="Max" className="input-field w-20" />
            <button type="submit" className="btn-primary"><Plus className="w-4 h-4" /></button>
          </form>
          <div className="space-y-2 max-h-48 overflow-y-auto">
            {perf.academicRecords.map((r: any) => (
              <div key={r.id} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] flex justify-between text-xs">
                <span className="font-medium">{r.title}</span>
                <span className="font-semibold text-[#6C63FF]">{r.score}/{r.maxScore} ({r.percentage}%)</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Achievements & Leaderboard */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card p-5 space-y-3">
          <h2 className="font-semibold text-sm flex items-center gap-2"><Award className="w-4 h-4 text-amber-500" /> Achievement Badges</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            {achievements.map((a) => (
              <div key={a.id} className={`p-3 rounded-xl border text-xs ${a.unlocked ? 'border-[#6C63FF] bg-[#6C63FF]/5' : 'border-slate-200 dark:border-slate-800 opacity-55'}`}>
                <div className="font-semibold">{a.title} (+{a.xpReward} XP)</div>
                <div className="text-slate-500 mt-0.5">{a.description}</div>
              </div>
            ))}
          </div>
        </div>

        <div className="card p-5 space-y-3">
          <h2 className="font-semibold text-sm flex items-center gap-2"><Trophy className="w-4 h-4 text-amber-500" /> Global Leaderboard</h2>
          <div className="space-y-2">
            {leaderboard.map((u) => (
              <div key={u.userId} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] flex items-center justify-between text-xs">
                <div>
                  <span className="font-bold mr-2">#{u.rank}</span>
                  <span className="font-medium">{u.fullName}</span>
                </div>
                <div className="text-[#6C63FF] font-semibold">Lvl {u.level} • {u.xpPoints} XP</div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
