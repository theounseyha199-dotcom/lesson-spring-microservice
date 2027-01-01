import React, { useEffect, useMemo, useState } from 'react';
import { type ColumnDef } from '@tanstack/react-table';
import {
  KeyRound,
  Lock,
  LogOut,
  Plus,
  RefreshCw,
  Search,
  Settings2,
  Trash2,
  Unlock,
  UserCheck,
  UserX,
} from 'lucide-react';
import { toast } from 'sonner';
import { ConfirmDialog } from '@/components/dashboard/ConfirmDialog';
import { DataTable } from '@/components/dashboard/DataTable';
import { PageHeader } from '@/components/dashboard/PageHeader';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Separator } from '@/components/ui/separator';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useI18n } from '@/i18n/I18nContext';
import { apiFetch } from '@/lib/api';
import { formatDateTime } from '@/lib/utils';
import type {
  ActivityRecord,
  PageResult,
  PermissionItem,
  RoleSummary,
  SessionInfo,
  UserAuthorities,
  UserProfile,
  UserSummary,
} from '@/types';

type DetailTab = 'profile' | 'roles' | 'permissions' | 'sessions' | 'history';

export const AdminUsersPage: React.FC = () => {
  const { t } = useI18n();
  const [users, setUsers] = useState<PageResult<UserSummary> | null>(null);
  const [allRoles, setAllRoles] = useState<RoleSummary[]>([]);
  const [allPermissions, setAllPermissions] = useState<PermissionItem[]>([]);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);

  const [creating, setCreating] = useState(false);
  const [createForm, setCreateForm] = useState({
    username: '',
    email: '',
    password: '',
    givenName: '',
    familyName: '',
    phoneNumber: '',
    locale: 'en',
  });

  const [selected, setSelected] = useState<UserProfile | null>(null);
  const [tab, setTab] = useState<DetailTab>('profile');
  const [authorities, setAuthorities] = useState<UserAuthorities | null>(null);
  const [sessions, setSessions] = useState<SessionInfo[]>([]);
  const [history, setHistory] = useState<PageResult<ActivityRecord> | null>(null);

  const [editProfile, setEditProfile] = useState({
    email: '',
    givenName: '',
    familyName: '',
    phoneNumber: '',
    locale: 'en',
  });
  const [resetPass, setResetPass] = useState({ newPassword: '', confirmPassword: '' });
  const [rolePick, setRolePick] = useState('');
  const [permPick, setPermPick] = useState('');
  const [permEffect, setPermEffect] = useState<'GRANT' | 'DENY'>('GRANT');
  const [assignReason, setAssignReason] = useState('Assigned via IAM Console');

  const loadList = async (p = page, q = search) => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ page: String(p), size: '15' });
      if (q.trim()) qs.set('search', q.trim());
      const [u, r, pr] = await Promise.all([
        apiFetch<PageResult<UserSummary>>(`/api/users?${qs}`),
        apiFetch<PageResult<RoleSummary>>('/api/roles?page=0&size=100'),
        apiFetch<PageResult<PermissionItem>>('/api/permissions?page=0&size=100'),
      ]);
      setUsers(u);
      setAllRoles(r.content);
      setAllPermissions(pr.content);
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadList();
  }, [page]);

  const openUser = async (uuid: string, initialTab: DetailTab = 'profile') => {
    setTab(initialTab);
    try {
      const [detail, authz, sess, hist] = await Promise.all([
        apiFetch<UserProfile>(`/api/users/${uuid}`),
        apiFetch<UserAuthorities>(`/api/users/${uuid}/authorities`),
        apiFetch<SessionInfo[]>(`/api/users/${uuid}/sessions`),
        apiFetch<PageResult<ActivityRecord>>(`/api/users/${uuid}/login-history?page=0&size=25`),
      ]);
      setSelected(detail);
      setEditProfile({
        email: detail.email || '',
        givenName: detail.givenName || '',
        familyName: detail.familyName || '',
        phoneNumber: detail.phoneNumber || '',
        locale: detail.locale || 'en',
      });
      setAuthorities(authz);
      setSessions(sess);
      setHistory(hist);
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const refreshSelected = async () => {
    if (selected) await openUser(selected.uuid, tab);
    await loadList();
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiFetch('/api/users', {
        method: 'POST',
        body: { ...createForm, phoneNumber: createForm.phoneNumber || null },
      });
      setCreating(false);
      setCreateForm({
        username: '',
        email: '',
        password: '',
        givenName: '',
        familyName: '',
        phoneNumber: '',
        locale: 'en',
      });
      toast.success(t('common.saved'));
      await loadList();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const userAction = async (uuid: string, action: 'enable' | 'disable' | 'lock' | 'unlock') => {
    try {
      await apiFetch(`/api/users/${uuid}/${action}`, { method: 'POST' });
      toast.success(t('common.saved'));
      await refreshSelected();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const deleteUser = async (uuid: string) => {
    try {
      await apiFetch(`/api/users/${uuid}`, { method: 'DELETE' });
      setSelected(null);
      toast.success(t('common.saved'));
      await loadList();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const saveEditProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected) return;
    try {
      await apiFetch(`/api/users/${selected.uuid}`, {
        method: 'PATCH',
        body: {
          email: editProfile.email,
          givenName: editProfile.givenName,
          familyName: editProfile.familyName,
          phoneNumber: editProfile.phoneNumber || null,
          locale: editProfile.locale,
        },
      });
      toast.success(t('common.saved'));
      await refreshSelected();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const submitResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected) return;
    try {
      await apiFetch(`/api/users/${selected.uuid}/password`, { method: 'PUT', body: resetPass });
      setResetPass({ newPassword: '', confirmPassword: '' });
      toast.success(t('common.saved'));
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const assignRole = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected || !rolePick) return;
    try {
      await apiFetch(`/api/users/${selected.uuid}/roles`, {
        method: 'POST',
        body: { roleUuids: [rolePick], reason: assignReason },
      });
      setRolePick('');
      toast.success(t('common.saved'));
      await refreshSelected();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const revokeRole = async (roleUuid: string) => {
    if (!selected) return;
    try {
      await apiFetch(`/api/users/${selected.uuid}/roles/${roleUuid}`, {
        method: 'DELETE',
        body: { reason: 'Revoked via IAM Console' },
      });
      toast.success(t('common.saved'));
      await refreshSelected();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const grantPerm = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected || !permPick) return;
    try {
      await apiFetch(`/api/users/${selected.uuid}/permissions`, {
        method: 'POST',
        body: { permissionUuids: [permPick], effect: permEffect, reason: assignReason },
      });
      setPermPick('');
      toast.success(t('common.saved'));
      await refreshSelected();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const revokePerm = async (permName: string) => {
    if (!selected) return;
    const match = allPermissions.find((p) => p.name === permName);
    if (!match) return;
    try {
      await apiFetch(`/api/users/${selected.uuid}/permissions/${match.uuid}`, {
        method: 'DELETE',
        body: { reason: 'Revoked via IAM Console' },
      });
      toast.success(t('common.saved'));
      await refreshSelected();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const terminateSession = async (sessionId: string) => {
    if (!selected) return;
    try {
      await apiFetch(`/api/users/${selected.uuid}/sessions/${sessionId}`, { method: 'DELETE' });
      toast.success(t('sessions.revokedOne'));
      await refreshSelected();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const terminateAllSessions = async () => {
    if (!selected) return;
    try {
      await apiFetch(`/api/users/${selected.uuid}/sessions`, { method: 'DELETE' });
      toast.success(t('sessions.revokedAll'));
      await refreshSelected();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const userColumns = useMemo<ColumnDef<UserSummary, unknown>[]>(
    () => [
      {
        accessorKey: 'username',
        header: t('profile.username'),
        cell: ({ row }) => <span className="font-semibold text-foreground">{row.original.username}</span>,
      },
      { accessorKey: 'name', header: t('profile.givenName') },
      {
        accessorKey: 'email',
        header: t('profile.email'),
        cell: ({ row }) => <span className="text-muted-foreground">{row.original.email}</span>,
      },
      {
        accessorKey: 'enabled',
        header: t('common.status'),
        cell: ({ row }) => (
          <Badge variant={row.original.enabled ? 'success' : 'destructive'}>
            {row.original.enabled ? t('common.active') : t('common.disabled')}
          </Badge>
        ),
      },
      {
        id: 'actions',
        header: t('common.actions'),
        enableSorting: false,
        cell: ({ row }) => (
          <div className="flex flex-wrap items-center gap-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => void openUser(row.original.uuid, 'profile')}
            >
              <Settings2 className="size-3.5" />
              {t('admin.userDetails')}
            </Button>
            {row.original.enabled ? (
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => void userAction(row.original.uuid, 'disable')}
              >
                <UserX className="size-3.5" />
                {t('admin.disable')}
              </Button>
            ) : (
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => void userAction(row.original.uuid, 'enable')}
              >
                <UserCheck className="size-3.5" />
                {t('admin.enable')}
              </Button>
            )}
          </div>
        ),
      },
    ],
    [t],
  );

  const historyColumns = useMemo<ColumnDef<ActivityRecord, unknown>[]>(
    () => [
      {
        accessorKey: 'occurredAt',
        header: t('history.time'),
        cell: ({ row }) => <span className="text-xs tabular-nums">{formatDateTime(row.original.occurredAt)}</span>,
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
          <div className="flex flex-wrap items-center gap-1.5">
            <Badge variant={row.original.success ? 'success' : 'destructive'}>
              {row.original.success ? t('common.success') : t('common.failed')}
            </Badge>
            {row.original.suspicious && <Badge variant="warning">{t('common.suspicious')}</Badge>}
          </div>
        ),
      },
      {
        accessorKey: 'ip',
        header: t('history.ip'),
        cell: ({ row }) => <span className="font-mono text-xs">{row.original.ip || '—'}</span>,
      },
    ],
    [t],
  );

  return (
    <div className="space-y-6">
      <PageHeader
        title={t('admin.usersTitle')}
        description={t('admin.usersSubtitle')}
        actions={
          <>
            <Button type="button" variant="outline" size="sm" onClick={() => void loadList()}>
              <RefreshCw className="size-4" />
              {t('common.refresh')}
            </Button>
            <Button type="button" size="sm" onClick={() => setCreating(true)}>
              <Plus className="size-4" />
              {t('admin.createUser')}
            </Button>
          </>
        }
      />

      <Card>
        <CardContent className="space-y-4 p-5">
          <search>
            <form
              className="flex flex-col gap-2 sm:flex-row"
              onSubmit={(e) => {
                e.preventDefault();
                setPage(0);
                void loadList(0, search);
              }}
            >
              <div className="relative flex-1">
                <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
                <Input
                  type="search"
                  placeholder={t('common.search')}
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  className="pl-9"
                />
              </div>
              <Button type="submit" variant="outline">
                <Search className="size-4" />
                {t('common.search')}
              </Button>
            </form>
          </search>

          <DataTable
            columns={userColumns}
            data={users?.content ?? []}
            ariaLabel={t('admin.usersTitle')}
            loading={loading}
            emptyText={t('common.empty')}
            pagination={
              users
                ? {
                    page,
                    totalPages: users.page.totalPages,
                    onPageChange: setPage,
                    prevLabel: t('common.previous'),
                    nextLabel: t('common.next'),
                  }
                : undefined
            }
          />
        </CardContent>
      </Card>

      {/* Create User Dialog */}
      <Dialog open={creating} onOpenChange={setCreating}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{t('admin.createUser')}</DialogTitle>
            <DialogDescription>{t('admin.usersSubtitle')}</DialogDescription>
          </DialogHeader>
          <form onSubmit={handleCreate} className="space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="cu-username">{t('profile.username')}</Label>
                <Input
                  id="cu-username"
                  required
                  value={createForm.username}
                  onChange={(e) => setCreateForm({ ...createForm, username: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="cu-email">{t('profile.email')}</Label>
                <Input
                  id="cu-email"
                  type="email"
                  required
                  value={createForm.email}
                  onChange={(e) => setCreateForm({ ...createForm, email: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="cu-given">{t('profile.givenName')}</Label>
                <Input
                  id="cu-given"
                  required
                  value={createForm.givenName}
                  onChange={(e) => setCreateForm({ ...createForm, givenName: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="cu-family">{t('profile.familyName')}</Label>
                <Input
                  id="cu-family"
                  required
                  value={createForm.familyName}
                  onChange={(e) => setCreateForm({ ...createForm, familyName: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="cu-pass">{t('security.newPassword')}</Label>
                <Input
                  id="cu-pass"
                  type="password"
                  minLength={8}
                  required
                  value={createForm.password}
                  onChange={(e) => setCreateForm({ ...createForm, password: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="cu-phone">{t('profile.phoneNumber')}</Label>
                <Input
                  id="cu-phone"
                  placeholder="+85512345678"
                  value={createForm.phoneNumber}
                  onChange={(e) => setCreateForm({ ...createForm, phoneNumber: e.target.value })}
                />
              </div>
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setCreating(false)}>
                {t('common.cancel')}
              </Button>
              <Button type="submit">{t('common.create')}</Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Manage User Detail Dialog */}
      <Dialog open={!!selected} onOpenChange={(open) => !open && setSelected(null)}>
        <DialogContent className="max-w-3xl">
          {selected && (
            <>
              <DialogHeader>
                <DialogTitle>
                  {selected.name} <span className="font-normal text-muted-foreground">(@{selected.username})</span>
                </DialogTitle>
                <div className="flex flex-wrap items-center gap-1.5 pt-1">
                  <Badge variant={selected.enabled ? 'success' : 'destructive'}>
                    {selected.enabled ? t('common.enabled') : t('common.disabled')}
                  </Badge>
                  <Badge variant={selected.accountNonLocked ? 'success' : 'warning'}>
                    {selected.accountNonLocked ? t('common.unlocked') : t('common.locked')}
                  </Badge>
                </div>
              </DialogHeader>

              <Tabs value={tab} onValueChange={(v) => setTab(v as DetailTab)}>
                <TabsList>
                  {(['profile', 'roles', 'permissions', 'sessions', 'history'] as DetailTab[]).map((k) => (
                    <TabsTrigger key={k} value={k}>
                      {t(`admin.tab.${k === 'history' ? 'loginHistory' : k}`)}
                    </TabsTrigger>
                  ))}
                </TabsList>

                <TabsContent value="profile" className="space-y-5">
                  <div className="flex flex-wrap items-center gap-2">
                    {selected.enabled ? (
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        onClick={() => void userAction(selected.uuid, 'disable')}
                      >
                        <UserX className="size-3.5" />
                        {t('admin.disable')}
                      </Button>
                    ) : (
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        onClick={() => void userAction(selected.uuid, 'enable')}
                      >
                        <UserCheck className="size-3.5" />
                        {t('admin.enable')}
                      </Button>
                    )}
                    {selected.accountNonLocked ? (
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        onClick={() => void userAction(selected.uuid, 'lock')}
                      >
                        <Lock className="size-3.5" />
                        {t('admin.lock')}
                      </Button>
                    ) : (
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        onClick={() => void userAction(selected.uuid, 'unlock')}
                      >
                        <Unlock className="size-3.5" />
                        {t('admin.unlock')}
                      </Button>
                    )}
                    <ConfirmDialog
                      trigger={
                        <Button type="button" variant="destructive-outline" size="sm">
                          <Trash2 className="size-3.5" />
                          {t('common.delete')}
                        </Button>
                      }
                      title={`${t('common.delete')} @${selected.username}`}
                      description={t('common.confirmDelete')}
                      confirmLabel={t('common.delete')}
                      cancelLabel={t('common.cancel')}
                      onConfirm={() => deleteUser(selected.uuid)}
                    />
                  </div>

                  <form onSubmit={saveEditProfile} className="space-y-4">
                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                      <div className="space-y-1.5">
                        <Label>{t('profile.email')}</Label>
                        <Input
                          type="email"
                          required
                          value={editProfile.email}
                          onChange={(e) => setEditProfile({ ...editProfile, email: e.target.value })}
                        />
                      </div>
                      <div className="space-y-1.5">
                        <Label>{t('profile.phoneNumber')}</Label>
                        <Input
                          value={editProfile.phoneNumber}
                          onChange={(e) => setEditProfile({ ...editProfile, phoneNumber: e.target.value })}
                        />
                      </div>
                      <div className="space-y-1.5">
                        <Label>{t('profile.givenName')}</Label>
                        <Input
                          required
                          value={editProfile.givenName}
                          onChange={(e) => setEditProfile({ ...editProfile, givenName: e.target.value })}
                        />
                      </div>
                      <div className="space-y-1.5">
                        <Label>{t('profile.familyName')}</Label>
                        <Input
                          required
                          value={editProfile.familyName}
                          onChange={(e) => setEditProfile({ ...editProfile, familyName: e.target.value })}
                        />
                      </div>
                    </div>
                    <Button type="submit" size="sm">
                      {t('common.save')}
                    </Button>
                  </form>

                  <Separator />

                  <form onSubmit={submitResetPassword} className="space-y-3">
                    <div className="flex items-center gap-2 text-sm font-semibold">
                      <KeyRound className="size-4 text-primary" />
                      {t('admin.resetPassword')}
                    </div>
                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                      <div className="space-y-1.5">
                        <Label>{t('security.newPassword')}</Label>
                        <Input
                          type="password"
                          minLength={8}
                          required
                          value={resetPass.newPassword}
                          onChange={(e) => setResetPass({ ...resetPass, newPassword: e.target.value })}
                        />
                      </div>
                      <div className="space-y-1.5">
                        <Label>{t('security.confirmPassword')}</Label>
                        <Input
                          type="password"
                          minLength={8}
                          required
                          value={resetPass.confirmPassword}
                          onChange={(e) => setResetPass({ ...resetPass, confirmPassword: e.target.value })}
                        />
                      </div>
                    </div>
                    <Button type="submit" variant="outline" size="sm">
                      {t('admin.resetPassword')}
                    </Button>
                  </form>
                </TabsContent>

                <TabsContent value="roles" className="space-y-4">
                  {authorities && (
                    <>
                      <form onSubmit={assignRole} className="flex flex-col gap-2 sm:flex-row">
                        <div className="flex-1">
                          <Select value={rolePick} onValueChange={setRolePick}>
                            <SelectTrigger>
                              <SelectValue placeholder={`— ${t('admin.assignRole')} —`} />
                            </SelectTrigger>
                            <SelectContent>
                              {allRoles.map((r) => (
                                <SelectItem key={r.uuid} value={r.uuid}>
                                  {r.name}
                                </SelectItem>
                              ))}
                            </SelectContent>
                          </Select>
                        </div>
                        <Input
                          className="sm:w-48"
                          value={assignReason}
                          onChange={(e) => setAssignReason(e.target.value)}
                          placeholder={t('admin.reason')}
                        />
                        <Button type="submit" disabled={!rolePick}>
                          {t('admin.assignRole')}
                        </Button>
                      </form>

                      <div className="space-y-2">
                        {authorities.roles.map((r) => (
                          <div
                            key={r.uuid}
                            className="flex items-center justify-between rounded-lg border border-border px-3.5 py-2.5"
                          >
                            <span className="text-sm font-semibold">{r.name}</span>
                            <Button
                              type="button"
                              variant="destructive-outline"
                              size="sm"
                              onClick={() => void revokeRole(r.uuid)}
                            >
                              {t('admin.revoke')}
                            </Button>
                          </div>
                        ))}
                      </div>
                    </>
                  )}
                </TabsContent>

                <TabsContent value="permissions" className="space-y-4">
                  {authorities && (
                    <>
                      <form onSubmit={grantPerm} className="flex flex-col gap-2 sm:flex-row">
                        <div className="flex-1">
                          <Select value={permPick} onValueChange={setPermPick}>
                            <SelectTrigger>
                              <SelectValue placeholder={`— ${t('admin.grantPermission')} —`} />
                            </SelectTrigger>
                            <SelectContent>
                              {allPermissions.map((p) => (
                                <SelectItem key={p.uuid} value={p.uuid}>
                                  {p.name}
                                </SelectItem>
                              ))}
                            </SelectContent>
                          </Select>
                        </div>
                        <Select value={permEffect} onValueChange={(v) => setPermEffect(v as 'GRANT' | 'DENY')}>
                          <SelectTrigger className="sm:w-28">
                            <SelectValue />
                          </SelectTrigger>
                          <SelectContent>
                            <SelectItem value="GRANT">GRANT</SelectItem>
                            <SelectItem value="DENY">DENY</SelectItem>
                          </SelectContent>
                        </Select>
                        <Button type="submit" disabled={!permPick}>
                          {t('admin.grantPermission')}
                        </Button>
                      </form>

                      <div className="space-y-2">
                        {authorities.directPermissions.length === 0 ? (
                          <p className="py-6 text-center text-sm text-muted-foreground">{t('common.empty')}</p>
                        ) : (
                          authorities.directPermissions.map((dp) => (
                            <div
                              key={dp.name}
                              className="flex items-center justify-between rounded-lg border border-border px-3.5 py-2.5"
                            >
                              <div className="flex items-center gap-2">
                                <span className="font-mono text-xs">{dp.name}</span>
                                <Badge variant={dp.effect === 'GRANT' ? 'success' : 'destructive'}>{dp.effect}</Badge>
                              </div>
                              <Button
                                type="button"
                                variant="destructive-outline"
                                size="sm"
                                onClick={() => void revokePerm(dp.name)}
                              >
                                {t('admin.revoke')}
                              </Button>
                            </div>
                          ))
                        )}
                      </div>
                    </>
                  )}
                </TabsContent>

                <TabsContent value="sessions" className="space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-medium text-muted-foreground">{sessions.length} active</span>
                    {sessions.length > 0 && (
                      <ConfirmDialog
                        trigger={
                          <Button type="button" variant="destructive" size="sm">
                            <LogOut className="size-3.5" />
                            {t('sessions.revokeAll')}
                          </Button>
                        }
                        title={t('sessions.revokeAll')}
                        description={t('common.confirmDelete')}
                        confirmLabel={t('sessions.revokeAll')}
                        cancelLabel={t('common.cancel')}
                        onConfirm={terminateAllSessions}
                      />
                    )}
                  </div>
                  {sessions.length === 0 ? (
                    <p className="py-6 text-center text-sm text-muted-foreground">{t('common.empty')}</p>
                  ) : (
                    sessions.map((s) => (
                      <div
                        key={s.id}
                        className="flex items-center justify-between gap-3 rounded-lg border border-border px-3.5 py-3"
                      >
                        <div className="min-w-0">
                          <div className="text-sm font-semibold">
                            {s.clientName} <span className="font-mono text-xs text-muted-foreground">({s.ip})</span>
                          </div>
                          <div className="truncate text-xs text-muted-foreground">
                            {s.device} · {formatDateTime(s.lastActivityAt)}
                          </div>
                        </div>
                        <Button
                          type="button"
                          variant="destructive-outline"
                          size="sm"
                          onClick={() => void terminateSession(s.id)}
                        >
                          {t('sessions.terminate')}
                        </Button>
                      </div>
                    ))
                  )}
                </TabsContent>

                <TabsContent value="history">
                  <DataTable
                    columns={historyColumns}
                    data={history?.content ?? []}
                    ariaLabel={t('admin.tab.loginHistory')}
                    emptyText={t('common.empty')}
                    maxHeightClassName="max-h-[340px]"
                  />
                </TabsContent>
              </Tabs>
            </>
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
};
