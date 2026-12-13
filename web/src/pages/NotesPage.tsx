import React, { useEffect, useState } from 'react';
import { Plus, Pin, Trash2, Search } from 'lucide-react';
import { api, getErrorMessage } from '../api/client';

interface Note {
  id: number;
  title: string;
  content: string;
  isPinned: number;
  noteType: string;
  tags?: string;
  updatedAt: string;
}

export const NotesPage: React.FC = () => {
  const [notes, setNotes] = useState<Note[]>([]);
  const [selected, setSelected] = useState<Note | null>(null);
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [tags, setTags] = useState('');
  const [noteType, setNoteType] = useState('TEXT');
  const [search, setSearch] = useState('');
  const [pinnedOnly, setPinnedOnly] = useState(false);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const loadNotes = async () => {
    const params: Record<string, string> = {};
    if (pinnedOnly) params.pinned = 'true';
    if (search.trim()) params.search = search.trim();
    const { data } = await api.get<Note[]>('/notes', { params });
    setNotes(data);
  };

  useEffect(() => {
    loadNotes();
  }, [pinnedOnly]);

  const selectNote = (n: Note) => {
    setSelected(n);
    setTitle(n.title);
    setContent(n.content);
    setTags(n.tags || '');
    setNoteType(n.noteType || 'TEXT');
    setError('');
  };

  const newNote = () => {
    setSelected(null);
    setTitle('');
    setContent('');
    setTags('');
    setNoteType('TEXT');
    setError('');
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      setError('Note title is required');
      return;
    }
    setSaving(true);
    setError('');
    try {
      const payload = { title: title.trim(), content, tags, noteType, isPinned: selected?.isPinned === 1 };
      if (selected) {
        const { data } = await api.put<Note>(`/notes/${selected.id}`, payload);
        setSelected(data);
      } else {
        const { data } = await api.post<Note>('/notes', payload);
        setSelected(data);
      }
      await loadNotes();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const togglePin = async (id: number) => {
    await api.patch(`/notes/${id}/pin`);
    await loadNotes();
  };

  const deleteNote = async (id: number) => {
    if (!window.confirm('Are you sure you want to delete this note?')) return;
    await api.delete(`/notes/${id}`);
    if (selected?.id === id) newNote();
    await loadNotes();
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Notes & Knowledge Base</h1>
          <p className="text-sm text-slate-500">Create, pin, search, and organize your study notes</p>
        </div>
        <button onClick={newNote} className="btn-primary">
          <Plus className="w-4 h-4" /> New Note
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Note List */}
        <div className="card p-4 space-y-3">
          <div className="flex gap-2">
            <div className="relative flex-1">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && loadNotes()}
                placeholder="Search notes..."
                className="input-field pl-9"
              />
            </div>
            <button
              onClick={() => setPinnedOnly(!pinnedOnly)}
              className={`px-3 rounded-xl text-xs font-medium border ${
                pinnedOnly ? 'bg-[#6C63FF] text-white border-[#6C63FF]' : 'border-slate-200 dark:border-slate-700'
              }`}
              title="Pinned Notes"
            >
              <Pin className="w-4 h-4" />
            </button>
          </div>

          <div id="note-list" className="space-y-2 max-h-[520px] overflow-y-auto">
            {notes.length === 0 ? (
              <p className="text-xs text-slate-500 text-center py-6">No notes yet.</p>
            ) : (
              notes.map((n) => (
                <div
                  key={n.id}
                  onClick={() => selectNote(n)}
                  className={`p-3 rounded-xl cursor-pointer border transition-colors ${
                    selected?.id === n.id
                      ? 'border-[#6C63FF] bg-[#6C63FF]/5'
                      : 'border-slate-200/70 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-[#12131A]'
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <div className="font-medium text-sm truncate">{n.title}</div>
                    <div className="flex items-center gap-1 shrink-0" onClick={(e) => e.stopPropagation()}>
                      <button onClick={() => togglePin(n.id)} className={`p-1 ${n.isPinned ? 'text-[#6C63FF]' : 'text-slate-400'}`}>
                        <Pin className="w-3.5 h-3.5" />
                      </button>
                      <button onClick={() => deleteNote(n.id)} className="p-1 text-red-500">
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                  <p className="text-xs text-slate-500 truncate mt-1">{n.content || 'Empty note'}</p>
                </div>
              ))
            )}
          </div>
        </div>

        {/* Editor */}
        <form onSubmit={handleSave} className="card p-6 lg:col-span-2 space-y-4">
          {error && <span className="error">{error}</span>}
          <input
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Note Title..."
            className="input-field text-lg font-semibold"
          />

          <textarea
            value={content}
            onChange={(e) => setContent(e.target.value)}
            rows={12}
            placeholder="Write your study notes here..."
            className="input-field"
          />

          <div className="flex flex-col sm:flex-row gap-3 items-center justify-between">
            <input
              value={tags}
              onChange={(e) => setTags(e.target.value)}
              placeholder="Tags (comma-separated, e.g., physics, midterm)"
              className="input-field sm:max-w-xs"
            />
            <button id="save-btn" type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Saving...' : 'Save Note'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
