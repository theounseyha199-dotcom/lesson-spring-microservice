import React, { useEffect, useMemo, useState } from 'react';
import { type ColumnDef } from '@tanstack/react-table';
import {
  AlertTriangle,
  AppWindow,
  BarChart3,
  Check,
  Lock,
  RefreshCw,
  Shield,
  ShieldAlert,
  ShieldCheck,
  UserCheck,
  Users,
  X,
} from 'lucide-react';
import { Bar, BarChart, CartesianGrid, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { toast } from 'sonner';
import { DataTable } from '@/components/dashboard/DataTable';
import { PageHeader } from '@/components/dashboard/PageHeader';
import { StatCard } from '@/components/dashboard/StatCard';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { useI18n } from '@/i18n/I18nContext';
import { apiFetch } from '@/lib/api';
import { formatDateTime } from '@/lib/utils';
import type { ActivityRecord, AdminOverview, DeactivationRequest } from '@/types';

export const AdminOverviewPage: React.FC = () => {
  const { t } = useI18n();
  const [overview, setOverview] = useState<AdminOverview | null>(null);
  const [deactivations, setDeactivations] = useState<DeactivationRequest[]>([]);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const [ov, dq] = await Promise.all([
        apiFetch<AdminOverview>('/api/admin/overview'),
        apiFetch<DeactivationRequest[]>('/api/admin/deactivation-requests?status=PENDING'),
      ]);
      setOverview(ov);
      setDeactivations(dq);
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const review = async (subject: string, approve: boolean) => {
    try {
      await apiFetch(`/api/admin/deactivation-requests/${subject}/${approve ? 'approve' : 'reject'}`, {
        method: 'POST',
        body: { reviewNote: approve ? 'Approved by administrator' : 'Rejected by administrator' },
      });
      toast.success(t('common.saved'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const chartData = useMemo(
    () =>
      overview
        ? [
            { name: t('admin.kpi.totalUsers'), value: overview.totalUsers, fill: '#2563eb' },
            { name: t('admin.kpi.activeUsers'), value: overview.activeUsers, fill: '#10b981' },
            { name: t('admin.kpi.roles'), value: overview.totalRoles, fill: '#6366f1' },
            { name: t('admin.kpi.permissions'), value: overview.totalPermissions, fill: '#0ea5e9' },
            { name: t('admin.kpi.clients'), value: overview.totalClients, fill: '#8b5cf6' },
            { name: t('admin.kpi.failedLogins'), value: overview.recentFailedLogins, fill: '#ef4444' },
          ]
        : [],
    [overview, t],
  );

  const deactivationColumns = useMemo<ColumnDef<DeactivationRequest, unknown>[]>(
    () => [
      {
        accessorKey: 'username',
        header: t('profile.username'),
        cell: ({ row }) => (
          <div>
            <div className="font-medium">{row.original.username || row.original.subject}</div>
            <div className="text-xs text-muted-foreground">{row.original.email}</div>
          </div>
        ),
      },
      { accessorKey: 'reason', header: t('deactivation.reason') },
      {
        accessorKey: 'requestedAt',
        header: t('history.time'),
        cell: ({ row }) => <span className="text-xs tabular-nums">{formatDateTime(row.original.requestedAt)}</span>,
      },
      {
        id: 'actions',
        header: t('common.actions'),
        enableSorting: false,
        cell: ({ row }) => (
          <div className="flex items-center gap-2">
            <Button
              type="button"
              variant="destructive"
              size="sm"
              onClick={() => void review(row.original.subject, true)}
            >
              <Check className="size-3.5" />
              {t('admin.approve')}
            </Button>
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => void review(row.original.subject, false)}
            >
              <X className="size-3.5" />
              {t('admin.reject')}
            </Button>
          </div>
        ),
      },
    ],
    [t],
  );

  const activityColumns = useMemo<ColumnDef<ActivityRecord, unknown>[]>(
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
        title={t('admin.overviewTitle')}
        description={t('admin.overviewSubtitle')}
        actions={
          <Button type="button" variant="outline" size="sm" onClick={() => void load()}>
            <RefreshCw className="size-4" />
            {t('common.refresh')}
          </Button>
        }
      />

      {loading && !overview ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {Array.from({ length: 8 }).map((_, i) => (
            <Skeleton key={i} className="h-28 rounded-xl" />
          ))}
        </div>
      ) : (
        overview && (
          <>
            <section
              aria-label={t('admin.overviewTitle')}
              className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4"
            >
              <StatCard label={t('admin.kpi.totalUsers')} value={overview.totalUsers} icon={Users} tone="blue" />
              <StatCard label={t('admin.kpi.activeUsers')} value={overview.activeUsers} icon={UserCheck} tone="emerald" />
              <StatCard label={t('admin.kpi.lockedUsers')} value={overview.lockedUsers} icon={Lock} tone="amber" />
              <StatCard label={t('admin.kpi.roles')} value={overview.totalRoles} icon={Shield} tone="indigo" />
              <StatCard label={t('admin.kpi.permissions')} value={overview.totalPermissions} icon={ShieldCheck} tone="blue" />
              <StatCard label={t('admin.kpi.clients')} value={overview.totalClients} icon={AppWindow} tone="indigo" />
              <StatCard
                label={t('admin.kpi.pendingDeactivations')}
                value={overview.pendingDeactivations}
                icon={ShieldAlert}
                tone="amber"
              />
              <StatCard
                label={t('admin.kpi.failedLogins')}
                value={overview.recentFailedLogins}
                icon={AlertTriangle}
                tone="rose"
              />
            </section>

            {/* Recharts Directory & Security Breakdown */}
            <Card>
              <CardHeader>
                <CardTitle className="flex items-center gap-2">
                  <BarChart3 className="size-4 text-primary" />
                  {t('admin.overviewTitle')}
                </CardTitle>
                <CardDescription>{t('admin.overviewSubtitle')}</CardDescription>
              </CardHeader>
              <CardContent>
                <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={chartData} margin={{ top: 8, right: 16, left: -12, bottom: 8 }}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                      <XAxis dataKey="name" tick={{ fontSize: 12, fill: '#64748b' }} axisLine={false} tickLine={false} />
                      <YAxis allowDecimals={false} tick={{ fontSize: 12, fill: '#64748b' }} axisLine={false} tickLine={false} />
                      <Tooltip
                        cursor={{ fill: 'rgba(148, 163, 184, 0.12)' }}
                        contentStyle={{
                          borderRadius: '10px',
                          border: '1px solid #e2e8f0',
                          boxShadow: '0 8px 24px rgba(15, 23, 42, 0.08)',
                          fontSize: '12px',
                        }}
                      />
                      <Bar dataKey="value" radius={[8, 8, 0, 0]} maxBarSize={52}>
                        {chartData.map((entry, idx) => (
                          <Cell key={idx} fill={entry.fill} />
                        ))}
                      </Bar>
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </CardContent>
            </Card>

            {deactivations.length > 0 && (
              <Card>
                <CardHeader>
                  <CardTitle>{t('admin.deactivationQueue')}</CardTitle>
                </CardHeader>
                <CardContent>
                  <DataTable
                    columns={deactivationColumns}
                    data={deactivations}
                    ariaLabel={t('admin.deactivationQueue')}
                    emptyText={t('common.empty')}
                  />
                </CardContent>
              </Card>
            )}

            <Card>
              <CardHeader>
                <CardTitle>{t('admin.recentActivity')}</CardTitle>
              </CardHeader>
              <CardContent>
                <DataTable
                  columns={activityColumns}
                  data={overview.recentActivities}
                  ariaLabel={t('admin.recentActivity')}
                  emptyText={t('common.empty')}
                />
              </CardContent>
            </Card>
          </>
        )
      )}
    </div>
  );
};
