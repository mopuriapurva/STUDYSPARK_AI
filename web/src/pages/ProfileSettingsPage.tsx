import React, { useState } from 'react';
import { User, Settings, HelpCircle, Info, Moon, Sun, Check } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { api, getErrorMessage } from '../api/client';
import { LanguageCode } from '../i18n/translations';

export const ProfileSettingsPage: React.FC = () => {
  const { user, theme, toggleTheme, language, setLanguage, refreshUser } = useAuth();
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [institution, setInstitution] = useState(user?.institution || '');
  const [gradeOrSemester, setGradeOrSemester] = useState(user?.gradeOrSemester || '');
  const [targetExam, setTargetExam] = useState(user?.targetExam || '');
  const [dailyGoal, setDailyGoal] = useState(user?.dailyStudyGoalMinutes || 120);
  const [bio, setBio] = useState(user?.bio || '');
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState('');

  const saveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSaved(false);
    try {
      await api.put('/users/me', {
        fullName,
        institution,
        gradeOrSemester,
        targetExam,
        dailyStudyGoalMinutes: Number(dailyGoal),
        bio,
      });
      await refreshUser();
      setSaved(true);
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <div>
        <h1 className="text-2xl font-bold">Profile & Settings</h1>
        <p className="text-sm text-slate-500">Manage your account, appearance, language & preferences</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <form onSubmit={saveProfile} className="card p-6 lg:col-span-2 space-y-4">
          <h2 className="font-semibold flex items-center gap-2"><User className="w-4 h-4 text-[#6C63FF]" /> Edit Profile</h2>
          {error && <span className="error">{error}</span>}
          {saved && <div className="text-xs text-emerald-600 flex items-center gap-1"><Check className="w-4 h-4" /> Profile updated!</div>}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium mb-1">Full Name</label>
              <input value={fullName} onChange={(e) => setFullName(e.target.value)} className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Institution</label>
              <input value={institution} onChange={(e) => setInstitution(e.target.value)} placeholder="School / College" className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Grade / Semester</label>
              <input value={gradeOrSemester} onChange={(e) => setGradeOrSemester(e.target.value)} placeholder="e.g., B.Tech Sem 6" className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Target Exam</label>
              <input value={targetExam} onChange={(e) => setTargetExam(e.target.value)} placeholder="e.g., GATE / Finals" className="input-field" />
            </div>
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Daily Study Goal (minutes)</label>
            <input type="number" min={15} max={720} value={dailyGoal} onChange={(e) => setDailyGoal(Number(e.target.value))} className="input-field w-40" />
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Bio</label>
            <textarea value={bio} onChange={(e) => setBio(e.target.value)} rows={3} className="input-field" />
          </div>
          <button type="submit" className="btn-primary">Save Changes</button>
        </form>

        <div className="space-y-4">
          <div className="card p-5 space-y-4">
            <h2 className="font-semibold text-sm flex items-center gap-2"><Settings className="w-4 h-4 text-[#6C63FF]" /> Preferences</h2>
            <div className="flex items-center justify-between text-sm">
              <span>Theme Mode</span>
              <button onClick={toggleTheme} className="btn-secondary py-1.5 px-3 text-xs">
                {theme === 'dark' ? <Sun className="w-3.5 h-3.5" /> : <Moon className="w-3.5 h-3.5" />}
                {theme === 'dark' ? 'Light Mode' : 'Dark Mode'}
              </button>
            </div>
            <div className="flex items-center justify-between text-sm">
              <span>Language</span>
              <select value={language} onChange={(e) => setLanguage(e.target.value as LanguageCode)} className="input-field w-32">
                <option value="en">English</option>
                <option value="te">తెలుగు (Telugu)</option>
                <option value="hi">हिंदी (Hindi)</option>
              </select>
            </div>
          </div>

          <div className="card p-5 space-y-2 text-xs text-slate-600 dark:text-slate-400">
            <div className="font-semibold text-slate-900 dark:text-white flex items-center gap-1.5"><HelpCircle className="w-4 h-4 text-[#6C63FF]" /> Help & Support</div>
            <p>Need help? Check your API connection or contact support@studyspark.app.</p>
          </div>

          <div className="card p-5 space-y-2 text-xs text-slate-600 dark:text-slate-400">
            <div className="font-semibold text-slate-900 dark:text-white flex items-center gap-1.5"><Info className="w-4 h-4 text-[#6C63FF]" /> About StudySpark</div>
            <p>StudySpark v1.0.0 — Plan Smart. Study Better. Achieve More.</p>
          </div>
        </div>
      </div>
    </div>
  );
};
