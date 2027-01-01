import React, { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowRight,
  CheckCircle2,
  Eye,
  EyeOff,
  Globe,
  KeyRound,
  Lock,
  ShieldCheck,
  Sparkles,
  User,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useI18n } from '../i18n/I18nContext';
import { apiFetch } from '../lib/api';
import { IAM_ISSUER, WebSessionInfo, beginOAuthLogin, fetchWebSession } from '../lib/auth';
import cstadLogo from '../assets/cstad-logo.png';
import { ProviderIcon } from '@/components/dashboard/ProviderIcon';

const AuthShell: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { lang, setLang, t } = useI18n();
  return (
    <div className="auth-shell">
      <div className="auth-container">
        <aside className="auth-showcase" aria-label={t('app.brand')}>
          <div className="auth-showcase-grid" aria-hidden="true" />
          <div className="auth-showcase-orb auth-showcase-orb-1" aria-hidden="true" />
          <div className="auth-showcase-orb auth-showcase-orb-2" aria-hidden="true" />

          <div className="auth-showcase-inner">
            <div className="auth-showcase-brand">
              <img
                src={cstadLogo}
                alt={t('app.brand')}
                width={54}
                height={54}
                fetchPriority="high"
                className="brand-logo brand-logo-lg"
              />
              <div>
                <div className="auth-showcase-brand-title">{t('app.brand')}</div>
                <div className="auth-showcase-brand-sub">{t('app.subtitle')}</div>
              </div>
            </div>

            <div className="auth-showcase-copy">
              <span className="auth-pill">
                <Sparkles size={13} aria-hidden="true" />
                <span>{t('auth.heroBadge')}</span>
              </span>
              <h2>{t('auth.heroHeadline')}</h2>
              <p>{t('auth.heroSubtitle')}</p>

              <ul className="auth-features">
                <li>
                  <span className="auth-feature-icon" aria-hidden="true">
                    <ShieldCheck size={17} />
                  </span>
                  <div>
                    <strong>{t('auth.heroFeat1Title')}</strong>
                    <span>{t('auth.heroFeat1Desc')}</span>
                  </div>
                </li>
                <li>
                  <span className="auth-feature-icon" aria-hidden="true">
                    <KeyRound size={17} />
                  </span>
                  <div>
                    <strong>{t('auth.heroFeat2Title')}</strong>
                    <span>{t('auth.heroFeat2Desc')}</span>
                  </div>
                </li>
                <li>
                  <span className="auth-feature-icon" aria-hidden="true">
                    <Globe size={17} />
                  </span>
                  <div>
                    <strong>{t('auth.heroFeat3Title')}</strong>
                    <span>{t('auth.heroFeat3Desc')}</span>
                  </div>
                </li>
              </ul>
            </div>

            <div className="auth-showcase-footer">
              <span className="auth-trust-dot" aria-hidden="true" />
              <span>OAuth2 · OpenID Connect · PKCE</span>
            </div>
          </div>
        </aside>

        <main className="auth-panel">
          <div className="auth-panel-top">
            <div className="brand-bar auth-mobile-brand" style={{ padding: 0 }}>
              <img
                src={cstadLogo}
                alt={t('app.brand')}
                width={40}
                height={40}
                className="brand-logo"
              />
              <div>
                <div className="brand-title">{t('app.brand')}</div>
                <div className="brand-sub">{t('app.subtitle')}</div>
              </div>
            </div>

            <div className="lang-switch" role="group" aria-label="Language">
              <button
                type="button"
                className={`lang-pill ${lang === 'en' ? 'active' : ''}`}
                aria-pressed={lang === 'en'}
                onClick={() => setLang('en')}
              >
                {t('lang.en')}
              </button>
              <button
                type="button"
                className={`lang-pill ${lang === 'km' ? 'active' : ''}`}
                aria-pressed={lang === 'km'}
                onClick={() => setLang('km')}
              >
                {t('lang.km')}
              </button>
            </div>
          </div>

          <div className="auth-panel-body">{children}</div>
        </main>
      </div>
    </div>
  );
};

