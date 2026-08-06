import React, { useState } from 'react';
import axios from 'axios';
import { Lock, Mail, User, ShieldAlert, CheckCircle } from 'lucide-react';

interface AuthProps {
  onLoginSuccess: (user: any) => void;
  backendUrl: string;
}

export default function Auth({ onLoginSuccess, backendUrl }: AuthProps) {
  const [isLogin, setIsLogin] = useState(true);
  const [isOtpPending, setIsOtpPending] = useState(false);
  
  // Forms state
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState('cashier');
  const [otpCode, setOtpCode] = useState('');
  
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setMessage('');
    setLoading(true);

    try {
      if (isLogin) {
        // Log in
        const res = await axios.post(`${backendUrl}/api/auth/login`, {
          usernameOrEmail: username,
          password
        });
        const tokenData = res.data.data;
        localStorage.setItem('token', tokenData.accessToken);
        localStorage.setItem('refreshToken', tokenData.refreshToken);
        localStorage.setItem('user', JSON.stringify(tokenData));
        onLoginSuccess(tokenData);
      } else {
        // Register
        const res = await axios.post(`${backendUrl}/api/auth/register`, {
          username,
          email,
          password,
          role
        });
        setMessage(res.data.message || 'Registration successful. An OTP has been sent to your email.');
        setIsOtpPending(true);
      }
    } catch (err: any) {
      setError(err.response?.data?.message || 'Authentication failed. Please check credentials.');
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setMessage('');
    setLoading(true);

    try {
      await axios.post(`${backendUrl}/api/auth/verify-otp?email=${email}&otp=${otpCode}`);
      setMessage('OTP Verified successfully. Please login to your account.');
      setIsOtpPending(false);
      setIsLogin(true);
      setPassword('');
      setUsername(email); // autofill email as username
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to verify OTP.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-[#090d16] relative px-4 overflow-hidden">
      {/* Background Orbs */}
      <div className="absolute top-1/4 left-1/4 w-96 h-96 bg-blue-600/10 rounded-full blur-[100px] pointer-events-none"></div>
      <div className="absolute bottom-1/4 right-1/4 w-96 h-96 bg-purple-600/10 rounded-full blur-[100px] pointer-events-none"></div>

      <div className="w-full max-w-md glass-panel-glow rounded-3xl p-8 z-10">
        <div className="text-center mb-8">
          <div className="inline-block px-4 py-1.5 rounded-full bg-blue-500/10 text-blue-400 border border-blue-500/20 text-xs font-semibold uppercase tracking-wider mb-3">
            StockFlow AI Platform
          </div>
          <h2 className="text-3xl font-extrabold tracking-tight bg-gradient-to-r from-white via-slate-200 to-slate-400 bg-clip-text text-transparent">
            {isOtpPending ? 'Verify Account' : isLogin ? 'Welcome Back' : 'Create Account'}
          </h2>
          <p className="text-slate-400 text-sm mt-1">
            {isOtpPending ? 'Enter the code sent to your email (or backend logs in dev)' : isLogin ? 'Sign in to access your dashboard' : 'Register a new store staff role'}
          </p>
        </div>

        {error && (
          <div className="mb-6 p-4 rounded-xl bg-red-500/10 border border-red-500/20 text-red-400 text-sm flex items-center gap-3">
            <ShieldAlert size={18} />
            <span>{error}</span>
          </div>
        )}

        {message && (
          <div className="mb-6 p-4 rounded-xl bg-green-500/10 border border-green-500/20 text-green-400 text-sm flex items-center gap-3">
            <CheckCircle size={18} />
            <span>{message}</span>
          </div>
        )}

        {isOtpPending ? (
          <form onSubmit={handleVerifyOtp} className="space-y-5">
            <div>
              <label className="block text-xs font-semibold text-slate-400 uppercase tracking-wider mb-2">OTP Verification Code</label>
              <div className="relative">
                <input
                  type="text"
                  placeholder="Enter 6-digit OTP code"
                  className="w-full pl-4 pr-4 py-3 rounded-xl glass-input text-sm"
                  value={otpCode}
                  onChange={(e) => setOtpCode(e.target.value)}
                  required
                />
              </div>
            </div>
            <button
              type="submit"
              disabled={loading}
              className="w-full py-3 bg-gradient-to-r from-blue-600 to-purple-600 hover:from-blue-500 hover:to-purple-500 rounded-xl text-sm font-semibold tracking-wide glow-btn shadow-lg"
            >
              {loading ? 'Verifying...' : 'Verify OTP & Activate'}
            </button>
            <button
              type="button"
              className="w-full text-center text-xs text-slate-400 hover:text-white transition"
              onClick={() => setIsOtpPending(false)}
            >
              Back to registration
            </button>
          </form>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-5">
            {!isLogin && (
              <div>
                <label className="block text-xs font-semibold text-slate-400 uppercase tracking-wider mb-2">Email Address</label>
                <div className="relative">
                  <span className="absolute left-4 top-3.5 text-slate-500"><Mail size={16} /></span>
                  <input
                    type="email"
                    placeholder="name@company.com"
                    className="w-full pl-11 pr-4 py-3 rounded-xl glass-input text-sm"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    required
                  />
                </div>
              </div>
            )}

            <div>
              <label className="block text-xs font-semibold text-slate-400 uppercase tracking-wider mb-2">
                {isLogin ? 'Username or Email' : 'Username'}
              </label>
              <div className="relative">
                <span className="absolute left-4 top-3.5 text-slate-500"><User size={16} /></span>
                <input
                  type="text"
                  placeholder="johndoe"
                  className="w-full pl-11 pr-4 py-3 rounded-xl glass-input text-sm"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  required
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-400 uppercase tracking-wider mb-2">Password</label>
              <div className="relative">
                <span className="absolute left-4 top-3.5 text-slate-500"><Lock size={16} /></span>
                <input
                  type="password"
                  placeholder="••••••••"
                  className="w-full pl-11 pr-4 py-3 rounded-xl glass-input text-sm"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </div>
            </div>

            {!isLogin && (
              <div>
                <label className="block text-xs font-semibold text-slate-400 uppercase tracking-wider mb-2">System Role</label>
                <select
                  className="w-full px-4 py-3 rounded-xl glass-input text-sm appearance-none cursor-pointer"
                  value={role}
                  onChange={(e) => setRole(e.target.value)}
                >
                  <option value="cashier">Cashier</option>
                  <option value="staff">Store Staff</option>
                  <option value="manager">Store Manager</option>
                  <option value="admin">Administrator</option>
                </select>
              </div>
            )}

            <button
              type="submit"
              disabled={loading}
              className="w-full py-3 bg-gradient-to-r from-blue-600 to-purple-600 hover:from-blue-500 hover:to-purple-500 rounded-xl text-sm font-semibold tracking-wide glow-btn shadow-lg"
            >
              {loading ? 'Processing...' : isLogin ? 'Sign In' : 'Sign Up'}
            </button>

            <div className="text-center mt-6">
              <span className="text-xs text-slate-400">
                {isLogin ? "Don't have an account? " : "Already have an account? "}
                <button
                  type="button"
                  className="text-blue-400 hover:underline font-semibold"
                  onClick={() => setIsLogin(!isLogin)}
                >
                  {isLogin ? 'Register Store User' : 'Login'}
                </button>
              </span>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
