import React, { useEffect, useState } from 'react';
import { Target, Plus, Trash2, Users, MessageSquare } from 'lucide-react';
import { api, getErrorMessage } from '../api/client';

export const GoalsPage: React.FC = () => {
  const [goals, setGoals] = useState<any[]>([]);
  const [title, setTitle] = useState('');
  const [goalType, setGoalType] = useState('DAILY');
  const [targetValue, setTargetValue] = useState(5);
  const [unit, setUnit] = useState('TASKS');

  const load = async () => {
    const { data } = await api.get('/goals');
    setGoals(data);
  };

  useEffect(() => {
    load();
  }, []);

  const addGoal = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await api.post('/goals', { title: title.trim(), goalType, targetValue, unit });
    setTitle('');
    await load();
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold flex items-center gap-2"><Target className="w-6 h-6 text-[#6C63FF]" /> Study Goals</h1>
        <p className="text-sm text-slate-500">Set daily, weekly, and monthly targets to earn XP</p>
      </div>

      <form onSubmit={addGoal} className="card p-4 flex flex-wrap gap-3">
        <input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Goal Title (e.g., Complete 5 Math Chapters)" className="input-field flex-1" />
        <select value={goalType} onChange={(e) => setGoalType(e.target.value)} className="input-field w-32">
          <option value="DAILY">DAILY</option>
          <option value="WEEKLY">WEEKLY</option>
          <option value="MONTHLY">MONTHLY</option>
        </select>
        <input type="number" min={1} value={targetValue} onChange={(e) => setTargetValue(Number(e.target.value))} className="input-field w-24" />
        <select value={unit} onChange={(e) => setUnit(e.target.value)} className="input-field w-28">
          <option value="TASKS">TASKS</option>
          <option value="MINUTES">MINUTES</option>
          <option value="PAGES">PAGES</option>
        </select>
        <button type="submit" className="btn-primary"><Plus className="w-4 h-4" /> Add Goal</button>
      </form>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {goals.map((g) => {
          const pct = Math.min(100, Math.round((g.currentValue * 100) / Math.max(1, g.targetValue)));
          return (
            <div key={g.id} className="card p-5 space-y-3">
              <div className="flex items-start justify-between">
                <div>
                  <div className="font-semibold">{g.title}</div>
                  <div className="text-xs text-slate-500">{g.goalType} • {g.currentValue}/{g.targetValue} {g.unit}</div>
                </div>
                <button
                  onClick={() => {
                    if (window.confirm('Are you sure you want to delete this goal?')) {
                      api.delete(`/goals/${g.id}`).then(load);
                    }
                  }}
                  className="text-red-500 p-1"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
              <div className="w-full h-2 bg-slate-100 dark:bg-slate-800 rounded-full overflow-hidden">
                <div className="h-full bg-[#6C63FF]" style={{ width: `${pct}%` }} />
              </div>
              <div className="flex justify-between items-center">
                <span className="text-xs font-medium text-[#6C63FF]">{pct}%</span>
                <button
                  onClick={() => api.patch(`/goals/${g.id}/progress`, { delta: 1 }).then(load)}
                  className="btn-secondary py-1 px-3 text-xs"
                >
                  +1 Progress
                </button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

export const StudyGroupsPage: React.FC = () => {
  const [myGroups, setMyGroups] = useState<any[]>([]);
  const [discover, setDiscover] = useState<any[]>([]);
  const [selected, setSelected] = useState<any | null>(null);
  const [groupName, setGroupName] = useState('');
  const [inviteCode, setInviteCode] = useState('');
  const [resTitle, setResTitle] = useState('');
  const [resContent, setResContent] = useState('');
  const [error, setError] = useState('');

  const load = async () => {
    const { data } = await api.get('/groups');
    setMyGroups(data.myGroups);
    setDiscover(data.discover);
  };

  useEffect(() => {
    load();
  }, []);

  const createGroup = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!groupName.trim()) return;
    await api.post('/groups', { name: groupName.trim(), isPublic: true });
    setGroupName('');
    await load();
  };

  const joinByCode = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/groups/join', { inviteCode: inviteCode.trim() });
      setInviteCode('');
      await load();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const openGroup = async (id: number) => {
    const { data } = await api.get(`/groups/${id}`);
    setSelected(data);
  };

  const postResource = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected || !resTitle.trim() || !resContent.trim()) return;
    await api.post(`/groups/${selected.group.id}/resources`, {
      title: resTitle.trim(),
      content: resContent.trim(),
      resourceType: 'FORUM_POST',
    });
    setResTitle('');
    setResContent('');
    await openGroup(selected.group.id);
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold flex items-center gap-2"><Users className="w-6 h-6 text-[#6C63FF]" /> Study Groups & Collaboration</h1>
        <p className="text-sm text-slate-500">Create groups, share notes, discuss doubts & compete with friends</p>
      </div>

      {error && <span className="error">{error}</span>}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <form onSubmit={createGroup} className="card p-4 flex gap-2">
          <input value={groupName} onChange={(e) => setGroupName(e.target.value)} placeholder="New Study Group Name" className="input-field" />
          <button type="submit" className="btn-primary shrink-0">Create</button>
        </form>
        <form onSubmit={joinByCode} className="card p-4 flex gap-2">
          <input value={inviteCode} onChange={(e) => setInviteCode(e.target.value)} placeholder="Enter Invite Code" className="input-field" />
          <button type="submit" className="btn-secondary shrink-0">Join</button>
        </form>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="space-y-3">
          <h2 className="text-sm font-semibold">My Groups</h2>
          {myGroups.map((g) => (
            <div key={g.id} onClick={() => openGroup(g.id)} className="card p-4 cursor-pointer hover:border-[#6C63FF]">
              <div className="font-semibold text-sm">{g.name}</div>
              <div className="text-xs text-slate-500">Invite Code: {g.inviteCode}</div>
            </div>
          ))}
          {discover.length > 0 && (
            <>
              <h2 className="text-sm font-semibold pt-2">Discover Public Groups</h2>
              {discover.map((g) => (
                <div key={g.id} className="card p-4 flex items-center justify-between">
                  <div className="text-sm font-medium">{g.name}</div>
                  <button onClick={() => api.post(`/groups/${g.id}/join`).then(load)} className="btn-secondary py-1 px-3 text-xs">Join</button>
                </div>
              ))}
            </>
          )}
        </div>

        <div className="card p-6 lg:col-span-2">
          {selected ? (
            <div className="space-y-5">
              <div>
                <h2 className="text-lg font-bold">{selected.group.name}</h2>
                <p className="text-xs text-slate-500">Invite Code: {selected.group.inviteCode} • {selected.members.length} member(s)</p>
              </div>
              <form onSubmit={postResource} className="space-y-2">
                <input value={resTitle} onChange={(e) => setResTitle(e.target.value)} placeholder="Discussion / Resource Title" className="input-field" />
                <textarea value={resContent} onChange={(e) => setResContent(e.target.value)} rows={2} placeholder="Share a note, doubt, or challenge..." className="input-field" />
                <button type="submit" className="btn-primary text-xs"><MessageSquare className="w-3.5 h-3.5" /> Post to Group</button>
              </form>
              <div className="space-y-2">
                {selected.resources.map((r: any) => (
                  <div key={r.id} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A]">
                    <div className="font-semibold text-sm">{r.title}</div>
                    <div className="text-xs text-slate-600 dark:text-slate-400 mt-1">{r.content}</div>
                  </div>
                ))}
              </div>
            </div>
          ) : (
            <p className="text-sm text-slate-500 text-center py-12">Select a study group to view discussions and leaderboard</p>
          )}
        </div>
      </div>
    </div>
  );
};
