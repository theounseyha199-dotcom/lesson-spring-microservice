import React, { useEffect, useMemo, useState } from 'react';
import { type ColumnDef } from '@tanstack/react-table';
import { RefreshCw, Save, Search } from 'lucide-react';
import { toast } from 'sonner';
import { DataTable } from '@/components/dashboard/DataTable';
import { PageHeader } from '@/components/dashboard/PageHeader';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import { Switch } from '@/components/ui/switch';
import { useI18n } from '@/i18n/I18nContext';
import { apiFetch } from '@/lib/api';
import { formatDateTime } from '@/lib/utils';
import type { ActivityRecord, PageResult, WorkspacePolicy } from '@/types';

export const AdminAuditLogsPage: React.FC = () => {
  const { t } = useI18n();
  const [data, setData] = useState<PageResult<ActivityRecord> | null>(null);
  const [search, setSearch] = useState('');
  const [eventFilter, setEventFilter] = useState('ALL');
  const [successFilter, setSuccessFilter] = useState<'all' | 'true' | 'false'>('all');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);

  const load = async (p = page, ev = eventFilter, succ = successFilter) => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ page: String(p), size: '25' });
      if (search.trim()) qs.set('search', search.trim());
      if (ev !== 'ALL') qs.set('event', ev);
      if (succ !== 'all') qs.set('success', succ);
      setData(await apiFetch<PageResult<ActivityRecord>>(`/api/audit-logs?${qs}`));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, [page, eventFilter, successFilter]);

  const columns = useMemo<ColumnDef<ActivityRecord, unknown>[]>(
    () => [
      {
        accessorKey: 'occurredAt',
        header: t('history.time'),
        cell: ({ row }) => <span className="text-xs font-medium tabular-nums">{formatDateTime(row.original.occurredAt)}</span>,
      },
      {
        accessorKey: 'subject',
        header: t('admin.subject'),
        cell: ({ row }) => <span className="font-medium">{row.original.subject}</span>,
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
          <div className="flex flex-wrap items-center gap-1.5">
            <Badge variant={row.original.success ? 'success' : 'destructive'}>
              {row.original.success ? t('common.success') : t('common.failed')}
            </Badge>
            {row.original.suspicious && <Badge variant="warning">{t('common.suspicious')}</Badge>}
          </div>
        ),
      },
    ],
    [t],
  );

  return (
    <div className="space-y-6">
      <PageHeader
        title={t('admin.auditTitle')}
        description={t('admin.auditSubtitle')}
        actions={
          <Button type="button" variant="outline" size="sm" onClick={() => void load()}>
            <RefreshCw className="size-4" />
            {t('common.refresh')}
          </Button>
        }
      />

      <Card>
        <CardContent className="space-y-4 p-5">
          <search>
            <form
              className="grid grid-cols-1 gap-2.5 md:grid-cols-12"
              onSubmit={(e) => {
                e.preventDefault();
                setPage(0);
                void load(0, eventFilter, successFilter);
              }}
            >
              <div className="relative md:col-span-5">
                <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
                <Input
                  type="search"
                  placeholder={t('common.search')}
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  className="pl-9"
                />
              </div>
              <div className="md:col-span-3">
                <Select
                  value={eventFilter}
                  onValueChange={(v) => {
                    setPage(0);
                    setEventFilter(v);
                  }}
                >
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="ALL">
                      {t('admin.filterEvent')}: {t('common.all')}
                    </SelectItem>
                    <SelectItem value="LOGIN">LOGIN</SelectItem>
                    <SelectItem value="USER">USER_*</SelectItem>
                    <SelectItem value="ROLE">ROLE_*</SelectItem>
                    <SelectItem value="PERMISSION">PERMISSION_*</SelectItem>
                    <SelectItem value="CLIENT">CLIENT_*</SelectItem>
                    <SelectItem value="POLICY">POLICY_*</SelectItem>
                    <SelectItem value="PASSWORD">PASSWORD_*</SelectItem>
                    <SelectItem value="SESSION">SESSION_*</SelectItem>
                  </SelectContent>
                </Select>
              </div>
              <div className="md:col-span-2">
                <Select
                  value={successFilter}
                  onValueChange={(v) => {
                    setPage(0);
                    setSuccessFilter(v as 'all' | 'true' | 'false');
                  }}
                >
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="all">{t('common.all')}</SelectItem>
                    <SelectItem value="true">{t('common.success')}</SelectItem>
                    <SelectItem value="false">{t('common.failed')}</SelectItem>
                  </SelectContent>
                </Select>
              </div>
              <div className="md:col-span-2">
                <Button type="submit" variant="outline" className="w-full">
                  <Search className="size-4" />
                  {t('common.search')}
                </Button>
              </div>
            </form>
          </search>

          <DataTable
            columns={columns}
            data={data?.content ?? []}
            ariaLabel={t('admin.auditTitle')}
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

export const AdminPoliciesPage: React.FC = () => {
  const { t } = useI18n();
  const [policy, setPolicy] = useState<WorkspacePolicy | null>(null);
  const [saving, setSaving] = useState(false);

  const load = async () => {
    try {
      setPolicy(await apiFetch<WorkspacePolicy>('/api/policies'));
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!policy) return;
    setSaving(true);
    try {
      const updated = await apiFetch<WorkspacePolicy>('/api/policies', {
        method: 'PUT',
        body: {
          sessionMinutes: Number(policy.sessionMinutes),
          accessMinutes: Number(policy.accessMinutes),
          refreshMinutes: Number(policy.refreshMinutes),
          passwordMinimum: Number(policy.passwordMinimum),
          requireNumber: policy.requireNumber,
          requireUppercase: policy.requireUppercase,
          requireConsent: policy.requireConsent,
        },
      });
      setPolicy(updated);
      toast.success(t('common.saved'));
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader title={t('admin.policiesTitle')} description={t('admin.policiesSubtitle')} />

      {!policy ? (
        <Skeleton className="h-80 w-full rounded-xl" />
      ) : (
        <Card>
          <CardContent className="p-6">
            <form onSubmit={save} className="space-y-6">
              <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                <div className="space-y-1.5">
                  <Label htmlFor="pol-sess">{t('admin.policy.sessionMinutes')}</Label>
                  <Input
                    id="pol-sess"
                    type="number"
                    min={5}
                    max={1440}
                    required
                    value={policy.sessionMinutes}
                    onChange={(e) => setPolicy({ ...policy, sessionMinutes: Number(e.target.value) })}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="pol-acc">{t('admin.policy.accessMinutes')}</Label>
                  <Input
                    id="pol-acc"
                    type="number"
                    min={1}
                    max={60}
                    required
                    value={policy.accessMinutes}
                    onChange={(e) => setPolicy({ ...policy, accessMinutes: Number(e.target.value) })}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="pol-ref">{t('admin.policy.refreshMinutes')}</Label>
                  <Input
                    id="pol-ref"
                    type="number"
                    min={5}
                    max={43200}
                    required
                    value={policy.refreshMinutes}
                    onChange={(e) => setPolicy({ ...policy, refreshMinutes: Number(e.target.value) })}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="pol-pwd">{t('admin.policy.passwordMinimum')}</Label>
                  <Input
                    id="pol-pwd"
                    type="number"
                    min={8}
                    max={64}
                    required
                    value={policy.passwordMinimum}
                    onChange={(e) => setPolicy({ ...policy, passwordMinimum: Number(e.target.value) })}
                  />
                </div>
              </div>

              <Separator />

              <div className="space-y-3">
                <div className="flex items-center justify-between gap-4 rounded-xl border border-border bg-muted/20 px-4 py-3">
                  <Label htmlFor="pol-num" className="cursor-pointer text-sm font-medium">
                    {t('admin.policy.requireNumber')}
                  </Label>
                  <Switch
                    id="pol-num"
                    checked={policy.requireNumber}
                    onCheckedChange={(v) => setPolicy({ ...policy, requireNumber: v })}
                  />
                </div>
                <div className="flex items-center justify-between gap-4 rounded-xl border border-border bg-muted/20 px-4 py-3">
                  <Label htmlFor="pol-upper" className="cursor-pointer text-sm font-medium">
                    {t('admin.policy.requireUppercase')}
                  </Label>
                  <Switch
                    id="pol-upper"
                    checked={policy.requireUppercase}
                    onCheckedChange={(v) => setPolicy({ ...policy, requireUppercase: v })}
                  />
                </div>
                <div className="flex items-center justify-between gap-4 rounded-xl border border-border bg-muted/20 px-4 py-3">
                  <Label htmlFor="pol-consent" className="cursor-pointer text-sm font-medium">
                    {t('admin.policy.requireConsent')}
                  </Label>
                  <Switch
                    id="pol-consent"
                    checked={policy.requireConsent}
                    onCheckedChange={(v) => setPolicy({ ...policy, requireConsent: v })}
                  />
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
      )}
    </div>
  );
};
