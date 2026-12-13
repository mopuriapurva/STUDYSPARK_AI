import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Bell, CheckCheck, Search } from 'lucide-react';
import { api } from '../api/client';

export const NotificationsPage: React.FC = () => {
  const [items, setItems] = useState<any[]>([]);

  const load = async () => {
    const { data } = await api.get('/notifications');
    setItems(data);
  };

  useEffect(() => {
    load();
  }, []);

  return (
    <div className="space-y-6 max-w-3xl">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold flex items-center gap-2"><Bell className="w-6 h-6 text-[#6C63FF]" /> Notifications</h1>
        <button onClick={() => api.post('/notifications/read-all').then(load)} className="btn-secondary text-xs">
          <CheckCheck className="w-4 h-4" /> Mark all read
        </button>
      </div>
      <div className="space-y-2">
        {items.length === 0 ? (
          <div className="card p-8 text-center text-slate-500 text-sm">No notifications.</div>
        ) : (
          items.map((n) => (
            <div key={n.id} className={`card p-4 flex items-start justify-between ${n.isRead === 0 ? 'border-[#6C63FF]' : ''}`}>
              <div>
                <div className="font-semibold text-sm">{n.title}</div>
                <div className="text-xs text-slate-500 mt-1">{n.message}</div>
              </div>
              {n.isRead === 0 && (
                <button onClick={() => api.patch(`/notifications/${n.id}/read`).then(load)} className="text-xs text-[#6C63FF] font-medium">
                  Mark read
                </button>
              )}
            </div>
          ))
        )}
      </div>
    </div>
  );
};

export const SearchPage: React.FC = () => {
  const [params] = useSearchParams();
  const q = params.get('q') || '';
  const [results, setResults] = useState<{ tasks: any[]; notes: any[]; subjects: any[] }>({ tasks: [], notes: [], subjects: [] });

  useEffect(() => {
    if (q.trim()) {
      api.get('/analytics/search', { params: { q } }).then((r) => setResults(r.data));
    }
  }, [q]);

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold flex items-center gap-2"><Search className="w-6 h-6 text-[#6C63FF]" /> Search Results for "{q}"</h1>
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="card p-4 space-y-2">
          <h2 className="font-semibold text-sm">Tasks ({results.tasks.length})</h2>
          {results.tasks.map((t) => <div key={t.id} className="p-2 rounded-lg bg-slate-50 dark:bg-[#12131A] text-xs">{t.title}</div>)}
        </div>
        <div className="card p-4 space-y-2">
          <h2 className="font-semibold text-sm">Notes ({results.notes.length})</h2>
          {results.notes.map((n) => <div key={n.id} className="p-2 rounded-lg bg-slate-50 dark:bg-[#12131A] text-xs">{n.title}</div>)}
        </div>
        <div className="card p-4 space-y-2">
          <h2 className="font-semibold text-sm">Subjects ({results.subjects.length})</h2>
          {results.subjects.map((s) => <div key={s.id} className="p-2 rounded-lg bg-slate-50 dark:bg-[#12131A] text-xs">{s.name}</div>)}
        </div>
      </div>
    </div>
  );
};
