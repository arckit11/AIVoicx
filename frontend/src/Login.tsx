import { useEffect, useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Mail, Lock, Phone, ArrowRight, Loader2, CheckCircle2 } from 'lucide-react';
import { authService } from './services/authService';
import { sessionService } from './services/sessionService';
import { useCartStore } from './store';

export default function Login() {
  const location = useLocation();
  const [isLogin, setIsLogin] = useState(() => {
    const params = new URLSearchParams(location.search);
    return params.get('mode') !== 'signup';
  });
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);

  const navigate = useNavigate();
  const { login, isAuthenticated, voiceAuth } = useCartStore();

  useEffect(() => {
    const params = new URLSearchParams(location.search);
    setIsLogin(params.get('mode') !== 'signup');
  }, [location.search]);

  const [formData, setFormData] = useState({
    email: '',
    password: '',
    confirmPassword: '',
    phone: ''
  });

  useEffect(() => {
    if (voiceAuth.mode !== 'signin') {
      return;
    }

    setIsLogin(true);
    setFormData((current) => ({
      ...current,
      email: voiceAuth.email || voiceAuth.pendingEmail || current.email,
      password: voiceAuth.password || voiceAuth.pendingPassword || current.password,
    }));
  }, [voiceAuth]);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
    setError(null);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    const trimmedEmail = formData.email.trim();
    const trimmedPhone = formData.phone.trim();

    if (!trimmedEmail) {
      setError('Email is required');
      return;
    }

    if (!isLogin && !trimmedPhone) {
      setError('Phone number is required');
      return;
    }

    if (formData.password.length < 8) {
      setError('Password must be at least 8 characters');
      return;
    }

    if (!isLogin && formData.password !== formData.confirmPassword) {
      setError('Passwords do not match');
      return;
    }

    setIsLoading(true);

    try {
      if (isLogin) {
        // Login Flow
        const response = await authService.login(trimmedEmail, formData.password);
        const claims = authService.parseJwt(response.access_token);
        if (!claims) {
          throw new Error('Received an invalid login token from the server');
        }

        login(response.access_token, {
          userId: claims.user_id,
          tenantId: claims.tenant_id,
          email: claims.email,
          roles: claims.roles || []
        });

        // Initialize session
        try {
          console.log('Initiating session creation with tenant_id:', claims.tenant_id, 'user_id:', claims.user_id);
          const session = await sessionService.createSession(claims.tenant_id, claims.user_id);
          console.log('Session created successfully:', session.session_id);
          useCartStore.getState().setSessionId(session.session_id);
        } catch (sessionErr: any) {
          const errorMsg = sessionErr?.message || String(sessionErr);
          console.error("Session initialization failed - Voice Assistant might be restricted:", errorMsg);
          // Don't block login, but show the error in UI
          setError(`Session initialization failed: ${errorMsg}. Voice features may be limited.`);
          // Still navigate, but keep the error visible
          setTimeout(() => navigate('/'), 2000);
          return;
        }
        
        setSuccess(true);
        setTimeout(() => navigate('/'), 1000);
      } else {
        // Register Flow
        const response = await authService.register(trimmedEmail, trimmedPhone, formData.password);
        const claims = authService.parseJwt(response.access_token);
        if (!claims) {
          throw new Error('Received an invalid signup token from the server');
        }

        login(response.access_token, {
          userId: claims.user_id,
          tenantId: claims.tenant_id,
          email: claims.email,
          roles: claims.roles || []
        });

        // Initialize session
        try {
          console.log('Initiating session creation with tenant_id:', claims.tenant_id, 'user_id:', claims.user_id);
          const session = await sessionService.createSession(claims.tenant_id, claims.user_id);
          console.log('Session created successfully:', session.session_id);
          useCartStore.getState().setSessionId(session.session_id);
        } catch (sessionErr: any) {
          const errorMsg = sessionErr?.message || String(sessionErr);
          console.error("Session initialization failed - Voice Assistant might be restricted:", errorMsg);
          // Don't block login, but show the error in UI
          setError(`Session initialization failed: ${errorMsg}. Voice features may be limited.`);
          // Still navigate, but keep the error visible
          setTimeout(() => navigate('/'), 2000);
          return;
        }

        setSuccess(true);
        setTimeout(() => navigate('/'), 1000);
      }
    } catch (err: unknown) {
      const message = err instanceof Error ? err.message : 'An unexpected error occurred';
      setError(message);
    } finally {
      setIsLoading(false);
    }
  };

  if (isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  if (success) {
    return (
      <div className="min-h-[80vh] flex items-center justify-center animation-fade-in px-4">
        <div className="bg-white/70 backdrop-blur-2xl p-12 rounded-3xl shadow-soft border border-gray-100 max-w-md w-full text-center">
          <div className="w-20 h-20 bg-green-50 rounded-full flex items-center justify-center mx-auto mb-6">
            <CheckCircle2 className="w-10 h-10 text-green-500" />
          </div>
          <h2 className="text-2xl font-black text-gray-900 mb-2">Welcome{isLogin ? ' Back' : ''}!</h2>
          <p className="text-gray-500 font-medium">Redirecting you to the store...</p>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-[80vh] flex items-center justify-center animation-fade-in px-4 py-12 relative overflow-hidden">
      {/* Decorative background elements */}
      <div className="absolute top-1/2 left-1/4 -translate-y-1/2 -translate-x-1/2 w-96 h-96 bg-indigo-200/40 blur-3xl rounded-full mix-blend-multiply pointer-events-none" />
      <div className="absolute top-1/2 right-1/4 -translate-y-1/2 translate-x-1/2 w-96 h-96 bg-purple-200/40 blur-3xl rounded-full mix-blend-multiply pointer-events-none animation-delay-200" />

      <div className="w-full max-w-md relative z-10">
        <div className="bg-white/80 backdrop-blur-2xl p-8 sm:p-10 rounded-3xl shadow-[0_8px_40px_-5px_rgba(0,0,0,0.08)] border border-white/50">
          
          <div className="text-center mb-10">
            <h1 className="text-3xl font-black tracking-tight text-gray-900 mb-2">
              {isLogin ? 'Welcome Back' : 'Create Account'}
            </h1>
            <p className="text-sm font-medium text-gray-500">
              {isLogin ? 'Enter your details to access your account' : 'Join Voix Nova for a premium experience'}
            </p>
          </div>

          {isLogin && voiceAuth.mode === 'signin' && voiceAuth.step !== 'idle' && (
            <div className="mb-6 rounded-2xl border border-indigo-100 bg-indigo-50 px-4 py-3 text-sm font-medium text-indigo-900">
              Voice sign-in is active. Use the assistant button to confirm your email and password.
            </div>
          )}

          {/* Toggle Tabs */}
          <div className="flex bg-gray-100/80 p-1.5 rounded-2xl mb-8 backdrop-blur-sm">
            <button
              type="button"
              onClick={() => { setIsLogin(true); setError(null); }}
              className={`flex-1 py-3 px-4 text-sm font-bold rounded-xl transition-all ${
                isLogin 
                  ? 'bg-white text-gray-900 shadow-sm' 
                  : 'text-gray-500 hover:text-gray-700'
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => { setIsLogin(false); setError(null); }}
              className={`flex-1 py-3 px-4 text-sm font-bold rounded-xl transition-all ${
                !isLogin 
                  ? 'bg-white text-gray-900 shadow-sm' 
                  : 'text-gray-500 hover:text-gray-700'
              }`}
            >
              Sign Up
            </button>
          </div>

          <form onSubmit={handleSubmit} className="space-y-5">
            <div>
              <label className="block text-xs font-bold text-gray-700 mb-2 uppercase tracking-wider">Email Address</label>
              <div className="relative group">
                <div className="absolute inset-y-0 left-0 pl-4 flex items-center pointer-events-none">
                  <Mail className="h-5 w-5 text-gray-400 group-focus-within:text-indigo-500 transition-colors" />
                </div>
                <input
                  type="email"
                  name="email"
                  required
                  value={formData.email}
                  onChange={handleChange}
                  className="block w-full pl-11 pr-4 py-3.5 bg-gray-50/50 border border-gray-200 rounded-xl text-sm focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 transition-all font-medium placeholder:text-gray-400"
                  placeholder="you@example.com"
                />
              </div>
            </div>

            {!isLogin && (
              <div className="animation-fade-in">
                <label className="block text-xs font-bold text-gray-700 mb-2 uppercase tracking-wider">Phone Number</label>
                <div className="relative group">
                  <div className="absolute inset-y-0 left-0 pl-4 flex items-center pointer-events-none">
                    <Phone className="h-5 w-5 text-gray-400 group-focus-within:text-indigo-500 transition-colors" />
                  </div>
                  <input
                    type="tel"
                    name="phone"
                    required
                    value={formData.phone}
                    onChange={handleChange}
                    className="block w-full pl-11 pr-4 py-3.5 bg-gray-50/50 border border-gray-200 rounded-xl text-sm focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 transition-all font-medium placeholder:text-gray-400"
                    placeholder="+1 (555) 000-0000"
                  />
                </div>
              </div>
            )}

            <div>
              <div className="flex justify-between items-center mb-2">
                <label className="block text-xs font-bold text-gray-700 uppercase tracking-wider">Password</label>
                {isLogin && (
                  <a href="#" className="text-xs font-bold text-indigo-600 hover:text-indigo-500 transition-colors">
                    Forgot password?
                  </a>
                )}
              </div>
              <div className="relative group">
                <div className="absolute inset-y-0 left-0 pl-4 flex items-center pointer-events-none">
                  <Lock className="h-5 w-5 text-gray-400 group-focus-within:text-indigo-500 transition-colors" />
                </div>
                <input
                  type="password"
                  name="password"
                  required
                  value={formData.password}
                  onChange={handleChange}
                  className="block w-full pl-11 pr-4 py-3.5 bg-gray-50/50 border border-gray-200 rounded-xl text-sm focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 transition-all font-medium placeholder:text-gray-400"
                  placeholder="••••••••"
                />
              </div>
            </div>

            {!isLogin && (
              <div className="animation-fade-in">
                <label className="block text-xs font-bold text-gray-700 mb-2 uppercase tracking-wider">Confirm Password</label>
                <div className="relative group">
                  <div className="absolute inset-y-0 left-0 pl-4 flex items-center pointer-events-none">
                    <Lock className="h-5 w-5 text-gray-400 group-focus-within:text-indigo-500 transition-colors" />
                  </div>
                  <input
                    type="password"
                    name="confirmPassword"
                    required
                    value={formData.confirmPassword}
                    onChange={handleChange}
                    className="block w-full pl-11 pr-4 py-3.5 bg-gray-50/50 border border-gray-200 rounded-xl text-sm focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 transition-all font-medium placeholder:text-gray-400"
                    placeholder="••••••••"
                  />
                </div>
              </div>
            )}

            {error && (
              <div className="p-4 bg-red-50 rounded-xl border border-red-100 flex items-start gap-3 animation-fade-in">
                <div className="text-sm font-bold text-red-600 mt-0.5">{error}</div>
              </div>
            )}

            <button
              type="submit"
              disabled={isLoading}
              className="w-full flex items-center justify-center gap-2 py-4 px-4 bg-gray-900 hover:bg-indigo-600 text-white font-bold rounded-xl transition-all shadow-md hover:shadow-xl hover:-translate-y-0.5 disabled:opacity-70 disabled:hover:transform-none disabled:hover:bg-gray-900 group mt-6"
            >
              {isLoading ? (
                <Loader2 className="w-5 h-5 animate-spin" />
              ) : (
                <>
                  {isLogin ? 'Sign In' : 'Create Account'}
                  <ArrowRight className="w-5 h-5 group-hover:translate-x-1 transition-transform" />
                </>
              )}
            </button>
          </form>

          <p className="mt-8 text-center text-xs font-medium text-gray-400 leading-relaxed">
            By continuing, you agree to Voix Nova's <br/>
            <a href="#" className="underline hover:text-gray-600 transition-colors">Terms of Service</a> and <a href="#" className="underline hover:text-gray-600 transition-colors">Privacy Policy</a>.
          </p>
        </div>
      </div>
    </div>
  );
}
