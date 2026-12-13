import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Sparkles, CheckCircle2, Timer, Brain, ArrowRight } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { api, getErrorMessage } from '../api/client';

export const OnboardingPage: React.FC = () => {
  const [step, setStep] = useState(0);
  const navigate = useNavigate();

  const slides = [
    {
      title: 'Organize Your Academic Life',
      desc: 'Manage tasks, assignments, class timetables, and exam schedules in one minimal workspace.',
      icon: CheckCircle2,
    },
    {
      title: 'Deep Focus & Pomodoro Garden',
      desc: 'Plant virtual trees as you study, track focus sessions, and build unbreakable study streaks.',
      icon: Timer,
    },
    {
      title: 'AI-Powered Smart Learning',
      desc: 'Solve doubts, chat with PDFs, and generate quizzes & mock tests tailored to your syllabus.',
      icon: Brain,
    },
  ];

  const Icon = slides[step].icon;

  return (
    <div className="min-h-screen flex items-center justify-center bg-[#F8F9FC] dark:bg-[#12131A] p-4">
      <div className="card max-w-md w-full p-8 text-center">
        <div className="w-16 h-16 rounded-2xl bg-[#6C63FF]/10 text-[#6C63FF] flex items-center justify-center mx-auto mb-6">
          <Icon className="w-8 h-8" />
        </div>
        <div className="text-xs font-semibold uppercase tracking-wider text-[#6C63FF] mb-2">
          Step {step + 1} of 3
        </div>
        <h1 className="text-2xl font-bold mb-3">{slides[step].title}</h1>
        <p className="text-sm text-slate-600 dark:text-slate-400 mb-8">{slides[step].desc}</p>

        <div className="flex justify-center gap-2 mb-8">
          {slides.map((_, i) => (
            <div
              key={i}
              className={`h-2 rounded-full transition-all ${
                i === step ? 'w-8 bg-[#6C63FF]' : 'w-2 bg-slate-200 dark:bg-slate-700'
              }`}
            />
          ))}
        </div>

        <div className="flex gap-3">
          {step < 2 ? (
            <>
              <button onClick={() => navigate('/login')} className="btn-secondary flex-1">
                Skip
              </button>
              <button onClick={() => setStep(step + 1)} className="btn-primary flex-1">
                Next <ArrowRight className="w-4 h-4" />
              </button>
            </>
          ) : (
            <button onClick={() => navigate('/login')} className="btn-primary w-full">
              Get Started <Sparkles className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>
    </div>
  );
};

export const LoginPage: React.FC = () => {
  const { login, t } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errors, setErrors] = useState<{ email?: string; password?: string; form?: string }>({});
  const [submitting, setSubmitting] = useState(false);

  const validate = () => {
    const next: typeof errors = {};
    if (!email.trim()) next.email = 'Email is required';
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) next.email = 'Enter a valid email address';
    if (!password) next.password = 'Password is required';
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validate() || submitting) return;
    setSubmitting(true);
    setErrors({});
    try {
      await login(email.trim(), password);
      navigate('/dashboard');
    } catch (err) {
      setErrors({ form: getErrorMessage(err) });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-[#F8F9FC] dark:bg-[#12131A] p-4">
      <div className="card max-w-md w-full p-8">
        <div className="flex items-center gap-3 mb-6">
          <div className="w-10 h-10 rounded-xl bg-[#6C63FF] text-white font-bold flex items-center justify-center">
            S
          </div>
          <div>
            <h1 className="text-xl font-bold">{t('appName')}</h1>
            <p className="text-xs text-slate-500">{t('tagline')}</p>
          </div>
        </div>

        <h2 className="text-lg font-semibold mb-4">{t('login')}</h2>

        <form id="login-form" onSubmit={handleSubmit} noValidate className="space-y-4">
          {errors.form && <span className="error">{errors.form}</span>}

          <div>
            <label htmlFor="email" className="block text-xs font-medium mb-1">
              Email
            </label>
            <input
              id="email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="student@university.edu"
              className="input-field"
            />
            {errors.email && <span className="error">{errors.email}</span>}
          </div>

          <div>
            <label htmlFor="password" className="block text-xs font-medium mb-1">
              Password
            </label>
            <input
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              className="input-field"
            />
            {errors.password && <span className="error">{errors.password}</span>}
          </div>

          <div className="flex items-center justify-between text-xs">
            <Link to="/onboarding" className="text-slate-500 hover:text-[#6C63FF]">
              View Tour
            </Link>
            <Link to="/forgot-password" className="text-[#6C63FF] font-medium hover:underline">
              Forgot Password?
            </Link>
          </div>

          <button id="login-btn" type="submit" disabled={submitting} className="btn-primary w-full">
            {submitting ? 'Signing in...' : t('login')}
          </button>
        </form>

        <p className="text-xs text-center text-slate-500 mt-6">
          Don't have an account?{' '}
          <Link to="/signup" className="text-[#6C63FF] font-semibold hover:underline">
            {t('signup')}
          </Link>
        </p>
      </div>
    </div>
  );
};

export const SignupPage: React.FC = () => {
  const { signup, t } = useAuth();
  const navigate = useNavigate();
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);

  const validate = () => {
    const next: Record<string, string> = {};
    if (!fullName.trim()) next.fullName = 'Full name is required';
    if (!email.trim()) next.email = 'Email is required';
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) next.email = 'Invalid email address';
    if (!password || password.length < 6) next.password = 'Password must be at least 6 characters';
    if (password !== confirmPassword) next.confirmPassword = 'Passwords do not match';
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validate() || submitting) return;
    setSubmitting(true);
    try {
      await signup(fullName.trim(), email.trim(), password);
      navigate('/dashboard');
    } catch (err) {
      setErrors({ form: getErrorMessage(err) });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-[#F8F9FC] dark:bg-[#12131A] p-4">
      <div className="card max-w-md w-full p-8">
        <h1 className="text-2xl font-bold mb-1">Create Account</h1>
        <p className="text-xs text-slate-500 mb-6">Join StudySpark and boost your academic productivity</p>

        <form onSubmit={handleSubmit} noValidate className="space-y-4">
          {errors.form && <span className="error">{errors.form}</span>}
          <div>
            <label className="block text-xs font-medium mb-1">Full Name</label>
            <input value={fullName} onChange={(e) => setFullName(e.target.value)} className="input-field" placeholder="Enter your full name" />
            {errors.fullName && <span className="error">{errors.fullName}</span>}
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Email</label>
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} className="input-field" placeholder="student@university.edu" />
            {errors.email && <span className="error">{errors.email}</span>}
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Password</label>
            <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} className="input-field" placeholder="Minimum 6 characters" />
            {errors.password && <span className="error">{errors.password}</span>}
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Confirm Password</label>
            <input type="password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} className="input-field" placeholder="Re-enter password" />
            {errors.confirmPassword && <span className="error">{errors.confirmPassword}</span>}
          </div>
          <button type="submit" disabled={submitting} className="btn-primary w-full">
            {submitting ? 'Creating account...' : t('signup')}
          </button>
        </form>
        <p className="text-xs text-center text-slate-500 mt-6">
          Already have an account?{' '}
          <Link to="/login" className="text-[#6C63FF] font-semibold hover:underline">
            {t('login')}
          </Link>
        </p>
      </div>
    </div>
  );
};