export const LoginLandingPage: React.FC = () => {
  const { authenticated, isAdmin } = useAuth();
  const { t } = useI18n();
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const [session, setSession] = useState<WebSessionInfo | null>(null);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const hasError = params.has('error');
  const hasLogout = params.has('logout');
  const hasRegistered = params.has('registered');
  const hasOAuthError = params.has('oauth2error');

  useEffect(() => {
    if (authenticated) {
      navigate(isAdmin ? '/admin/overview' : '/account/profile', { replace: true });
      return;
    }
    fetchWebSession()
      .then((info) => {
        setSession(info);
        if (info.authenticated && !hasLogout) {
          void beginOAuthLogin();
        }
      })
      .catch(() => {});
  }, [authenticated, isAdmin, navigate, hasLogout]);

  const providerLabel = (p: string) => {
    if (p.toLowerCase() === 'github') return 'GitHub';
    return p.charAt(0).toUpperCase() + p.slice(1);
  };

  return (
    <AuthShell>
      <div className="auth-heading">
        <h1>{t('auth.welcomeBack')}</h1>
        <p>{t('auth.welcomeSubtitle')}</p>
      </div>

      {hasError && (
        <div className="auth-alert auth-alert-danger" role="alert">
          <AlertCircle size={17} aria-hidden="true" />
          <span>{t('auth.loginError')}</span>
        </div>
      )}
      {hasOAuthError && (
        <div className="auth-alert auth-alert-danger" role="alert">
          <AlertCircle size={17} aria-hidden="true" />
          <span>{t('auth.oauthError')}</span>
        </div>
      )}
      {hasLogout && (
        <div className="auth-alert auth-alert-success" role="status">
          <CheckCircle2 size={17} aria-hidden="true" />
          <span>{t('auth.logoutSuccess')}</span>
        </div>
      )}
      {hasRegistered && (
        <div className="auth-alert auth-alert-success" role="status">
          <CheckCircle2 size={17} aria-hidden="true" />
          <span>{t('auth.registerSuccess')}</span>
        </div>
      )}

      <form
        method="post"
        action={`${IAM_ISSUER}/login`}
        className="auth-form"
        onSubmit={() => setSubmitting(true)}
      >
        {session?.csrfToken && (
          <input type="hidden" name={session.csrfParameterName} value={session.csrfToken} />
        )}

        <div className="auth-field">
          <label htmlFor="login-user">{t('auth.resetIdentifier')}</label>
          <div className="auth-input-wrap">
            <User size={17} className="auth-input-icon" aria-hidden="true" />
            <input
              id="login-user"
              name="username"
              type="text"
              autoComplete="username"
              autoCapitalize="none"
              autoCorrect="off"
              spellCheck={false}
              enterKeyHint="next"
              placeholder={t('auth.identifierPlaceholder')}
              required
              value={username}
              onChange={(e) => setUsername(e.target.value)}
            />
          </div>
        </div>

        <div className="auth-field">
          <div className="auth-label-row">
            <label htmlFor="login-pass">{t('auth.passwordLabel')}</label>
            <Link to="/forgot-password" className="auth-inline-link">
              {t('auth.forgotPassword')}
            </Link>
          </div>
          <div className="auth-input-wrap">
            <Lock size={17} className="auth-input-icon" aria-hidden="true" />
            <input
              id="login-pass"
              name="password"
              type={showPassword ? 'text' : 'password'}
              autoComplete="current-password"
              enterKeyHint="done"
              placeholder={t('auth.passwordPlaceholder')}
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
            <button
              type="button"
              className="auth-eye-btn"
              aria-label={showPassword ? t('auth.hidePassword') : t('auth.showPassword')}
              aria-pressed={showPassword}
              onClick={() => setShowPassword((v) => !v)}
            >
              {showPassword ? <EyeOff size={17} aria-hidden="true" /> : <Eye size={17} aria-hidden="true" />}
            </button>
          </div>
        </div>

        <button type="submit" className="auth-submit-btn" disabled={submitting}>
          <span>{submitting ? t('auth.signingIn') : t('nav.signIn')}</span>
          <ArrowRight size={17} aria-hidden="true" />
        </button>
      </form>

      <div className="auth-divider" role="separator">
        <span>{t('auth.orContinueWith')}</span>
      </div>

      <div className="auth-providers">
        {(session?.providers ?? ['google', 'github', 'facebook', 'telegram']).map((provider) => (
          <a
            key={provider}
            href={`${IAM_ISSUER}/oauth2/authorization/${provider}`}
            className="auth-provider-btn"
          >
            <ProviderIcon provider={provider} />
            <span>{providerLabel(provider)}</span>
          </a>
        ))}
      </div>

      <p className="auth-footer-prompt">
        <span>{t('auth.noAccount')}</span>{' '}
        <Link to="/register" className="auth-footer-link">
          {t('auth.createAccount')}
        </Link>
      </p>
    </AuthShell>
  );
};

