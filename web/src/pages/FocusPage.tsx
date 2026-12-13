import React, { useEffect, useRef, useState } from 'react';
import { Play, Pause, RotateCcw, Trees, Sprout, Coffee, Maximize2, Minimize2, AlertTriangle } from 'lucide-react';
import { api } from '../api/client';

export const FocusPage: React.FC = () => {
  const [mode, setMode] = useState<'POMODORO' | 'SHORT_BREAK' | 'LONG_BREAK'>('POMODORO');
  const [customMinutes, setCustomMinutes] = useState(25);
  const [secondsLeft, setSecondsLeft] = useState(25 * 60);
  const [running, setRunning] = useState(false);
  const [focusMode, setFocusMode] = useState(false);
  const [treeType, setTreeType] = useState('OAK');
  const [distractions, setDistractions] = useState(0);
  const [activeSessionId, setActiveSessionId] = useState<number | null>(null);
  const [garden, setGarden] = useState<{ totalMinutes: number; completedTrees: number; unlockedTreeTypes: string[]; sessions: any[] }>({
    totalMinutes: 0,
    completedTrees: 0,
    unlockedTreeTypes: ['OAK', 'PINE'],
    sessions: [],
  });
  const timerRef = useRef<number | null>(null);

  const loadGarden = async () => {
    const { data } = await api.get('/focus/garden');
    setGarden(data);
  };

  useEffect(() => {
    loadGarden();
  }, []);

  useEffect(() => {
    if (!running) return;
    timerRef.current = window.setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          clearInterval(timerRef.current!);
          setRunning(false);
          completeSession(true);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
    };
  }, [running]);

  const switchMode = (next: 'POMODORO' | 'SHORT_BREAK' | 'LONG_BREAK') => {
    setRunning(false);
    setMode(next);
    const mins = next === 'POMODORO' ? customMinutes : next === 'SHORT_BREAK' ? 5 : 15;
    setSecondsLeft(mins * 60);
  };

  const startTimer = async () => {
    if (!activeSessionId && mode === 'POMODORO') {
      const { data } = await api.post('/focus/start', {
        sessionType: mode,
        plannedMinutes: customMinutes,
        treeType,
      });
      setActiveSessionId(data.id);
    }
    setRunning(true);
  };

  const completeSession = async (completed: boolean) => {
    if (activeSessionId) {
      const elapsedMin = Math.max(1, Math.round((customMinutes * 60 - secondsLeft) / 60));
      await api.post(`/focus/${activeSessionId}/complete`, {
        actualMinutes: completed ? customMinutes : elapsedMin,
        distractionsCount: distractions,
        completed,
      });
      setActiveSessionId(null);
      setDistractions(0);
      await loadGarden();
    }
  };

  const resetTimer = () => {
    setRunning(false);
    const mins = mode === 'POMODORO' ? customMinutes : mode === 'SHORT_BREAK' ? 5 : 15;
    setSecondsLeft(mins * 60);
  };

  const mm = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const ss = String(secondsLeft % 60).padStart(2, '0');
  const progress = mode === 'POMODORO' ? 1 - secondsLeft / (customMinutes * 60) : 0;
  const stage = progress >= 0.9 ? 'Mature Tree' : progress >= 0.5 ? 'Sapling' : progress > 0.1 ? 'Sprout' : 'Seed';

  return (
    <div className={focusMode ? 'fixed inset-0 z-50 bg-[#12131A] text-white p-6 flex flex-col items-center justify-center' : 'space-y-6'}>
      <div className="flex items-center justify-between w-full max-w-4xl mx-auto">
        <div>
          <h1 className="text-2xl font-bold">Focus & Pomodoro Garden</h1>
          <p className="text-sm text-slate-500">Stay focused to grow your virtual tree</p>
        </div>
        <button onClick={() => setFocusMode(!focusMode)} className="btn-secondary">
          {focusMode ? <Minimize2 className="w-4 h-4" /> : <Maximize2 className="w-4 h-4" />}
          {focusMode ? 'Exit Focus Mode' : 'Focus Mode'}
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 w-full max-w-4xl mx-auto">
        {/* Timer Card */}
        <div className="card p-6 flex flex-col items-center text-center">
          <div className="flex gap-2 mb-6">
            <button onClick={() => switchMode('POMODORO')} className={`px-3 py-1.5 rounded-xl text-xs font-semibold ${mode === 'POMODORO' ? 'bg-[#6C63FF] text-white' : 'bg-slate-100 dark:bg-slate-800'}`}>
              Focus
            </button>
            <button onClick={() => switchMode('SHORT_BREAK')} className={`px-3 py-1.5 rounded-xl text-xs font-semibold flex items-center gap-1 ${mode === 'SHORT_BREAK' ? 'bg-emerald-500 text-white' : 'bg-slate-100 dark:bg-slate-800'}`}>
              <Coffee className="w-3.5 h-3.5" /> Short Break
            </button>
            <button onClick={() => switchMode('LONG_BREAK')} className={`px-3 py-1.5 rounded-xl text-xs font-semibold ${mode === 'LONG_BREAK' ? 'bg-amber-500 text-white' : 'bg-slate-100 dark:bg-slate-800'}`}>
              Long Break
            </button>
          </div>

          <div className="w-20 h-20 rounded-full bg-emerald-50 dark:bg-emerald-950/30 text-emerald-500 flex items-center justify-center mb-2">
            {progress >= 0.5 ? <Trees className="w-10 h-10" /> : <Sprout className="w-10 h-10" />}
          </div>
          <div className="text-xs font-medium text-emerald-600 dark:text-emerald-400 mb-3">
            {treeType} • {stage}
          </div>

          <div id="timer-display" className="text-6xl font-bold tracking-tight tabular-nums mb-6">
            {mm}:{ss}
          </div>

          {mode === 'POMODORO' && !running && (
            <div className="flex items-center gap-3 mb-5 text-xs">
              <label>Duration (min):</label>
              <input
                type="number"
                min={5}
                max={120}
                value={customMinutes}
                onChange={(e) => {
                  const val = Math.max(5, Math.min(120, Number(e.target.value) || 25));
                  setCustomMinutes(val);
                  setSecondsLeft(val * 60);
                }}
                className="input-field w-20 text-center"
              />
              <select value={treeType} onChange={(e) => setTreeType(e.target.value)} className="input-field w-28">
                {garden.unlockedTreeTypes.map((t) => (
                  <option key={t} value={t}>{t}</option>
                ))}
              </select>
            </div>
          )}

          <div className="flex gap-3">
            {!running ? (
              <button onClick={startTimer} className="btn-primary px-6">
                <Play className="w-4 h-4" /> Start
              </button>
            ) : (
              <button onClick={() => setRunning(false)} className="btn-secondary px-6">
                <Pause className="w-4 h-4" /> Pause
              </button>
            )}
            <button onClick={resetTimer} className="btn-secondary">
              <RotateCcw className="w-4 h-4" /> Reset
            </button>
            {running && (
              <button onClick={() => setDistractions((d) => d + 1)} className="btn-secondary text-amber-500" title="Log distraction">
                <AlertTriangle className="w-4 h-4" /> {distractions}
              </button>
            )}
          </div>
          {activeSessionId && (
            <button onClick={() => { setRunning(false); completeSession(true); }} className="mt-4 text-xs text-[#6C63FF] hover:underline">
              Finish & Plant Tree Now
            </button>
          )}
        </div>

        {/* Virtual Garden & History */}
        {!focusMode && (
          <div className="card p-6 space-y-4">
            <h2 className="font-semibold flex items-center gap-2">
              <Trees className="w-4 h-4 text-emerald-500" /> Virtual Garden
            </h2>
            <div className="grid grid-cols-2 gap-3">
              <div className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A]">
                <div className="text-xs text-slate-500">Total Focus Time</div>
                <div className="text-xl font-bold">{garden.totalMinutes} min</div>
              </div>
              <div className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A]">
                <div className="text-xs text-slate-500">Trees Planted</div>
                <div className="text-xl font-bold">{garden.completedTrees}</div>
              </div>
            </div>
            <div>
              <div className="text-xs font-medium text-slate-500 mb-2">Recent Sessions</div>
              <div className="space-y-2 max-h-56 overflow-y-auto">
                {garden.sessions.length === 0 ? (
                  <p className="text-xs text-slate-500">No focus sessions yet. Plant your first tree!</p>
                ) : (
                  garden.sessions.slice(0, 8).map((s) => (
                    <div key={s.id} className="flex items-center justify-between p-2.5 rounded-xl bg-slate-50 dark:bg-[#12131A] text-xs">
                      <div>
                        <span className="font-semibold">{s.treeType}</span> ({s.treeStage})
                      </div>
                      <div className="text-slate-500">{s.actualMinutes} min</div>
                    </div>
                  ))
                )}
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
