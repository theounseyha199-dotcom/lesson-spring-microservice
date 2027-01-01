import React, { useEffect, useMemo, useState } from 'react';
import { type ColumnDef } from '@tanstack/react-table';
import { Copy, KeyRound, Plus, RefreshCw, Settings2, Trash2, X } from 'lucide-react';
import { toast } from 'sonner';
import { ConfirmDialog } from '@/components/dashboard/ConfirmDialog';
import { DataTable } from '@/components/dashboard/DataTable';
import { PageHeader } from '@/components/dashboard/PageHeader';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Checkbox } from '@/components/ui/checkbox';
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';
import { Textarea } from '@/components/ui/textarea';
import { useI18n } from '@/i18n/I18nContext';
import { apiFetch } from '@/lib/api';
import type { OAuthClient, OAuthClientCreated } from '@/types';

const ALL_GRANTS = ['authorization_code', 'refresh_token', 'client_credentials'];

export const AdminClientsPage: React.FC = () => {
  const { t } = useI18n();
  const [clients, setClients] = useState<OAuthClient[]>([]);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [revealedSecret, setRevealedSecret] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const [form, setForm] = useState({
    clientId: '',
    clientName: '',
    confidential: false,
    grantTypes: ['authorization_code', 'refresh_token'],
    redirectUris: 'http://localhost:3000/auth/callback',
    postLogoutRedirectUris: 'http://localhost:3000/',
    scopes: 'openid profile email',
    requireProofKey: true,
    requireAuthorizationConsent: false,
    accessTokenMinutes: 30,
    refreshTokenMinutes: 1440,
  });

  const load = async () => {
    setLoading(true);
    try {
      setClients(await apiFetch<OAuthClient[]>('/api/clients'));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const openCreate = () => {
    setEditingId(null);
    setForm({
      clientId: '',
      clientName: '',
      confidential: false,
      grantTypes: ['authorization_code', 'refresh_token'],
      redirectUris: 'http://localhost:3000/auth/callback',
      postLogoutRedirectUris: 'http://localhost:3000/',
      scopes: 'openid profile email',
      requireProofKey: true,
      requireAuthorizationConsent: false,
      accessTokenMinutes: 30,
      refreshTokenMinutes: 1440,
    });
    setModalOpen(true);
  };

  const openEdit = (c: OAuthClient) => {
    setEditingId(c.id);
    setForm({
      clientId: c.clientId,
      clientName: c.clientName,
      confidential: c.confidential,
      grantTypes: c.grantTypes,
      redirectUris: c.redirectUris.join('\n'),
      postLogoutRedirectUris: c.postLogoutRedirectUris.join('\n'),
      scopes: c.scopes.join(' '),
      requireProofKey: c.requireProofKey,
      requireAuthorizationConsent: c.requireAuthorizationConsent,
      accessTokenMinutes: c.accessTokenMinutes || 15,
      refreshTokenMinutes: c.refreshTokenMinutes || 1440,
    });
    setModalOpen(true);
  };

  const toggleGrant = (grant: string) => {
    setForm((f) => ({
      ...f,
      grantTypes: f.grantTypes.includes(grant) ? f.grantTypes.filter((g) => g !== grant) : [...f.grantTypes, grant],
    }));
  };

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    const payload = {
      clientId: form.clientId.trim(),
      clientName: form.clientName.trim() || form.clientId.trim(),
      confidential: form.confidential,
      authenticationMethods: form.confidential ? ['client_secret_basic', 'client_secret_post'] : ['none'],
      grantTypes: form.grantTypes,
      redirectUris: form.redirectUris.split(/\r?\n/).map((s) => s.trim()).filter(Boolean),
      postLogoutRedirectUris: form.postLogoutRedirectUris.split(/\r?\n/).map((s) => s.trim()).filter(Boolean),
      scopes: form.scopes.split(/[\s,]+/).map((s) => s.trim()).filter(Boolean),
      requireProofKey: form.requireProofKey,
      requireAuthorizationConsent: form.requireAuthorizationConsent,
      accessTokenMinutes: Number(form.accessTokenMinutes),
      refreshTokenMinutes: Number(form.refreshTokenMinutes),
    };
    try {
      if (editingId) {
        await apiFetch(`/api/clients/${editingId}`, { method: 'PATCH', body: payload });
      } else {
        const res = await apiFetch<OAuthClientCreated>('/api/clients', { method: 'POST', body: payload });
        if (res.plainSecret) setRevealedSecret(res.plainSecret);
      }
      setModalOpen(false);
      toast.success(t('common.saved'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const rotateSecret = async (id: string) => {
    try {
      const res = await apiFetch<OAuthClientCreated>(`/api/clients/${id}/rotate-secret`, { method: 'POST' });
      if (res.plainSecret) setRevealedSecret(res.plainSecret);
      toast.success(t('common.saved'));
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const remove = async (id: string) => {
    try {
      await apiFetch(`/api/clients/${id}`, { method: 'DELETE' });
      toast.success(t('common.saved'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const columns = useMemo<ColumnDef<OAuthClient, unknown>[]>(
    () => [
      {
        accessorKey: 'clientId',
        header: t('admin.clientId'),
        cell: ({ row }) => (
          <div>
            <div className="font-semibold text-foreground">{row.original.clientName}</div>
            <div className="font-mono text-xs text-muted-foreground">{row.original.clientId}</div>
          </div>
        ),
      },
      {
        accessorKey: 'confidential',
        header: t('admin.clientType'),
        cell: ({ row }) => (
          <Badge variant={row.original.confidential ? 'default' : 'success'}>
            {row.original.confidential ? t('admin.confidential') : t('admin.publicPkce')}
          </Badge>
        ),
      },
      {
        id: 'grantTypes',
        header: t('admin.grantTypes'),
        enableSorting: false,
        cell: ({ row }) => (
          <div className="flex flex-wrap gap-1">
            {row.original.grantTypes.map((g) => (
              <Badge key={g} variant="outline" className="font-mono text-[11px]">
                {g}
              </Badge>
            ))}
          </div>
        ),
      },
      {
        id: 'scopes',
        header: t('admin.scopes'),
        enableSorting: false,
        cell: ({ row }) => (
          <div className="flex flex-wrap gap-1">
            {row.original.scopes.map((s) => (
              <Badge key={s} variant="secondary" className="text-[11px]">
                {s}
              </Badge>
            ))}
          </div>
        ),
      },
      {
        id: 'actions',
        header: t('common.actions'),
        enableSorting: false,
        cell: ({ row }) => (
          <div className="flex flex-wrap items-center gap-1.5">
            <Button type="button" variant="outline" size="sm" onClick={() => openEdit(row.original)}>
              <Settings2 className="size-3.5" />
              {t('common.edit')}
            </Button>
            {row.original.confidential && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => void rotateSecret(row.original.id)}
              >
                <KeyRound className="size-3.5" />
                {t('admin.rotateSecret')}
              </Button>
            )}
            <ConfirmDialog
              trigger={
                <Button type="button" variant="destructive-outline" size="sm">
                  <Trash2 className="size-3.5" />
                  {t('common.delete')}
                </Button>
              }
              title={`${t('common.delete')} ${row.original.clientId}`}
              description={t('common.confirmDelete')}
              confirmLabel={t('common.delete')}
              cancelLabel={t('common.cancel')}
              onConfirm={() => remove(row.original.id)}
            />
          </div>
        ),
      },
    ],
    [t],
  );

  return (
    <div className="space-y-6">
      <PageHeader
        title={t('admin.clientsTitle')}
        description={t('admin.clientsSubtitle')}
        actions={
          <>
            <Button type="button" variant="outline" size="sm" onClick={() => void load()}>
              <RefreshCw className="size-4" />
              {t('common.refresh')}
            </Button>
            <Button type="button" size="sm" onClick={openCreate}>
              <Plus className="size-4" />
              {t('admin.createClient')}
            </Button>
          </>
        }
      />

      {revealedSecret && (
        <Alert variant="warning">
          <KeyRound className="size-4" />
          <AlertTitle>{t('admin.secretBanner')}</AlertTitle>
          <AlertDescription className="mt-2 flex flex-wrap items-center justify-between gap-2">
            <code className="break-all font-mono text-xs">{revealedSecret}</code>
            <div className="flex items-center gap-1.5">
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => {
                  void navigator.clipboard.writeText(revealedSecret);
                  toast.success(t('common.copy'));
                }}
              >
                <Copy className="size-3.5" />
                {t('common.copy')}
              </Button>
              <Button type="button" variant="ghost" size="icon-sm" onClick={() => setRevealedSecret(null)}>
                <X className="size-4" />
              </Button>
            </div>
          </AlertDescription>
        </Alert>
      )}

      <Card>
        <CardContent className="p-4">
          <DataTable
            columns={columns}
            data={clients}
            ariaLabel={t('admin.clientsTitle')}
            loading={loading}
            emptyText={t('common.empty')}
          />
        </CardContent>
      </Card>

      <Dialog open={modalOpen} onOpenChange={setModalOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>{editingId ? t('common.edit') : t('admin.createClient')}</DialogTitle>
          </DialogHeader>
          <form onSubmit={save} className="space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label>{t('admin.clientId')}</Label>
                <Input
                  required
                  value={form.clientId}
                  onChange={(e) => setForm({ ...form, clientId: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label>{t('admin.clientName')}</Label>
                <Input
                  value={form.clientName}
                  onChange={(e) => setForm({ ...form, clientName: e.target.value })}
                />
              </div>
              <div className="space-y-1.5">
                <Label>{t('admin.accessMinutes')}</Label>
                <Input
                  type="number"
                  min={1}
                  max={1440}
                  value={form.accessTokenMinutes}
                  onChange={(e) => setForm({ ...form, accessTokenMinutes: Number(e.target.value) })}
                />
              </div>
              <div className="space-y-1.5">
                <Label>{t('admin.refreshMinutes')}</Label>
                <Input
                  type="number"
                  min={5}
                  max={43200}
                  value={form.refreshTokenMinutes}
                  onChange={(e) => setForm({ ...form, refreshTokenMinutes: Number(e.target.value) })}
                />
              </div>
            </div>

            <div className="space-y-2">
              <Label>{t('admin.grantTypes')}</Label>
              <div className="flex flex-wrap gap-4 rounded-lg border border-border bg-muted/30 p-3">
                {ALL_GRANTS.map((g) => (
                  <label key={g} className="flex cursor-pointer items-center gap-2 text-xs font-mono">
                    <Checkbox
                      checked={form.grantTypes.includes(g)}
                      onCheckedChange={() => toggleGrant(g)}
                    />
                    <span>{g}</span>
                  </label>
                ))}
              </div>
            </div>

            <div className="space-y-1.5">
              <Label>{t('admin.scopes')}</Label>
              <Input
                required
                value={form.scopes}
                onChange={(e) => setForm({ ...form, scopes: e.target.value })}
              />
            </div>

            <div className="space-y-1.5">
              <Label>{t('admin.redirectUris')}</Label>
              <Textarea
                value={form.redirectUris}
                onChange={(e) => setForm({ ...form, redirectUris: e.target.value })}
              />
            </div>

            <div className="space-y-1.5">
              <Label>{t('admin.postLogoutUris')}</Label>
              <Textarea
                value={form.postLogoutRedirectUris}
                onChange={(e) => setForm({ ...form, postLogoutRedirectUris: e.target.value })}
              />
            </div>

            <div className="space-y-2.5 rounded-xl border border-border bg-muted/20 p-3.5">
              <div className="flex items-center justify-between gap-3">
                <Label htmlFor="cl-conf" className="cursor-pointer font-medium">
                  {t('admin.confidential')}
                </Label>
                <Switch
                  id="cl-conf"
                  checked={form.confidential}
                  onCheckedChange={(v) => setForm({ ...form, confidential: v })}
                />
              </div>
              <div className="flex items-center justify-between gap-3">
                <Label htmlFor="cl-pkce" className="cursor-pointer font-medium">
                  {t('admin.requirePkce')}
                </Label>
                <Switch
                  id="cl-pkce"
                  checked={form.requireProofKey}
                  onCheckedChange={(v) => setForm({ ...form, requireProofKey: v })}
                />
              </div>
              <div className="flex items-center justify-between gap-3">
                <Label htmlFor="cl-consent" className="cursor-pointer font-medium">
                  {t('admin.requireConsent')}
                </Label>
                <Switch
                  id="cl-consent"
                  checked={form.requireAuthorizationConsent}
                  onCheckedChange={(v) => setForm({ ...form, requireAuthorizationConsent: v })}
                />
              </div>
            </div>

            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>
                {t('common.cancel')}
              </Button>
              <Button type="submit">{t('common.save')}</Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
};