export const OAuthCallbackPage: React.FC = () => {
  const [params] = useSearchParams();
  const { completeCallback } = useAuth();
  const { t } = useI18n();
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);
  const started = useRef(false);

  useEffect(() => {
    if (started.current) return;
    started.current = true;
    const err = params.get('error');
    const code = params.get('code');
    const state = params.get('state');
    if (err || !code) {
      setError(params.get('error_description') || err || t('auth.callbackError'));
      return;
    }
    completeCallback(code, state)
      .then(({ isAdmin }) => {
        navigate(isAdmin ? '/admin/overview' : '/account/profile', { replace: true });
      })
      .catch((e: Error) => setError(e.message || t('auth.callbackError')));
  }, [params, completeCallback, navigate, t]);

  return (
    <AuthShell>
      {error ? (
        <div className="auth-form">
          <div className="auth-alert auth-alert-danger" role="alert">
            <AlertCircle size={17} aria-hidden="true" />
            <span>{error}</span>
          </div>
          <Link to="/login" className="auth-submit-btn">
            <span>{t('auth.backToSignIn')}</span>
          </Link>
        </div>
      ) : (
        <div className="auth-loading-state" role="status">
          <div className="auth-spinner" aria-hidden="true" />
          <p>{t('auth.completing')}</p>
        </div>
      )}
    </AuthShell>
  );
};

export const ConsentPage: React.FC = () => {
  const [params] = useSearchParams();
  const { t } = useI18n();
  const [data, setData] = useState<{
    clientId: string;
    clientName: string;
    state: string;
    scopes: string[];
    csrfParameterName: string;
    csrfToken: string;
  } | null>(null);
  const [selected, setSelected] = useState<string[]>([]);
  const [err, setErr] = useState<string | null>(null);

  useEffect(() => {
    const qs = params.toString();
    fetch(`${IAM_ISSUER}/web-api/consent?${qs}`, { credentials: 'include' })
      .then(async (res) => {
        if (!res.ok) throw new Error('Invalid authorization consent request');
        const json = await res.json();
        setData(json);
        setSelected(json.scopes || []);
      })
      .catch((e: Error) => setErr(e.message));
  }, [params]);

  const toggle = (scope: string) => {
    setSelected((prev) => (prev.includes(scope) ? prev.filter((s) => s !== scope) : [...prev, scope]));
  };

  return (
    <AuthShell>
      <div className="auth-heading">
        <h1>Authorize Application</h1>
        {data && (
          <p>
            <strong>{data.clientName}</strong> (<span className="mono">{data.clientId}</span>) wants to access your account.
          </p>
        )}
      </div>

      {err && (
        <div className="auth-alert auth-alert-danger" role="alert">
          <AlertCircle size={17} aria-hidden="true" />
          <span>{err}</span>
        </div>
      )}

      {data && (
        <form method="post" action={`${IAM_ISSUER}/oauth2/authorize`} className="auth-form">
          <input type="hidden" name={data.csrfParameterName} value={data.csrfToken} />
          <input type="hidden" name="client_id" value={data.clientId} />
          <input type="hidden" name="state" value={data.state} />
          <div className="auth-scope-list">
            {data.scopes.map((scope) => (
              <label key={scope} className="auth-scope-item">
                <input
                  type="checkbox"
                  name="scope"
                  value={scope}
                  checked={selected.includes(scope)}
                  onChange={() => toggle(scope)}
                />
                <span className="mono">{scope}</span>
              </label>
            ))}
          </div>
          <div className="auth-actions-row">
            <button type="submit" className="auth-submit-btn" style={{ flex: 1 }}>
              Allow Access
            </button>
            <button
              type="button"
              className="auth-provider-btn"
              style={{ flex: 1 }}
              onClick={() => {
                setSelected([]);
                const form = document.createElement('form');
                form.method = 'post';
                form.action = `${IAM_ISSUER}/oauth2/authorize`;
                for (const [k, v] of [
                  [data.csrfParameterName, data.csrfToken],
                  ['client_id', data.clientId],
                  ['state', data.state],
                ]) {
                  const input = document.createElement('input');
                  input.type = 'hidden';
                  input.name = k;
                  input.value = v;
                  form.appendChild(input);
                }
                document.body.appendChild(form);
                form.submit();
              }}
            >
              {t('common.cancel')}
            </button>
          </div>
        </form>
      )}
    </AuthShell>
  );
};