export const ForgotPasswordFlowPage: React.FC = () => {
  const navigate = useNavigate();
  const [step, setStep] = useState<'EMAIL' | 'OTP' | 'RESET'>('EMAIL');
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [devOtpHint, setDevOtpHint] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const [loading, setLoading] = useState(false);

  const sendOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email.trim()) return setError('Email is required');
    setLoading(true);
    setError('');
    try {
      const { data } = await api.post('/auth/forgot-password', { email: email.trim() });
      setDevOtpHint(data.devOtp || '');
      setInfo('OTP sent! Check your email (Dev OTP: ' + data.devOtp + ')');
      setStep('OTP');
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const verifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!otp.trim()) return setError('OTP is required');
    setLoading(true);
    setError('');
    try {
      await api.post('/auth/verify-otp', { email: email.trim(), otp: otp.trim() });
      setStep('RESET');
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const resetPass = async (e: React.FormEvent) => {
    e.preventDefault();
    if (newPassword.length < 6) return setError('Password must be at least 6 characters');
    if (newPassword !== confirmPassword) return setError('Passwords do not match');
    setLoading(true);
    setError('');
    try {
      await api.post('/auth/reset-password', { email: email.trim(), otp: otp.trim(), newPassword });
      navigate('/login');
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-[#F8F9FC] dark:bg-[#12131A] p-4">
      <div className="card max-w-md w-full p-8">
        <h1 className="text-xl font-bold mb-2">
          {step === 'EMAIL' ? 'Forgot Password' : step === 'OTP' ? 'OTP Verification' : 'Reset Password'}
        </h1>
        {info && <p className="text-xs text-emerald-600 mb-3">{info}</p>}
        {error && <span className="error mb-3">{error}</span>}

        {step === 'EMAIL' && (
          <form onSubmit={sendOtp} className="space-y-4">
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Enter your email" className="input-field" />
            <button type="submit" disabled={loading} className="btn-primary w-full">
              {loading ? 'Sending...' : 'Send OTP'}
            </button>
          </form>
        )}

        {step === 'OTP' && (
          <form onSubmit={verifyOtp} className="space-y-4">
            <input value={otp} onChange={(e) => setOtp(e.target.value)} placeholder={`6-digit OTP ${devOtpHint ? `(${devOtpHint})` : ''}`} className="input-field" />
            <button type="submit" disabled={loading} className="btn-primary w-full">
              {loading ? 'Verifying...' : 'Verify OTP'}
            </button>
          </form>
        )}

        {step === 'RESET' && (
          <form onSubmit={resetPass} className="space-y-4">
            <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} placeholder="New password" className="input-field" />
            <input type="password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} placeholder="Confirm new password" className="input-field" />
            <button type="submit" disabled={loading} className="btn-primary w-full">
              {loading ? 'Resetting...' : 'Reset Password'}
            </button>
          </form>
        )}

        <div className="mt-4 text-center">
          <Link to="/login" className="text-xs text-[#6C63FF] hover:underline">Back to Login</Link>
        </div>
      </div>
    </div>
  );
};
