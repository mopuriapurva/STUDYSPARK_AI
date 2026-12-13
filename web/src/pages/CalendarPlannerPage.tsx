import React, { useEffect, useState } from 'react';
import { Calendar as CalIcon, Clock, Plus, Trash2, GraduationCap } from 'lucide-react';
import { api } from '../api/client';

const DAYS = ['', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];

export const CalendarPlannerPage: React.FC = () => {
  const [exams, setExams] = useState<any[]>([]);
  const [tasks, setTasks] = useState<any[]>([]);
  const [examTitle, setExamTitle] = useState('');
  const [examDate, setExamDate] = useState('');

  const load = async () => {
    const [e, t] = await Promise.all([api.get('/academics/exams'), api.get('/tasks')]);
    setExams(e.data);
    setTasks(t.data);
  };

  useEffect(() => {
    load();
  }, []);

  const addExam = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!examTitle.trim() || !examDate) return;
    await api.post('/academics/exams', { title: examTitle.trim(), examDate, readinessPercent: 40 });
    setExamTitle('');
    setExamDate('');
    await load();
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Calendar & Exam Planner</h1>
        <p className="text-sm text-slate-500">Plan your daily schedule, deadlines, and upcoming examinations</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Exam Planner */}
        <div className="card p-6 space-y-4">
          <h2 className="font-semibold flex items-center gap-2">
            <GraduationCap className="w-4 h-4 text-[#6C63FF]" /> Exam Planner
          </h2>
          <form onSubmit={addExam} className="flex flex-col sm:flex-row gap-2">
            <input value={examTitle} onChange={(e) => setExamTitle(e.target.value)} placeholder="Exam Name (e.g., Midterm)" className="input-field" />
            <input type="date" value={examDate} onChange={(e) => setExamDate(e.target.value)} className="input-field sm:w-44" />
            <button type="submit" className="btn-primary shrink-0"><Plus className="w-4 h-4" /> Add</button>
          </form>
          <div className="space-y-2">
            {exams.map((ex) => (
              <div key={ex.id} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] flex items-center justify-between">
                <div>
                  <div className="font-medium text-sm">{ex.title}</div>
                  <div className="text-xs text-slate-500">{ex.examDate} • Readiness: {ex.readinessPercent}%</div>
                </div>
                <button
                  onClick={() => {
                    if (window.confirm('Are you sure you want to delete this exam?')) {
                      api.delete(`/academics/exams/${ex.id}`).then(load);
                    }
                  }}
                  className="text-red-500 p-1"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        </div>

        {/* Upcoming Deadlines */}
        <div className="card p-6 space-y-4">
          <h2 className="font-semibold flex items-center gap-2">
            <CalIcon className="w-4 h-4 text-[#6C63FF]" /> Task & Assignment Deadlines
          </h2>
          <div className="space-y-2 max-h-96 overflow-y-auto">
            {tasks.filter((t) => t.dueDate).length === 0 ? (
              <p className="text-xs text-slate-500">No tasks with due dates yet.</p>
            ) : (
              tasks
                .filter((t) => t.dueDate)
                .map((t) => (
                  <div key={t.id} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] flex items-center justify-between text-sm">
                    <span className={t.status === 'COMPLETED' ? 'line-through text-slate-400' : 'font-medium'}>{t.title}</span>
                    <span className="text-xs text-[#6C63FF] font-semibold">{t.dueDate}</span>
                  </div>
                ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

export const TimetablePage: React.FC = () => {
  const [classes, setClasses] = useState<any[]>([]);
  const [title, setTitle] = useState('');
  const [dayOfWeek, setDayOfWeek] = useState(1);
  const [startTime, setStartTime] = useState('09:00');
  const [endTime, setEndTime] = useState('10:00');
  const [room, setRoom] = useState('');

  const load = async () => {
    const { data } = await api.get('/timetable');
    setClasses(data);
  };

  useEffect(() => {
    load();
  }, []);

  const addClass = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await api.post('/timetable', { title: title.trim(), dayOfWeek, startTime, endTime, room });
    setTitle('');
    setRoom('');
    await load();
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Weekly Class Timetable</h1>
        <p className="text-sm text-slate-500">Manage your weekly classes and lecture rooms</p>
      </div>

      <form onSubmit={addClass} className="card p-4 grid grid-cols-1 sm:grid-cols-6 gap-3">
        <input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Class / Subject" className="input-field sm:col-span-2" />
        <select value={dayOfWeek} onChange={(e) => setDayOfWeek(Number(e.target.value))} className="input-field">
          {[1, 2, 3, 4, 5, 6, 7].map((d) => (
            <option key={d} value={d}>{DAYS[d]}</option>
          ))}
        </select>
        <input type="time" value={startTime} onChange={(e) => setStartTime(e.target.value)} className="input-field" />
        <input type="time" value={endTime} onChange={(e) => setEndTime(e.target.value)} className="input-field" />
        <button type="submit" className="btn-primary"><Plus className="w-4 h-4" /> Add Class</button>
      </form>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {[1, 2, 3, 4, 5, 6].map((d) => {
          const dayClasses = classes.filter((c) => c.dayOfWeek === d);
          return (
            <div key={d} className="card p-4 space-y-3">
              <div className="font-semibold text-sm flex items-center gap-2">
                <Clock className="w-4 h-4 text-[#6C63FF]" /> {DAYS[d]}
              </div>
              {dayClasses.length === 0 ? (
                <p className="text-xs text-slate-400">No classes</p>
              ) : (
                dayClasses.map((c) => (
                  <div key={c.id} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] flex items-center justify-between text-xs">
                    <div>
                      <div className="font-semibold text-sm">{c.title}</div>
                      <div className="text-slate-500">{c.startTime} - {c.endTime} {c.room ? `• ${c.room}` : ''}</div>
                    </div>
                    <button
                      onClick={() => {
                        if (window.confirm('Are you sure you want to delete this class?')) {
                          api.delete(`/timetable/${c.id}`).then(load);
                        }
                      }}
                      className="text-red-500 p-1"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ))
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
};