export const FederationCompletePage: React.FC = () => {
  const { t } = useI18n();
  const navigate = useNavigate();
  const [info, setInfo] = useState<{
    pending: boolean;
    flow?: string;
    provider?: string;
    email?: string;
    givenName?: string;
    familyName?: string;
    needEmail?: boolean;
    needGivenName?: boolean;
    needFamilyName?: boolean;
    csrfHeaderName: string;
    csrfParameterName: string;
    csrfToken: string;
  } | null>(null);
  const [email, setEmail] = useState('');
  const [givenName, setGivenName] = useState('');
  const [familyName, setFamilyName] = useState('');
  const [err, setErr] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    fetch(`${IAM_ISSUER}/web-api/federation/pending`, { credentials: 'include' })
      .then((r) => r.json())
      .then((json) => {
        if (!json.pending) {
          navigate('/login?oauth2error', { replace: true });
          return;
        }
        setInfo(json);
        setEmail(json.email || '');
        setGivenName(json.givenName || '');
        setFamilyName(json.familyName || '');
      })
      .catch(() => navigate('/login?oauth2error', { replace: true }));
  }, [navigate]);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!info) return;
    setBusy(true);
    setErr(null);
    try {
      const res = await fetch(`${IAM_ISSUER}/web-api/federation/complete`, {
        method: 'POST',
        credentials: 'include',
        headers: {
          'Content-Type': 'application/json',
          [info.csrfHeaderName]: info.csrfToken,
        },
        body: JSON.stringify({ flow: info.flow, email, givenName, familyName }),
      });
      if (!res.ok) {
        const data = await res.json().catch(() => ({}));
        throw new Error(data.message || 'Unable to complete profile');
      }
      await beginOAuthLogin();
    } catch (ex) {
      setErr((ex as Error).message);
      setBusy(false);
    }
  };

  return (
    <AuthShell>
      <div className="auth-heading">
        <h1>Complete your profile</h1>
        <p>Add the missing details below to finish creating your account.</p>
      </div>
      {err && (
        <div className="auth-alert auth-alert-danger" role="alert">
          <AlertCircle size={17} aria-hidden="true" />
          <span>{err}</span>
        </div>
      )}
      {info && (
        <div className="auth-form">
          <form onSubmit={submit} className="auth-form">
            {info.needEmail && (
              <div className="auth-field">
                <label htmlFor="fed-email">{t('profile.email')}</label>
                <div className="auth-input-wrap auth-input-plain">
                  <input
                    id="fed-email"
                    type="email"
                    autoComplete="email"
                    spellCheck={false}
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                  />
                </div>
              </div>
            )}
            {info.needGivenName && (
              <div className="auth-field">
                <label htmlFor="fed-given">{t('profile.givenName')}</label>
                <div className="auth-input-wrap auth-input-plain">
                  <input
                    id="fed-given"
                    autoComplete="given-name"
                    required
                    value={givenName}
                    onChange={(e) => setGivenName(e.target.value)}
                  />
                </div>
              </div>
            )}
            {info.needFamilyName && (
              <div className="auth-field">
                <label htmlFor="fed-family">{t('profile.familyName')}</label>
                <div className="auth-input-wrap auth-input-plain">
                  <input
                    id="fed-family"
                    autoComplete="family-name"
                    required
                    value={familyName}
                    onChange={(e) => setFamilyName(e.target.value)}
                  />
                </div>
              </div>
            )}
            <button type="submit" className="auth-submit-btn" disabled={busy}>
              <span>{busy ? t('common.saving') : t('auth.createAccount')}</span>
              <ArrowRight size={17} aria-hidden="true" />
            </button>
          </form>
          <form method="post" action={`${IAM_ISSUER}/federation/cancel`}>
            <input type="hidden" name={info.csrfParameterName} value={info.csrfToken} />
            <button type="submit" className="auth-provider-btn" style={{ inlineSize: '100%' }}>
              {t('common.cancel')}
            </button>
          </form>
        </div>
      )}
    </AuthShell>
  );
};

