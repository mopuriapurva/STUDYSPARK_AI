import React, { useEffect, useState } from 'react';
import { Plus, Trash2, Edit2, CheckCircle2, Circle, Search, Calendar } from 'lucide-react';
import { api, getErrorMessage } from '../api/client';

interface Task {
  id: number;
  title: string;
  description?: string;
  subjectId?: number;
  priority: string;
  category: string;
  status: string;
  dueDate?: string;
  progressPercent: number;
}

export const TasksPage: React.FC = () => {
  const [tasks, setTasks] = useState<Task[]>([]);
  const [filter, setFilter] = useState<'ALL' | 'TODO' | 'COMPLETED' | 'OVERDUE'>('ALL');
  const [search, setSearch] = useState('');
  const [quickTitle, setQuickTitle] = useState('');
  const [quickError, setQuickError] = useState('');
  const [loading, setLoading] = useState(true);
  const [editing, setEditing] = useState<Task | null>(null);
  const [showModal, setShowModal] = useState(false);

  // Modal fields
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [priority, setPriority] = useState('MEDIUM');
  const [category, setCategory] = useState('TASK');
  const [dueDate, setDueDate] = useState('');
  const [formError, setFormError] = useState('');

  const loadTasks = async () => {
    setLoading(true);
    try {
      const params: Record<string, string> = {};
      if (filter === 'TODO' || filter === 'COMPLETED') params.status = filter;
      if (filter === 'OVERDUE') params.overdue = 'true';
      if (search.trim()) params.search = search.trim();
      const { data } = await api.get<Task[]>('/tasks', { params });
      setTasks(data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTasks();
  }, [filter]);

  const handleQuickAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!quickTitle.trim()) {
      setQuickError('Task title is required');
      return;
    }
    setQuickError('');
    try {
      await api.post('/tasks', { title: quickTitle.trim(), priority: 'MEDIUM', category: 'TASK', status: 'TODO' });
      setQuickTitle('');
      await loadTasks();
    } catch (err) {
      setQuickError(getErrorMessage(err));
    }
  };

  const toggleStatus = async (task: Task) => {
    const nextStatus = task.status === 'COMPLETED' ? 'TODO' : 'COMPLETED';
    await api.put(`/tasks/${task.id}`, {
      title: task.title,
      description: task.description,
      priority: task.priority,
      category: task.category,
      status: nextStatus,
      dueDate: task.dueDate,
    });
    await loadTasks();
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Are you sure you want to delete this task?')) return;
    await api.delete(`/tasks/${id}`);
    await loadTasks();
  };

  const openModal = (task?: Task) => {
    if (task) {
      setEditing(task);
      setTitle(task.title);
      setDescription(task.description || '');
      setPriority(task.priority);
      setCategory(task.category);
      setDueDate(task.dueDate || '');
    } else {
      setEditing(null);
      setTitle('');
      setDescription('');
      setPriority('MEDIUM');
      setCategory('TASK');
      setDueDate('');
    }
    setFormError('');
    setShowModal(true);
  };

  const saveModal = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      setFormError('Task title is required');
      return;
    }
    try {
      const payload = {
        title: title.trim(),
        description,
        priority,
        category,
        status: editing?.status || 'TODO',
        dueDate: dueDate || null,
      };
      if (editing) {
        await api.put(`/tasks/${editing.id}`, payload);
      } else {
        await api.post('/tasks', payload);
      }
      setShowModal(false);
      await loadTasks();
    } catch (err) {
      setFormError(getErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Tasks & Assignments</h1>
          <p className="text-sm text-slate-500">Track homework, projects, and exam prep</p>
        </div>
        <button onClick={() => openModal()} className="btn-primary">
          <Plus className="w-4 h-4" /> Detailed Task
        </button>
      </div>

      {/* Quick Add Form with exact required IDs */}
      <form onSubmit={handleQuickAdd} className="card p-4 flex flex-col sm:flex-row gap-3">
        <div className="flex-1">
          <input
            id="task-input"
            value={quickTitle}
            onChange={(e) => setQuickTitle(e.target.value)}
            placeholder="Quick add a task (e.g., Complete Physics Lab Report)..."
            className="input-field"
          />
          {quickError && <span className="error">{quickError}</span>}
        </div>
        <button id="add-task-btn" type="submit" className="btn-primary shrink-0">
          <Plus className="w-4 h-4" /> Add Task
        </button>
      </form>

      {/* Filters & Search */}
      <div className="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
        <div className="flex gap-2 flex-wrap">
          {(['ALL', 'TODO', 'COMPLETED', 'OVERDUE'] as const).map((tab) => (
            <button
              key={tab}
              onClick={() => setFilter(tab)}
              className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold transition-colors ${
                filter === tab
                  ? 'bg-[#6C63FF] text-white'
                  : 'bg-white dark:bg-[#1E202B] text-slate-600 dark:text-slate-300 border border-slate-200 dark:border-slate-800'
              }`}
            >
              {tab}
            </button>
          ))}
        </div>
        <div className="flex gap-2">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && loadTasks()}
              placeholder="Search tasks..."
              className="input-field pl-9 w-56"
            />
          </div>
          <button onClick={loadTasks} className="btn-secondary">Filter</button>
        </div>
      </div>

      {/* Task List with exact ID */}
      <div id="task-list" className="space-y-3">
        {loading ? (
          <div className="card p-8 text-center text-slate-500">Loading tasks...</div>
        ) : tasks.length === 0 ? (
          <div className="card p-8 text-center text-slate-500">No tasks found.</div>
        ) : (
          tasks.map((task) => (
            <div key={task.id} className="card p-4 flex items-center justify-between gap-4">
              <div className="flex items-start gap-3 min-w-0">
                <button
                  onClick={() => toggleStatus(task)}
                  className="mt-0.5 text-[#6C63FF] shrink-0"
                  aria-label="Toggle task completion"
                >
                  {task.status === 'COMPLETED' ? (
                    <CheckCircle2 className="w-5 h-5 text-emerald-500" />
                  ) : (
                    <Circle className="w-5 h-5" />
                  )}
                </button>
                <div className="min-w-0">
                  <div
                    className={`font-medium text-sm ${
                      task.status === 'COMPLETED' ? 'line-through text-slate-400' : ''
                    }`}
                  >
                    {task.title}
                  </div>
                  {task.description && (
                    <p className="text-xs text-slate-500 truncate mt-0.5">{task.description}</p>
                  )}
                  <div className="flex flex-wrap gap-2 mt-2 text-[11px]">
                    <span className="px-2 py-0.5 rounded-md bg-slate-100 dark:bg-slate-800 font-medium">
                      {task.category}
                    </span>
                    <span
                      className={`px-2 py-0.5 rounded-md font-medium ${
                        task.priority === 'HIGH' || task.priority === 'URGENT'
                          ? 'bg-red-50 dark:bg-red-950/30 text-red-500'
                          : 'bg-indigo-50 dark:bg-indigo-950/30 text-[#6C63FF]'
                      }`}
                    >
                      {task.priority}
                    </span>
                    {task.dueDate && (
                      <span className="inline-flex items-center gap-1 text-slate-500">
                        <Calendar className="w-3 h-3" /> {task.dueDate}
                      </span>
                    )}
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-1 shrink-0">
                <button
                  onClick={() => openModal(task)}
                  className="p-2 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-500"
                  aria-label="Edit task"
                >
                  <Edit2 className="w-4 h-4" />
                </button>
                <button
                  onClick={() => handleDelete(task.id)}
                  className="p-2 rounded-lg hover:bg-red-50 dark:hover:bg-red-950/30 text-red-500"
                  aria-label="Delete task"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))
        )}
      </div>

      {/* Add/Edit Modal */}
      {showModal && (
        <div className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4">
          <div className="card max-w-md w-full p-6">
            <h2 className="text-lg font-bold mb-4">{editing ? 'Edit Task' : 'New Task'}</h2>
            <form onSubmit={saveModal} className="space-y-4">
              {formError && <span className="error">{formError}</span>}
              <div>
                <label className="block text-xs font-medium mb-1">Title</label>
                <input value={title} onChange={(e) => setTitle(e.target.value)} className="input-field" />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Description</label>
                <textarea value={description} onChange={(e) => setDescription(e.target.value)} rows={3} className="input-field" />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium mb-1">Priority</label>
                  <select value={priority} onChange={(e) => setPriority(e.target.value)} className="input-field">
                    <option value="LOW">LOW</option>
                    <option value="MEDIUM">MEDIUM</option>
                    <option value="HIGH">HIGH</option>
                    <option value="URGENT">URGENT</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-medium mb-1">Category</label>
                  <select value={category} onChange={(e) => setCategory(e.target.value)} className="input-field">
                    <option value="TASK">TASK</option>
                    <option value="ASSIGNMENT">ASSIGNMENT</option>
                    <option value="PROJECT">PROJECT</option>
                    <option value="EXAM_PREP">EXAM_PREP</option>
                  </select>
                </div>
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Due Date</label>
                <input type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} className="input-field" />
              </div>
              <div className="flex gap-2 justify-end pt-2">
                <button type="button" onClick={() => setShowModal(false)} className="btn-secondary">Cancel</button>
                <button type="submit" className="btn-primary">Save Task</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
