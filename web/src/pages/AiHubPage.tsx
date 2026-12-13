import React, { useEffect, useState } from 'react';
import { Sparkles, HelpCircle, FileQuestion, FileText, MessageSquare, AlertTriangle, Send } from 'lucide-react';
import { api, getErrorMessage } from '../api/client';
import { MarkdownRenderer } from '../components/MarkdownRenderer';

export const AiHubPage: React.FC = () => {
  const [tab, setTab] = useState<'ASSISTANT' | 'DOUBT' | 'QUIZ' | 'MOCK' | 'PDF'>('ASSISTANT');
  const [aiConfigured, setAiConfigured] = useState<boolean | null>(null);
  const [docs, setDocs] = useState<any[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  // Assistant
  const [assistantInput, setAssistantInput] = useState('');
  const [assistantMessages, setAssistantMessages] = useState<{ role: string; text: string }[]>([]);

  // Doubt Solver
  const [doubtSubject, setDoubtSubject] = useState('');
  const [doubtQuestion, setDoubtQuestion] = useState('');
  const [doubtImage, setDoubtImage] = useState('');
  const [doubtSolution, setDoubtSolution] = useState('');

  // Quiz / Mock Generator
  const [genTopic, setGenTopic] = useState('');
  const [genDifficulty, setGenDifficulty] = useState('MEDIUM');
  const [genCount, setGenCount] = useState(5);
  const [genResult, setGenResult] = useState<any | null>(null);

  // Chat with PDF
  const [selectedDocId, setSelectedDocId] = useState<number | ''>('');
  const [pdfQuestion, setPdfQuestion] = useState('');
  const [pdfMessages, setPdfMessages] = useState<any[]>([]);

  useEffect(() => {
    api.get('/ai/status').then((r) => setAiConfigured(r.data.configured)).catch(() => {});
    api.get('/files').then((r) => setDocs(r.data)).catch(() => {});
  }, []);

  const sendAssistant = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!assistantInput.trim()) return;
    const msg = assistantInput.trim();
    setAssistantMessages((prev) => [...prev, { role: 'user', text: msg }]);
    setAssistantInput('');
    setLoading(true);
    setError('');
    try {
      const { data } = await api.post('/ai/assistant', { message: msg });
      setAssistantMessages((prev) => [...prev, { role: 'ai', text: data.reply }]);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const solveDoubt = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setDoubtSolution('');
    try {
      const { data } = await api.post('/ai/doubt-solver', {
        subject: doubtSubject,
        question: doubtQuestion,
        imageBase64: doubtImage || null,
      });
      setDoubtSolution(data.solution);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const handleImageUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => setDoubtImage(reader.result as string);
    reader.readAsDataURL(file);
  };

  const generateAssessment = async (isMock: boolean) => {
    setLoading(true);
    setError('');
    setGenResult(null);
    try {
      const endpoint = isMock ? '/ai/mock-test' : '/ai/quiz-generator';
      const { data } = await api.post(endpoint, {
        topic: genTopic,
        difficulty: genDifficulty,
        questionCount: genCount,
      });
      setGenResult(data);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const askPdf = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedDocId || !pdfQuestion.trim()) return;
    setLoading(true);
    setError('');
    try {
      const { data } = await api.post('/ai/chat-pdf', {
        documentId: Number(selectedDocId),
        question: pdfQuestion.trim(),
      });
      setPdfMessages((prev) => [...prev, data.userMessage, data.assistantMessage]);
      setPdfQuestion('');
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold flex items-center gap-2">
          <Sparkles className="w-6 h-6 text-[#6C63FF]" /> StudySpark AI Suite
        </h1>
        <p className="text-sm text-slate-500">Doubt Solver, Quiz Generator, Mock Tests, Chat with PDF & Study Assistant</p>
      </div>

      {aiConfigured === false && (
        <div className="card p-4 border-amber-300 bg-amber-50 dark:bg-amber-950/20 flex items-center gap-3 text-sm text-amber-800 dark:text-amber-300">
          <AlertTriangle className="w-5 h-5 shrink-0" />
          <span>
            External AI API key is not configured on the backend. Set <code>AI_API_KEY</code> environment variable to enable live AI responses.
          </span>
        </div>
      )}

      <div className="flex gap-2 flex-wrap">
        {[
          { id: 'ASSISTANT', label: 'AI Study Assistant', icon: MessageSquare },
          { id: 'DOUBT', label: 'AI Doubt Solver', icon: HelpCircle },
          { id: 'QUIZ', label: 'AI Quiz Generator', icon: FileQuestion },
          { id: 'MOCK', label: 'AI Mock Test', icon: FileQuestion },
          { id: 'PDF', label: 'Chat with PDF', icon: FileText },
        ].map((item) => {
          const Icon = item.icon;
          return (
            <button
              key={item.id}
              onClick={() => {
                setTab(item.id as any);
                setError('');
              }}
              className={`px-3.5 py-2 rounded-xl text-xs font-semibold flex items-center gap-1.5 ${
                tab === item.id ? 'bg-[#6C63FF] text-white' : 'bg-white dark:bg-[#1E202B] border border-slate-200 dark:border-slate-800'
              }`}
            >
              <Icon className="w-4 h-4" /> {item.label}
            </button>
          );
        })}
      </div>

      {error && <div className="card p-4 border-red-300 bg-red-50 dark:bg-red-950/20 text-red-600 text-sm">{error}</div>}

      {tab === 'ASSISTANT' && (
        <div className="card p-6 space-y-4">
          <div className="space-y-3 max-h-96 overflow-y-auto">
            {assistantMessages.length === 0 ? (
              <p className="text-sm text-slate-500 text-center py-8">Ask any academic question or study strategy question!</p>
            ) : (
              assistantMessages.map((m, i) => (
                <div key={i} className={`p-4 rounded-xl text-sm ${m.role === 'user' ? 'bg-[#6C63FF] text-white ml-12' : 'bg-slate-100 dark:bg-[#12131A] mr-12'}`}>
                  {m.role === 'user' ? m.text : <MarkdownRenderer content={m.text} />}
                </div>
              ))
            )}
          </div>
          <form onSubmit={sendAssistant} className="flex gap-2">
            <input value={assistantInput} onChange={(e) => setAssistantInput(e.target.value)} placeholder="Ask StudySpark AI..." className="input-field" />
            <button type="submit" disabled={loading} className="btn-primary shrink-0">
              <Send className="w-4 h-4" /> {loading ? '...' : 'Send'}
            </button>
          </form>
        </div>
      )}

      {tab === 'DOUBT' && (
        <form onSubmit={solveDoubt} className="card p-6 space-y-4">
          <input value={doubtSubject} onChange={(e) => setDoubtSubject(e.target.value)} placeholder="Subject (e.g., Organic Chemistry)" className="input-field" />
          <textarea value={doubtQuestion} onChange={(e) => setDoubtQuestion(e.target.value)} rows={4} placeholder="Type your question here..." className="input-field" />
          <div className="flex items-center gap-3">
            <label className="btn-secondary cursor-pointer text-xs">
              Upload Question Image
              <input type="file" accept="image/*" onChange={handleImageUpload} className="hidden" />
            </label>
            {doubtImage && <span className="text-xs text-emerald-600">Image attached</span>}
          </div>
          <button type="submit" disabled={loading} className="btn-primary">
            {loading ? 'Solving...' : 'Get Step-by-Step Solution'}
          </button>
          {doubtSolution && (
            <div className="p-4 rounded-xl bg-slate-50 dark:bg-[#12131A] border border-slate-200/70 dark:border-slate-800">
              <MarkdownRenderer content={doubtSolution} />
            </div>
          )}
        </form>
      )}

      {(tab === 'QUIZ' || tab === 'MOCK') && (
        <div className="card p-6 space-y-4">
          <h2 className="font-semibold">{tab === 'MOCK' ? 'AI Mock Test Generator' : 'AI Quiz Generator'}</h2>
          <input value={genTopic} onChange={(e) => setGenTopic(e.target.value)} placeholder="Topic or syllabus area (e.g., Operating Systems Deadlocks)" className="input-field" />
          <div className="grid grid-cols-2 gap-3">
            <select value={genDifficulty} onChange={(e) => setGenDifficulty(e.target.value)} className="input-field">
              <option value="EASY">EASY</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HARD">HARD</option>
            </select>
            <input type="number" min={1} max={30} value={genCount} onChange={(e) => setGenCount(Number(e.target.value))} className="input-field" />
          </div>
          <button onClick={() => generateAssessment(tab === 'MOCK')} disabled={loading} className="btn-primary">
            {loading ? 'Generating...' : tab === 'MOCK' ? 'Generate Mock Test' : 'Generate Quiz'}
          </button>
          {genResult && (
            <div className="p-4 rounded-xl bg-emerald-50 dark:bg-emerald-950/20 text-sm">
              Created "{genResult.quiz.title}" with {genResult.questions.length} questions! Go to Study Hub → Quizzes to take it.
            </div>
          )}
        </div>
      )}

      {tab === 'PDF' && (
        <div className="card p-6 space-y-4">
          <select value={selectedDocId} onChange={(e) => setSelectedDocId(e.target.value ? Number(e.target.value) : '')} className="input-field">
            <option value="">Select an uploaded PDF from Library...</option>
            {docs.filter((d) => d.contentType === 'application/pdf').map((d) => (
              <option key={d.id} value={d.id}>{d.originalName} ({d.pageCount} pages)</option>
            ))}
          </select>
          <div className="space-y-2 max-h-80 overflow-y-auto">
            {pdfMessages.map((m, i) => (
              <div key={i} className={`p-4 rounded-xl text-sm ${m.role === 'USER' ? 'bg-[#6C63FF] text-white ml-12' : 'bg-slate-100 dark:bg-[#12131A] mr-12'}`}>
                {m.role === 'USER' ? m.content : <MarkdownRenderer content={m.content} />}
              </div>
            ))}
          </div>
          <form onSubmit={askPdf} className="flex gap-2">
            <input value={pdfQuestion} onChange={(e) => setPdfQuestion(e.target.value)} placeholder="Ask a question about this PDF..." className="input-field" />
            <button type="submit" disabled={loading || !selectedDocId} className="btn-primary shrink-0">
              {loading ? '...' : 'Ask PDF'}
            </button>
          </form>
        </div>
      )}
    </div>
  );
};