export const RegisterPage: React.FC = () => {
  const { lang, t } = useI18n();
  const navigate = useNavigate();
  const [form, setForm] = useState({
    username: '',
    email: '',
    givenName: '',
    familyName: '',
    password: '',
    confirmPassword: '',
  });
  const [showPass, setShowPass] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const onSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await apiFetch('/api/auth/register', {
        method: 'POST',
        auth: false,
        body: { ...form, locale: lang },
      });
      navigate('/login?registered', { replace: true });
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <AuthShell>
      <div className="auth-heading">
        <h1>{t('auth.registerTitle')}</h1>
        <p>{t('auth.registerSubtitle')}</p>
      </div>
      {error && (
        <div className="auth-alert auth-alert-danger" role="alert">
          <AlertCircle size={17} aria-hidden="true" />
          <span>{error}</span>
        </div>
      )}
      <form onSubmit={onSubmit} className="auth-form">
        <div className="form-grid">
          <div className="auth-field">
            <label htmlFor="reg-given">{t('profile.givenName')}</label>
            <div className="auth-input-wrap auth-input-plain">
              <input
                id="reg-given"
                autoComplete="given-name"
                required
                value={form.givenName}
                onChange={(e) => setForm({ ...form, givenName: e.target.value })}
              />
            </div>
          </div>
          <div className="auth-field">
            <label htmlFor="reg-family">{t('profile.familyName')}</label>
            <div className="auth-input-wrap auth-input-plain">
              <input
                id="reg-family"
                autoComplete="family-name"
                required
                value={form.familyName}
                onChange={(e) => setForm({ ...form, familyName: e.target.value })}
              />
            </div>
          </div>
          <div className="auth-field span-2">
            <label htmlFor="reg-user">{t('profile.username')}</label>
            <div className="auth-input-wrap auth-input-plain">
              <input
                id="reg-user"
                autoComplete="username"
                autoCapitalize="none"
                autoCorrect="off"
                spellCheck={false}
                required
                value={form.username}
                onChange={(e) => setForm({ ...form, username: e.target.value })}
              />
            </div>
          </div>
          <div className="auth-field span-2">
            <label htmlFor="reg-email">{t('profile.email')}</label>
            <div className="auth-input-wrap auth-input-plain">
              <input
                id="reg-email"
                type="email"
                autoComplete="email"
                spellCheck={false}
                required
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
              />
            </div>
          </div>
          <div className="auth-field">
            <label htmlFor="reg-pass">{t('security.newPassword')}</label>
            <div className="auth-input-wrap auth-input-plain">
              <input
                id="reg-pass"
                type={showPass ? 'text' : 'password'}
                autoComplete="new-password"
                minLength={8}
                required
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
              />
              <button
                type="button"
                className="auth-eye-btn"
                aria-label={showPass ? t('auth.hidePassword') : t('auth.showPassword')}
                aria-pressed={showPass}
                onClick={() => setShowPass((v) => !v)}
              >
                {showPass ? <EyeOff size={16} aria-hidden="true" /> : <Eye size={16} aria-hidden="true" />}
              </button>
            </div>
          </div>
          <div className="auth-field">
            <label htmlFor="reg-confirm">{t('security.confirmPassword')}</label>
            <div className="auth-input-wrap auth-input-plain">
              <input
                id="reg-confirm"
                type={showPass ? 'text' : 'password'}
                autoComplete="new-password"
                minLength={8}
                required
                value={form.confirmPassword}
                onChange={(e) => setForm({ ...form, confirmPassword: e.target.value })}
              />
            </div>
          </div>
        </div>
        <button type="submit" className="auth-submit-btn" disabled={saving}>
          <span>{saving ? t('common.saving') : t('auth.createAccount')}</span>
          <ArrowRight size={17} aria-hidden="true" />
        </button>
        <p className="auth-footer-prompt">
          <span>{t('auth.haveAccount')}</span>{' '}
          <Link to="/login" className="auth-footer-link">
            {t('nav.signIn')}
          </Link>
        </p>
      </form>
    </AuthShell>
  );
};

