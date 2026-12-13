import React, { useEffect, useState } from 'react';
import { BookOpen, Layers, HelpCircle, FolderOpen, Plus, Trash2, CheckCircle2, Circle, Upload, Play } from 'lucide-react';
import { api, getErrorMessage } from '../api/client';

export const StudyHubPage: React.FC = () => {
  const [tab, setTab] = useState<'SUBJECTS' | 'FLASHCARDS' | 'QUIZZES' | 'LIBRARY'>('SUBJECTS');
  const [subjects, setSubjects] = useState<any[]>([]);
  const [selectedSubject, setSelectedSubject] = useState<any | null>(null);
  const [decks, setDecks] = useState<any[]>([]);
  const [studyingDeck, setStudyingDeck] = useState<any | null>(null);
  const [cards, setCards] = useState<any[]>([]);
  const [cardIdx, setCardIdx] = useState(0);
  const [flipped, setFlipped] = useState(false);

  const [quizzes, setQuizzes] = useState<any[]>([]);
  const [activeQuiz, setActiveQuiz] = useState<any | null>(null);
  const [quizAnswers, setQuizAnswers] = useState<Record<number, string>>({});
  const [quizResult, setQuizResult] = useState<any | null>(null);

  const [docs, setDocs] = useState<any[]>([]);
  const [newSubjName, setNewSubjName] = useState('');
  const [newSubjCode, setNewSubjCode] = useState('');
  const [newChapterTitle, setNewChapterTitle] = useState('');
  const [newDeckTitle, setNewDeckTitle] = useState('');
  const [newCardFront, setNewCardFront] = useState('');
  const [newCardBack, setNewCardBack] = useState('');
  const [error, setError] = useState('');

  const loadAll = async () => {
    const [s, d, q, f] = await Promise.all([
      api.get('/subjects'),
      api.get('/flashcards/decks'),
      api.get('/quizzes'),
      api.get('/files'),
    ]);
    setSubjects(s.data);
    setDecks(d.data);
    setQuizzes(q.data);
    setDocs(f.data);
  };

  useEffect(() => {
    loadAll();
  }, []);

  const addSubject = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newSubjName.trim()) return setError('Subject name is required');
    setError('');
    await api.post('/subjects', { name: newSubjName.trim(), code: newSubjCode.trim() });
    setNewSubjName('');
    setNewSubjCode('');
    await loadAll();
  };

  const openSubject = async (id: number) => {
    const { data } = await api.get(`/subjects/${id}`);
    setSelectedSubject(data);
  };

  const addChapter = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedSubject || !newChapterTitle.trim()) return;
    await api.post(`/subjects/${selectedSubject.id}/chapters`, { title: newChapterTitle.trim() });
    setNewChapterTitle('');
    await openSubject(selectedSubject.id);
    await loadAll();
  };

  const addDeck = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newDeckTitle.trim()) return;
    await api.post('/flashcards/decks', { title: newDeckTitle.trim() });
    setNewDeckTitle('');
    await loadAll();
  };

  const openDeck = async (deck: any) => {
    setStudyingDeck(deck);
    const { data } = await api.get(`/flashcards/decks/${deck.id}/cards`);
    setCards(data);
    setCardIdx(0);
    setFlipped(false);
  };

  const addCard = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!studyingDeck || !newCardFront.trim() || !newCardBack.trim()) return;
    await api.post(`/flashcards/decks/${studyingDeck.id}/cards`, {
      frontText: newCardFront.trim(),
      backText: newCardBack.trim(),
    });
    setNewCardFront('');
    setNewCardBack('');
    await openDeck(studyingDeck);
    await loadAll();
  };

  const reviewCard = async (quality: number) => {
    const card = cards[cardIdx];
    if (!card) return;
    await api.post(`/flashcards/cards/${card.id}/review`, { quality });
    setFlipped(false);
    setCardIdx((prev) => (prev + 1 < cards.length ? prev + 1 : 0));
  };

  const startQuiz = async (quizId: number) => {
    const { data } = await api.get(`/quizzes/${quizId}`);
    setActiveQuiz(data);
    setQuizAnswers({});
    setQuizResult(null);
  };

  const submitQuiz = async () => {
    if (!activeQuiz) return;
    const { data } = await api.post(`/quizzes/${activeQuiz.quiz.id}/submit`, {
      timeTakenSeconds: 120,
      answers: quizAnswers,
    });
    setQuizResult(data);
  };

  const uploadFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const fd = new FormData();
    fd.append('file', file);
    try {
      await api.post('/files/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } });
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Study Hub</h1>
          <p className="text-sm text-slate-500">Subjects, Syllabus, Flashcards, Quizzes & Document Library</p>
        </div>
        <div className="flex gap-2 flex-wrap">
          {[
            { id: 'SUBJECTS', label: 'Subjects', icon: BookOpen },
            { id: 'FLASHCARDS', label: 'Flashcards', icon: Layers },
            { id: 'QUIZZES', label: 'Quizzes', icon: HelpCircle },
            { id: 'LIBRARY', label: 'Library', icon: FolderOpen },
          ].map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.id}
                onClick={() => setTab(item.id as any)}
                className={`px-3.5 py-2 rounded-xl text-xs font-semibold flex items-center gap-1.5 ${
                  tab === item.id ? 'bg-[#6C63FF] text-white' : 'bg-white dark:bg-[#1E202B] border border-slate-200 dark:border-slate-800'
                }`}
              >
                <Icon className="w-4 h-4" /> {item.label}
              </button>
            );
          })}
        </div>
      </div>

      {error && <span className="error">{error}</span>}

      {/* SUBJECTS TAB */}
      {tab === 'SUBJECTS' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="space-y-4">
            <form onSubmit={addSubject} className="card p-4 space-y-3">
              <h2 className="font-semibold text-sm">Add Subject</h2>
              <input value={newSubjName} onChange={(e) => setNewSubjName(e.target.value)} placeholder="Subject Name (e.g., Calculus)" className="input-field" />
              <input value={newSubjCode} onChange={(e) => setNewSubjCode(e.target.value)} placeholder="Course Code (e.g., MATH101)" className="input-field" />
              <button type="submit" className="btn-primary w-full"><Plus className="w-4 h-4" /> Add Subject</button>
            </form>

            <div className="space-y-2">
              {subjects.map((s) => (
                <div
                  key={s.id}
                  onClick={() => openSubject(s.id)}
                  className={`card p-4 cursor-pointer hover:border-[#6C63FF] ${selectedSubject?.id === s.id ? 'border-[#6C63FF]' : ''}`}
                >
                  <div className="flex items-center justify-between">
                    <div className="font-semibold text-sm">{s.name}</div>
                    <button
                      onClick={(e) => {
                        e.stopPropagation();
                        if (window.confirm('Are you sure you want to delete this subject?')) {
                          api.delete(`/subjects/${s.id}`).then(loadAll);
                        }
                      }}
                      className="text-red-500 p-1"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                  <div className="text-xs text-slate-500 mt-1">{s.code || 'No code'} • Syllabus: {s.syllabusProgress}%</div>
                </div>
              ))}
            </div>
          </div>

          <div className="card p-6 lg:col-span-2">
            {selectedSubject ? (
              <div className="space-y-4">
                <div className="flex items-center justify-between">
                  <div>
                    <h2 className="text-lg font-bold">{selectedSubject.name}</h2>
                    <p className="text-xs text-slate-500">Syllabus Progress: {selectedSubject.syllabusProgress}%</p>
                  </div>
                </div>
                <form onSubmit={addChapter} className="flex gap-2">
                  <input value={newChapterTitle} onChange={(e) => setNewChapterTitle(e.target.value)} placeholder="Add chapter..." className="input-field" />
                  <button type="submit" className="btn-primary shrink-0">Add</button>
                </form>
                <div className="space-y-2">
                  {selectedSubject.chapters?.map((ch: any) => (
                    <div key={ch.id} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] flex items-center justify-between">
                      <button
                        onClick={() => api.patch(`/subjects/chapters/${ch.id}/toggle`).then(() => openSubject(selectedSubject.id))}
                        className="flex items-center gap-2 text-sm font-medium"
                      >
                        {ch.isCompleted ? <CheckCircle2 className="w-4 h-4 text-emerald-500" /> : <Circle className="w-4 h-4 text-slate-400" />}
                        <span className={ch.isCompleted ? 'line-through text-slate-400' : ''}>{ch.title}</span>
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            ) : (
              <p className="text-sm text-slate-500 text-center py-12">Select a subject to manage chapters & syllabus</p>
            )}
          </div>
        </div>
      )}

      {/* FLASHCARDS TAB */}
      {tab === 'FLASHCARDS' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="space-y-4">
            <form onSubmit={addDeck} className="card p-4 space-y-3">
              <h2 className="font-semibold text-sm">Create Flashcard Deck</h2>
              <input value={newDeckTitle} onChange={(e) => setNewDeckTitle(e.target.value)} placeholder="Deck Title" className="input-field" />
              <button type="submit" className="btn-primary w-full"><Plus className="w-4 h-4" /> Create Deck</button>
            </form>
            <div className="space-y-2">
              {decks.map((d) => (
                <div key={d.id} onClick={() => openDeck(d)} className="card p-4 cursor-pointer hover:border-[#6C63FF]">
                  <div className="font-semibold text-sm">{d.title}</div>
                  <div className="text-xs text-slate-500">{d.cardCount} cards</div>
                </div>
              ))}
            </div>
          </div>

          <div className="card p-6 lg:col-span-2 space-y-6">
            {studyingDeck ? (
              <>
                <h2 className="text-lg font-bold">{studyingDeck.title}</h2>
                {cards.length > 0 ? (
                  <div className="space-y-4">
                    <div
                      onClick={() => setFlipped(!flipped)}
                      className="p-8 rounded-2xl bg-slate-50 dark:bg-[#12131A] border border-slate-200 dark:border-slate-800 text-center cursor-pointer min-h-[160px] flex flex-col items-center justify-center"
                    >
                      <div className="text-xs uppercase text-[#6C63FF] font-semibold mb-2">{flipped ? 'Answer' : 'Question'} (Click to flip)</div>
                      <div className="text-lg font-medium">{flipped ? cards[cardIdx].backText : cards[cardIdx].frontText}</div>
                    </div>
                    <div className="flex justify-center gap-2">
                      <button onClick={() => reviewCard(1)} className="btn-secondary text-red-500">Again</button>
                      <button onClick={() => reviewCard(3)} className="btn-secondary text-amber-500">Good</button>
                      <button onClick={() => reviewCard(5)} className="btn-primary">Easy</button>
                    </div>
                  </div>
                ) : (
                  <p className="text-xs text-slate-500">No cards in this deck yet.</p>
                )}

                <form onSubmit={addCard} className="pt-4 border-t border-slate-200 dark:border-slate-800 space-y-3">
                  <div className="text-xs font-semibold">Add Card</div>
                  <input value={newCardFront} onChange={(e) => setNewCardFront(e.target.value)} placeholder="Front (Question)" className="input-field" />
                  <input value={newCardBack} onChange={(e) => setNewCardBack(e.target.value)} placeholder="Back (Answer)" className="input-field" />
                  <button type="submit" className="btn-secondary">Add Flashcard</button>
                </form>
              </>
            ) : (
              <p className="text-sm text-slate-500 text-center py-12">Select a deck to study flashcards</p>
            )}
          </div>
        </div>
      )}

      {/* QUIZZES TAB */}
      {tab === 'QUIZZES' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="space-y-3">
            {quizzes.length === 0 ? (
              <div className="card p-6 text-xs text-slate-500">No quizzes yet. Generate one using AI Quiz Generator!</div>
            ) : (
              quizzes.map((q) => (
                <div key={q.id} className="card p-4 flex items-center justify-between">
                  <div>
                    <div className="font-semibold text-sm">{q.title}</div>
                    <div className="text-xs text-slate-500">{q.difficulty} • {q.questionCount} Qs</div>
                  </div>
                  <button onClick={() => startQuiz(q.id)} className="btn-primary px-3 py-1.5 text-xs">
                    <Play className="w-3.5 h-3.5" /> Start
                  </button>
                </div>
              ))
            )}
          </div>

          <div className="card p-6 lg:col-span-2">
            {activeQuiz ? (
              quizResult ? (
                <div className="space-y-4">
                  <h2 className="text-xl font-bold">Quiz Result: {quizResult.attempt.score} / {quizResult.attempt.totalQuestions} ({quizResult.attempt.percentage}%)</h2>
                  <div className="space-y-3">
                    {quizResult.review.map((r: any, idx: number) => (
                      <div key={idx} className={`p-3 rounded-xl border ${r.isCorrect ? 'border-emerald-300 bg-emerald-50/40 dark:bg-emerald-950/20' : 'border-red-300 bg-red-50/40 dark:bg-red-950/20'}`}>
                        <div className="font-medium text-sm">{r.questionText}</div>
                        <div className="text-xs mt-1">Your answer: {r.selectedOption || 'None'} • Correct: {r.correctOption}</div>
                        {r.explanation && <div className="text-xs text-slate-600 dark:text-slate-400 mt-1">{r.explanation}</div>}
                      </div>
                    ))}
                  </div>
                </div>
              ) : (
                <div className="space-y-5">
                  <h2 className="text-lg font-bold">{activeQuiz.quiz.title}</h2>
                  {activeQuiz.questions.map((qq: any, i: number) => (
                    <div key={qq.id} className="p-4 rounded-xl bg-slate-50 dark:bg-[#12131A] space-y-2">
                      <div className="font-medium text-sm">{i + 1}. {qq.questionText}</div>
                      {(['A', 'B', 'C', 'D'] as const).map((opt) => (
                        <label key={opt} className="flex items-center gap-2 text-xs cursor-pointer">
                          <input
                            type="radio"
                            name={`q-${qq.id}`}
                            checked={quizAnswers[qq.id] === opt}
                            onChange={() => setQuizAnswers({ ...quizAnswers, [qq.id]: opt })}
                          />
                          <span>{opt}. {qq[`option${opt}`]}</span>
                        </label>
                      ))}
                    </div>
                  ))}
                  <button onClick={submitQuiz} className="btn-primary">Submit Quiz</button>
                </div>
              )
            ) : (
              <p className="text-sm text-slate-500 text-center py-12">Select a quiz to start</p>
            )}
          </div>
        </div>
      )}

      {/* LIBRARY TAB */}
      {tab === 'LIBRARY' && (
        <div className="card p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-semibold">Document Library (PDFs & Study Materials)</h2>
            <label className="btn-primary cursor-pointer">
              <Upload className="w-4 h-4" /> Upload File
              <input type="file" accept=".pdf,.png,.jpg,.jpeg,.txt" onChange={uploadFile} className="hidden" />
            </label>
          </div>
          <div className="space-y-2">
            {docs.length === 0 ? (
              <p className="text-xs text-slate-500 py-6 text-center">No documents uploaded yet.</p>
            ) : (
              docs.map((doc) => (
                <div key={doc.id} className="p-3 rounded-xl bg-slate-50 dark:bg-[#12131A] flex items-center justify-between">
                  <div>
                    <div className="text-sm font-medium">{doc.originalName}</div>
                    <div className="text-xs text-slate-500">{doc.contentType} • {doc.pageCount ? `${doc.pageCount} pages` : `${Math.round(doc.fileSize / 1024)} KB`}</div>
                  </div>
                  <button
                    onClick={() => {
                      if (window.confirm('Are you sure you want to delete this document?')) {
                        api.delete(`/files/${doc.id}`).then(loadAll);
                      }
                    }}
                    className="text-red-500 p-1"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  );
};
