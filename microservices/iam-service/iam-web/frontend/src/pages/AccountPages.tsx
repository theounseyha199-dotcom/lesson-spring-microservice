import React, { useEffect, useMemo, useState } from 'react';
import { type ColumnDef } from '@tanstack/react-table';
import {
  CheckCircle2,
  Copy,
  ExternalLink,
  KeyRound,
  LogOut,
  RefreshCw,
  Save,
  ShieldAlert,
  Trash2,
  Unlink,
} from 'lucide-react';
import { toast } from 'sonner';
import { ConfirmDialog } from '@/components/dashboard/ConfirmDialog';
import { DataTable } from '@/components/dashboard/DataTable';
import { PageHeader } from '@/components/dashboard/PageHeader';
import { ProviderIcon } from '@/components/dashboard/ProviderIcon';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Separator } from '@/components/ui/separator';
import { Textarea } from '@/components/ui/textarea';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/I18nContext';
import { apiFetch } from '@/lib/api';
import { IAM_ISSUER, type WebSessionInfo, fetchWebSession } from '@/lib/auth';
import { formatDateTime, getInitials } from '@/lib/utils';
import type { ActivityRecord, DeactivationRequest, LinkedIdentity, PageResult, SessionInfo } from '@/types';

/* 1. Profile (+5 pts) */
export const ProfilePage: React.FC = () => {
  const { user, refreshProfile } = useAuth();
  const { t, setLang } = useI18n();
  const [form, setForm] = useState({
    email: '',
    givenName: '',
    familyName: '',
    middleName: '',
    nickname: '',
    phoneNumber: '',
    pictureUrl: '',
    gender: '',
    birthdate: '',
    zoneinfo: '',
    websiteUrl: '',
    locale: 'en',
  });
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!user) return;
    setForm({
      email: user.email || '',
      givenName: user.givenName || '',
      familyName: user.familyName || '',
      middleName: user.middleName || '',
      nickname: user.nickname || '',
      phoneNumber: user.phoneNumber || '',
      pictureUrl: user.pictureUrl || '',
      gender: user.gender || '',
      birthdate: user.birthdate || '',
      zoneinfo: user.zoneinfo || '',
      websiteUrl: user.websiteUrl || '',
      locale: user.locale || 'en',
    });
  }, [user]);

  const onSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await apiFetch('/api/me', {
        method: 'PATCH',
        body: {
          email: form.email,
          givenName: form.givenName,
          familyName: form.familyName,
          middleName: form.middleName || null,
          nickname: form.nickname || null,
          phoneNumber: form.phoneNumber || null,
          pictureUrl: form.pictureUrl || null,
          gender: form.gender || null,
          birthdate: form.birthdate || null,
          zoneinfo: form.zoneinfo || null,
          websiteUrl: form.websiteUrl || null,
          locale: form.locale === 'km' ? 'km' : 'en',
        },
      });
      if (form.locale === 'en' || form.locale === 'km') setLang(form.locale);
      await refreshProfile();
      toast.success(t('common.saved'));
    } catch (err) {
      toast.error((err as Error).message);
    } finally {
      setSaving(false);
    }
  };

  if (!user) return null;
  const initials = getInitials(user.givenName, user.familyName, user.username);

  return (
    <div className="space-y-6">
      <PageHeader title={t('profile.title')} description={t('profile.subtitle')} />

      <Card>
        <CardHeader className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <Avatar className="size-16 border-2 border-primary/20">
              {form.pictureUrl && <AvatarImage src={form.pictureUrl} alt={user.name} />}
              <AvatarFallback className="text-lg font-bold">{initials}</AvatarFallback>
            </Avatar>
            <div className="space-y-1">
              <CardTitle className="text-lg">{user.name || user.username}</CardTitle>
              <div className="flex flex-wrap items-center gap-1.5">
                <span className="text-xs font-medium text-muted-foreground">@{user.username}</span>
                <Badge variant={user.emailVerified ? 'success' : 'warning'}>
                  {user.emailVerified ? t('profile.verified') : t('profile.unverified')}
                </Badge>
                {user.roles.map((r) => (
                  <Badge key={r.uuid} variant="default">
                    {r.name}
                  </Badge>
                ))}
              </div>
            </div>
          </div>
        </CardHeader>

        <Separator />

        <CardContent className="pt-6">
          <form onSubmit={onSave} className="space-y-6">
            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="p-username">{t('profile.username')}</Label>
                <Input id="p-username" name="username" value={user.username} disabled />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-email">{t('profile.email')}</Label>
                <Input
                  id="p-email"
                  name="email"
                  type="email"
                  autoComplete="email"
                  required
                  value={form.email}
                  onChange={(e) => setForm({ ...form, email: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-given">{t('profile.givenName')}</Label>
                <Input
                  id="p-given"
                  name="givenName"
                  autoComplete="given-name"
                  required
                  value={form.givenName}
                  onChange={(e) => setForm({ ...form, givenName: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-family">{t('profile.familyName')}</Label>
                <Input
                  id="p-family"
                  name="familyName"
                  autoComplete="family-name"
                  required
                  value={form.familyName}
                  onChange={(e) => setForm({ ...form, familyName: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-middle">{t('profile.middleName')}</Label>
                <Input
                  id="p-middle"
                  name="middleName"
                  autoComplete="additional-name"
                  value={form.middleName}
                  onChange={(e) => setForm({ ...form, middleName: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-nick">{t('profile.nickname')}</Label>
                <Input
                  id="p-nick"
                  name="nickname"
                  autoComplete="nickname"
                  value={form.nickname}
                  onChange={(e) => setForm({ ...form, nickname: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-phone">{t('profile.phoneNumber')}</Label>
                <Input
                  id="p-phone"
                  name="phoneNumber"
                  type="tel"
                  autoComplete="tel"
                  placeholder="+85512345678"
                  value={form.phoneNumber}
                  onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-pic">{t('profile.pictureUrl')}</Label>
                <Input
                  id="p-pic"
                  name="pictureUrl"
                  type="url"
                  placeholder="https://..."
                  value={form.pictureUrl}
                  onChange={(e) => setForm({ ...form, pictureUrl: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-gender">{t('profile.gender')}</Label>
                <Select
                  value={form.gender || 'none'}
                  onValueChange={(v) => setForm({ ...form, gender: v === 'none' ? '' : v })}
                >
                  <SelectTrigger id="p-gender">
                    <SelectValue placeholder="—" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="none">—</SelectItem>
                    <SelectItem value="male">Male</SelectItem>
                    <SelectItem value="female">Female</SelectItem>
                    <SelectItem value="other">Other</SelectItem>
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-birth">{t('profile.birthdate')}</Label>
                <Input
                  id="p-birth"
                  name="birthdate"
                  type="date"
                  autoComplete="bday"
                  value={form.birthdate}
                  onChange={(e) => setForm({ ...form, birthdate: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-zone">{t('profile.zoneinfo')}</Label>
                <Input
                  id="p-zone"
                  name="zoneinfo"
                  placeholder="Asia/Phnom_Penh"
                  value={form.zoneinfo}
                  onChange={(e) => setForm({ ...form, zoneinfo: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="p-locale">{t('profile.locale')}</Label>
                <Select value={form.locale} onValueChange={(v) => setForm({ ...form, locale: v })}>
                  <SelectTrigger id="p-locale">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="en">English</SelectItem>
                    <SelectItem value="km">ខ្មែរ</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>

            <div className="flex justify-end border-t border-border pt-4">
              <Button type="submit" disabled={saving}>
                <Save className="size-4" />
                {saving ? t('common.saving') : t('common.save')}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
    </div>
  );
};

/* 2. Security & Password (+5 pts) */
export const SecurityPage: React.FC = () => {
  const { user } = useAuth();
  const { t } = useI18n();
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [resetToken, setResetToken] = useState<string | null>(null);
  const [resetForm, setResetForm] = useState({ token: '', newPassword: '', confirmPassword: '' });
  const [busy, setBusy] = useState(false);

  const changePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    try {
      await apiFetch('/api/me/password', { method: 'PUT', body: form });
      setForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      toast.success(t('security.updated'));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setBusy(false);
    }
  };

  const generateReset = async () => {
    if (!user) return;
    setBusy(true);
    try {
      const res = await apiFetch<{ resetToken: string }>('/api/auth/password-reset/request', {
        method: 'POST',
        auth: false,
        body: { identifier: user.username },
      });
      setResetToken(res.resetToken);
      setResetForm((f) => ({ ...f, token: res.resetToken }));
      toast.success(t('auth.resetTokenIssued'));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setBusy(false);
    }
  };

  const confirmReset = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    try {
      await apiFetch('/api/auth/password-reset/confirm', { method: 'POST', auth: false, body: resetForm });
      setResetForm({ token: '', newPassword: '', confirmPassword: '' });
      setResetToken(null);
      toast.success(t('auth.resetSuccess'));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader title={t('security.title')} description={t('security.subtitle')} />

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <KeyRound className="size-4 text-primary" />
              {t('security.updateBtn')}
            </CardTitle>
            <CardDescription>{t('security.subtitle')}</CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={changePassword} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="sec-cur">{t('security.currentPassword')}</Label>
                <Input
                  id="sec-cur"
                  type="password"
                  autoComplete="current-password"
                  required
                  value={form.currentPassword}
                  onChange={(e) => setForm({ ...form, currentPassword: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="sec-new">{t('security.newPassword')}</Label>
                <Input
                  id="sec-new"
                  type="password"
                  autoComplete="new-password"
                  minLength={8}
                  required
                  value={form.newPassword}
                  onChange={(e) => setForm({ ...form, newPassword: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="sec-conf">{t('security.confirmPassword')}</Label>
                <Input
                  id="sec-conf"
                  type="password"
                  autoComplete="new-password"
                  minLength={8}
                  required
                  value={form.confirmPassword}
                  onChange={(e) => setForm({ ...form, confirmPassword: e.target.value })}
                />
              </div>
              <Button type="submit" disabled={busy} className="w-full sm:w-auto">
                {t('security.updateBtn')}
              </Button>
            </form>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>{t('auth.resetTitle')}</CardTitle>
            <CardDescription>{t('security.resetHint')}</CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <Button type="button" variant="outline" onClick={() => void generateReset()} disabled={busy}>
              {t('auth.resetRequestBtn')}
            </Button>

            {resetToken && (
              <Alert variant="warning">
                <KeyRound className="size-4" />
                <AlertTitle>{t('auth.resetTokenLabel')}</AlertTitle>
                <AlertDescription className="mt-1 flex items-center justify-between gap-2">
                  <code className="break-all font-mono text-xs">{resetToken}</code>
                  <Button
                    type="button"
                    variant="outline"
                    size="icon-sm"
                    onClick={() => {
                      void navigator.clipboard.writeText(resetToken);
                      toast.success(t('common.copy'));
                    }}
                    aria-label={t('common.copy')}
                  >
                    <Copy className="size-3.5" />
                  </Button>
                </AlertDescription>
              </Alert>
            )}

            <Separator />

            <form onSubmit={confirmReset} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="sec-rtok">{t('auth.resetTokenLabel')}</Label>
                <Input
                  id="sec-rtok"
                  required
                  value={resetForm.token}
                  onChange={(e) => setResetForm({ ...resetForm, token: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="sec-rnew">{t('security.newPassword')}</Label>
                <Input
                  id="sec-rnew"
                  type="password"
                  autoComplete="new-password"
                  minLength={8}
                  required
                  value={resetForm.newPassword}
                  onChange={(e) => setResetForm({ ...resetForm, newPassword: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="sec-rconf">{t('security.confirmPassword')}</Label>
                <Input
                  id="sec-rconf"
                  type="password"
                  autoComplete="new-password"
                  minLength={8}
                  required
                  value={resetForm.confirmPassword}
                  onChange={(e) => setResetForm({ ...resetForm, confirmPassword: e.target.value })}
                />
              </div>
              <Button type="submit" disabled={busy} className="w-full sm:w-auto">
                {t('auth.resetConfirmBtn')}
              </Button>
            </form>
          </CardContent>
        </Card>
      </div>
    </div>
  );
};

/* 3. Linked Accounts (+5 pts) */
const PROVIDERS = ['GOOGLE', 'GITHUB', 'FACEBOOK', 'TELEGRAM'] as const;

export const LinkedAccountsPage: React.FC = () => {
  const { t } = useI18n();
  const [items, setItems] = useState<LinkedIdentity[]>([]);
  const [session, setSession] = useState<WebSessionInfo | null>(null);

  const load = async () => {
    try {
      const [identities, webSession] = await Promise.all([
        apiFetch<LinkedIdentity[]>('/api/me/identities'),
        fetchWebSession(),
      ]);
      setItems(identities);
      setSession(webSession);
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.has('linked')) toast.success(t('linked.connected'));
    if (params.has('error')) toast.error('Could not link provider account.');
    void load();
  }, [t]);

  const unlink = async (uuid: string) => {
    try {
      await apiFetch(`/api/me/identities/${uuid}`, { method: 'DELETE' });
      toast.success(t('linked.unlinked'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader title={t('linked.title')} description={t('linked.subtitle')} />

      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
        {PROVIDERS.map((provider) => {
          const linked = items.find((i) => i.provider.toUpperCase() === provider);
          const label = provider.charAt(0) + provider.slice(1).toLowerCase();
          return (
            <Card key={provider} className="transition-shadow hover:shadow-md">
              <CardContent className="flex flex-col justify-between gap-4 p-5">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3 min-w-0">
                    <div className="flex size-10 shrink-0 items-center justify-center rounded-xl border border-border bg-muted/50">
                      <ProviderIcon provider={provider} size={20} />
                    </div>
                    <div className="min-w-0">
                      <h2 className="text-sm font-semibold text-foreground">{label}</h2>
                      <p className="truncate text-xs text-muted-foreground">
                        {linked
                          ? `${linked.email || linked.displayName || label} · ${formatDateTime(linked.linkedAt)}`
                          : t('linked.notConnected')}
                      </p>
                    </div>
                  </div>
                  <Badge variant={linked ? 'success' : 'secondary'}>
                    {linked ? t('linked.connected') : t('linked.notConnected')}
                  </Badge>
                </div>

                <div className="flex items-center justify-end border-t border-border/70 pt-3">
                  {linked ? (
                    <ConfirmDialog
                      trigger={
                        <Button type="button" variant="destructive-outline" size="sm">
                          <Unlink className="size-3.5" />
                          {t('linked.unlink')}
                        </Button>
                      }
                      title={`${t('linked.unlink')} ${label}`}
                      description={t('common.confirmDelete')}
                      confirmLabel={t('linked.unlink')}
                      cancelLabel={t('common.cancel')}
                      onConfirm={() => unlink(linked.uuid)}
                    />
                  ) : (
                    <form method="post" action={`${IAM_ISSUER}/profile/accounts/link/${provider.toLowerCase()}`}>
                      {session?.csrfToken && (
                        <input type="hidden" name={session.csrfParameterName} value={session.csrfToken} />
                      )}
                      <Button type="submit" variant="outline" size="sm">
                        <ExternalLink className="size-3.5" />
                        {t('linked.connect')} {label}
                      </Button>
                    </form>
                  )}
                </div>
              </CardContent>
            </Card>
          );
        })}
      </div>
    </div>
  );
};

/* 4 & 5. Active Sessions & Session Management (+10 pts) */
export const SessionsPage: React.FC = () => {
  const { logout } = useAuth();
  const { t } = useI18n();
  const [sessions, setSessions] = useState<SessionInfo[]>([]);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      setSessions(await apiFetch<SessionInfo[]>('/api/me/sessions'));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const revokeOne = async (session: SessionInfo) => {
    try {
      await apiFetch(`/api/me/sessions/${session.id}`, { method: 'DELETE' });
      if (session.current) {
        logout();
        return;
      }
      toast.success(t('sessions.revokedOne'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const revokeAll = async () => {
    try {
      await apiFetch('/api/me/sessions', { method: 'DELETE' });
      toast.success(t('sessions.revokedAll'));
      logout();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const columns = useMemo<ColumnDef<SessionInfo, unknown>[]>(
    () => [
      {
        accessorKey: 'clientName',
        header: t('sessions.client'),
        cell: ({ row }) => (
          <div>
            <div className="font-medium text-foreground">{row.original.clientName}</div>
            <div className="mt-0.5 flex flex-wrap items-center gap-1.5">
              <span className="font-mono text-xs text-muted-foreground">{row.original.clientId}</span>
              {row.original.current && <Badge variant="default">{t('sessions.currentBadge')}</Badge>}
            </div>
          </div>
        ),
      },
      {
        accessorKey: 'device',
        header: t('sessions.device'),
        cell: ({ row }) => (
          <span className="block max-w-[240px] truncate text-xs text-muted-foreground" title={row.original.device}>
            {row.original.device}
          </span>
        ),
      },
      {
        accessorKey: 'ip',
        header: t('sessions.ipLocation'),
        cell: ({ row }) => (
          <div>
            <div className="font-mono text-xs">{row.original.ip}</div>
            <div className="text-xs text-muted-foreground">{row.original.location}</div>
          </div>
        ),
      },
      {
        accessorKey: 'lastActivityAt',
        header: t('sessions.lastActivity'),
        cell: ({ row }) => <span className="text-xs tabular-nums">{formatDateTime(row.original.lastActivityAt)}</span>,
      },
      {
        accessorKey: 'expiresAt',
        header: t('sessions.expiresAt'),
        cell: ({ row }) => <span className="text-xs tabular-nums">{formatDateTime(row.original.expiresAt)}</span>,
      },
      {
        id: 'actions',
        header: t('common.actions'),
        enableSorting: false,
        cell: ({ row }) => (
          <Button
            type="button"
            variant="destructive-outline"
            size="sm"
            onClick={() => void revokeOne(row.original)}
          >
            <Trash2 className="size-3.5" />
            {t('sessions.terminate')}
          </Button>
        ),
      },
    ],
    [t],
  );

  return (
    <div className="space-y-6">
      <PageHeader
        title={t('sessions.title')}
        description={t('sessions.subtitle')}
        actions={
          <>
            <Button type="button" variant="outline" size="sm" onClick={() => void load()}>
              <RefreshCw className="size-4" />
              {t('common.refresh')}
            </Button>
            <ConfirmDialog
              trigger={
                <Button type="button" variant="destructive" size="sm">
                  <LogOut className="size-4" />
                  {t('sessions.revokeAll')}
                </Button>
              }
              title={t('sessions.revokeAll')}
              description={t('sessions.subtitle')}
              confirmLabel={t('sessions.revokeAll')}
              cancelLabel={t('common.cancel')}
              onConfirm={revokeAll}
            />
          </>
        }
      />

      <Card>
        <CardContent className="p-4">
          <DataTable
            columns={columns}
            data={sessions}
            ariaLabel={t('sessions.title')}
            loading={loading}
            emptyText={t('common.empty')}
          />
        </CardContent>
      </Card>
    </div>
  );
};

/* 6. Login History (+5 pts) */
export const LoginHistoryPage: React.FC = () => {
  const { t } = useI18n();
  const [data, setData] = useState<PageResult<ActivityRecord> | null>(null);
  const [filter, setFilter] = useState<'all' | 'true' | 'false'>('all');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);

  const load = async (p = page, f = filter) => {
    setLoading(true);
    try {
      const query = new URLSearchParams({ page: String(p), size: '20' });
      if (f !== 'all') query.set('success', f);
      setData(await apiFetch<PageResult<ActivityRecord>>(`/api/me/login-history?${query}`));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, [page, filter]);

  const columns = useMemo<ColumnDef<ActivityRecord, unknown>[]>(
    () => [
      {
        accessorKey: 'occurredAt',
        header: t('history.time'),
        cell: ({ row }) => <span className="text-xs font-medium tabular-nums">{formatDateTime(row.original.occurredAt)}</span>,
      },
      {
        accessorKey: 'event',
        header: t('history.event'),
        cell: ({ row }) => <Badge variant="outline" className="font-mono text-[11px]">{row.original.event}</Badge>,
      },
      {
        accessorKey: 'success',
        header: t('history.result'),
        cell: ({ row }) => (
          <Badge variant={row.original.success ? 'success' : 'destructive'}>
            {row.original.success ? t('common.success') : t('common.failed')}
          </Badge>
        ),
      },
      {
        accessorKey: 'ip',
        header: t('history.ip'),
        cell: ({ row }) => <span className="font-mono text-xs">{row.original.ip || '—'}</span>,
      },
      {
        accessorKey: 'device',
        header: t('history.device'),
        cell: ({ row }) => (
          <span className="block max-w-[280px] truncate text-xs text-muted-foreground" title={row.original.device || ''}>
            {row.original.device || '—'}
          </span>
        ),
      },
    ],
    [t],
  );

  return (
    <div className="space-y-6">
      <PageHeader
        title={t('history.title')}
        description={t('history.subtitle')}
        actions={
          <>
            <Select
              value={filter}
              onValueChange={(v) => {
                setPage(0);
                setFilter(v as 'all' | 'true' | 'false');
              }}
            >
              <SelectTrigger className="h-8 w-36">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="all">{t('common.all')}</SelectItem>
                <SelectItem value="true">{t('common.success')}</SelectItem>
                <SelectItem value="false">{t('common.failed')}</SelectItem>
              </SelectContent>
            </Select>
            <Button type="button" variant="outline" size="sm" onClick={() => void load()}>
              <RefreshCw className="size-4" />
              {t('common.refresh')}
            </Button>
          </>
        }
      />

      <Card>
        <CardContent className="p-4">
          <DataTable
            columns={columns}
            data={data?.content ?? []}
            ariaLabel={t('history.title')}
            loading={loading}
            emptyText={t('common.empty')}
            pagination={
              data
                ? {
                    page,
                    totalPages: data.page.totalPages,
                    onPageChange: setPage,
                    prevLabel: t('common.previous'),
                    nextLabel: t('common.next'),
                  }
                : undefined
            }
          />
        </CardContent>
      </Card>
    </div>
  );
};

/* 7. Account Activity (+5 pts) */
export const AccountActivityPage: React.FC = () => {
  const { t } = useI18n();
  const [data, setData] = useState<PageResult<ActivityRecord> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      setData(await apiFetch<PageResult<ActivityRecord>>(`/api/me/activity?page=${page}&size=20`));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, [page]);

  const columns = useMemo<ColumnDef<ActivityRecord, unknown>[]>(
    () => [
      {
        accessorKey: 'occurredAt',
        header: t('history.time'),
        cell: ({ row }) => <span className="text-xs font-medium tabular-nums">{formatDateTime(row.original.occurredAt)}</span>,
      },
      {
        accessorKey: 'event',
        header: t('history.event'),
        cell: ({ row }) => <Badge variant="outline" className="font-mono text-[11px]">{row.original.event}</Badge>,
      },
      {
        accessorKey: 'target',
        header: t('activity.target'),
        cell: ({ row }) => <span className="font-mono text-xs text-muted-foreground">{row.original.target || '—'}</span>,
      },
      {
        accessorKey: 'ip',
        header: t('history.ip'),
        cell: ({ row }) => <span className="font-mono text-xs">{row.original.ip || '—'}</span>,
      },
      {
        accessorKey: 'success',
        header: t('history.result'),
        cell: ({ row }) => (
          <Badge variant={row.original.success ? 'success' : 'destructive'}>
            {row.original.success ? t('common.success') : t('common.failed')}
          </Badge>
        ),
      },
    ],
    [t],
  );

  return (
    <div className="space-y-6">
      <PageHeader
        title={t('activity.title')}
        description={t('activity.subtitle')}
        actions={
          <Button type="button" variant="outline" size="sm" onClick={() => void load()}>
            <RefreshCw className="size-4" />
            {t('common.refresh')}
          </Button>
        }
      />

      <Card>
        <CardContent className="p-4">
          <DataTable
            columns={columns}
            data={data?.content ?? []}
            ariaLabel={t('activity.title')}
            loading={loading}
            emptyText={t('common.empty')}
            pagination={
              data
                ? {
                    page,
                    totalPages: data.page.totalPages,
                    onPageChange: setPage,
                    prevLabel: t('common.previous'),
                    nextLabel: t('common.next'),
                  }
                : undefined
            }
          />
        </CardContent>
      </Card>
    </div>
  );
};

/* 8. Account Deactivation (+5 pts) */
export const DeactivationPage: React.FC = () => {
  const { t } = useI18n();
  const [req, setReq] = useState<DeactivationRequest | null>(null);
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);

  const load = async () => {
    try {
      const res = await apiFetch<DeactivationRequest | undefined>('/api/me/deactivation-request');
      setReq(res ?? null);
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    try {
      const created = await apiFetch<DeactivationRequest>('/api/me/deactivation-request', {
        method: 'POST',
        body: { reason },
      });
      setReq(created);
      setReason('');
      toast.success(t('deactivation.submitted'));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setBusy(false);
    }
  };

  const cancel = async () => {
    setBusy(true);
    try {
      await apiFetch('/api/me/deactivation-request', { method: 'DELETE' });
      setReq(null);
      toast.success(t('deactivation.cancelled'));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader title={t('deactivation.title')} description={t('deactivation.subtitle')} />

      {req && (
        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0">
            <CardTitle className="flex items-center gap-2">
              {req.status === 'PENDING' ? (
                <ShieldAlert className="size-4 text-amber-600" />
              ) : (
                <CheckCircle2 className="size-4 text-primary" />
              )}
              {t('deactivation.status')}
            </CardTitle>
            <Badge
              variant={
                req.status === 'PENDING' ? 'warning' : req.status === 'APPROVED' ? 'destructive' : 'default'
              }
            >
              {req.status}
            </Badge>
          </CardHeader>
          <CardContent className="space-y-3">
            <p className="text-sm text-foreground">{req.reason}</p>
            <p className="text-xs text-muted-foreground">
              {formatDateTime(req.requestedAt)} {req.reviewNote ? `· ${req.reviewNote}` : ''}
            </p>
            {req.status === 'PENDING' && (
              <Button type="button" variant="outline" size="sm" onClick={() => void cancel()} disabled={busy}>
                {t('deactivation.cancelRequest')}
              </Button>
            )}
          </CardContent>
        </Card>
      )}

      {(!req || req.status === 'REJECTED') && (
        <Card className="border-red-200/80">
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-destructive">
              <ShieldAlert className="size-4" />
              {t('deactivation.title')}
            </CardTitle>
            <CardDescription>{t('deactivation.subtitle')}</CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={submit} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="deact-reason">{t('deactivation.reason')}</Label>
                <Textarea
                  id="deact-reason"
                  required
                  maxLength={500}
                  placeholder={t('deactivation.reasonPlaceholder')}
                  value={reason}
                  onChange={(e) => setReason(e.target.value)}
                />
              </div>
              <Button type="submit" variant="destructive" disabled={busy}>
                <ShieldAlert className="size-4" />
                {t('deactivation.submit')}
              </Button>
            </form>
          </CardContent>
        </Card>
      )}
    </div>
  );
};