export const ForgotPasswordPage: React.FC = () => {
  const { t } = useI18n();
  const [identifier, setIdentifier] = useState('');
  const [issuedToken, setIssuedToken] = useState<string | null>(null);
  const [token, setToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const requestReset = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setMessage(null);
    try {
      const res = await apiFetch<{ resetToken: string; expiresAt: string }>('/api/auth/password-reset/request', {
        method: 'POST',
        auth: false,
        body: { identifier },
      });
      setIssuedToken(res.resetToken);
      setToken(res.resetToken);
      setMessage(t('auth.resetTokenIssued'));
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  const confirmReset = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setMessage(null);
    try {
      await apiFetch('/api/auth/password-reset/confirm', {
        method: 'POST',
        auth: false,
        body: { token, newPassword, confirmPassword },
      });
      setMessage(t('auth.resetSuccess'));
      setNewPassword('');
      setConfirmPassword('');
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell>
      <div className="auth-heading">
        <h1>{t('auth.resetTitle')}</h1>
        <p>{t('auth.resetSubtitle')}</p>
      </div>
      {error && (
        <div className="auth-alert auth-alert-danger" role="alert">
          <AlertCircle size={17} aria-hidden="true" />
          <span>{error}</span>
        </div>
      )}
      {message && (
        <div className="auth-alert auth-alert-success" role="status">
          <CheckCircle2 size={17} aria-hidden="true" />
          <span>{message}</span>
        </div>
      )}
      {issuedToken && (
        <div className="alert alert-warn mono" style={{ wordBreak: 'break-all' }}>
          {issuedToken}
        </div>
      )}
      <div className="auth-form">
        <form onSubmit={requestReset} className="auth-form">
          <strong className="auth-step-title">{t('auth.resetStep1')}</strong>
          <div className="auth-field">
            <label htmlFor="reset-id">{t('auth.resetIdentifier')}</label>
            <div className="auth-input-wrap auth-input-plain">
              <input
                id="reset-id"
                autoComplete="username"
                spellCheck={false}
                required
                value={identifier}
                onChange={(e) => setIdentifier(e.target.value)}
              />
            </div>
          </div>
          <button type="submit" className="auth-provider-btn" style={{ inlineSize: '100%' }} disabled={busy}>
            {t('auth.resetRequestBtn')}
          </button>
        </form>

        <form onSubmit={confirmReset} className="auth-form auth-step-divider">
          <strong className="auth-step-title">{t('auth.resetStep2')}</strong>
          <div className="auth-field">
            <label htmlFor="reset-token">{t('auth.resetTokenLabel')}</label>
            <div className="auth-input-wrap auth-input-plain">
              <input
                id="reset-token"
                spellCheck={false}
                required
                value={token}
                onChange={(e) => setToken(e.target.value)}
              />
            </div>
          </div>
          <div className="form-grid">
            <div className="auth-field">
              <label htmlFor="reset-pass">{t('security.newPassword')}</label>
              <div className="auth-input-wrap auth-input-plain">
                <input
                  id="reset-pass"
                  type="password"
                  autoComplete="new-password"
                  minLength={8}
                  required
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                />
              </div>
            </div>
            <div className="auth-field">
              <label htmlFor="reset-confirm">{t('security.confirmPassword')}</label>
              <div className="auth-input-wrap auth-input-plain">
                <input
                  id="reset-confirm"
                  type="password"
                  autoComplete="new-password"
                  minLength={8}
                  required
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                />
              </div>
            </div>
          </div>
          <button type="submit" className="auth-submit-btn" disabled={busy}>
            <span>{t('auth.resetConfirmBtn')}</span>
            <ArrowRight size={17} aria-hidden="true" />
          </button>
        </form>

        <p className="auth-footer-prompt">
          <Link to="/login" className="auth-footer-link">
            {t('auth.backToSignIn')}
          </Link>
        </p>
      </div>
    </AuthShell>
  );
};
