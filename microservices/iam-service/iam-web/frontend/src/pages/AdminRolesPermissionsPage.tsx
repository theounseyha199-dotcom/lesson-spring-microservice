import React, { useEffect, useMemo, useState } from 'react';
import { type ColumnDef } from '@tanstack/react-table';
import { Plus, RefreshCw, Settings2, Trash2 } from 'lucide-react';
import { toast } from 'sonner';
import { ConfirmDialog } from '@/components/dashboard/ConfirmDialog';
import { DataTable } from '@/components/dashboard/DataTable';
import { PageHeader } from '@/components/dashboard/PageHeader';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { useI18n } from '@/i18n/I18nContext';
import { apiFetch } from '@/lib/api';
import type { PageResult, PermissionItem, RoleDetail, RoleSummary } from '@/types';

export const AdminRolesPage: React.FC = () => {
  const { t } = useI18n();
  const [roles, setRoles] = useState<RoleSummary[]>([]);
  const [permissions, setPermissions] = useState<PermissionItem[]>([]);
  const [selected, setSelected] = useState<RoleDetail | null>(null);
  const [form, setForm] = useState({ name: '', description: '' });
  const [editDesc, setEditDesc] = useState('');
  const [permPick, setPermPick] = useState('');
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const [r, p] = await Promise.all([
        apiFetch<PageResult<RoleSummary>>('/api/roles?page=0&size=100'),
        apiFetch<PageResult<PermissionItem>>('/api/permissions?page=0&size=100'),
      ]);
      setRoles(r.content);
      setPermissions(p.content);
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const openRole = async (uuid: string) => {
    try {
      const detail = await apiFetch<RoleDetail>(`/api/roles/${uuid}`);
      setSelected(detail);
      setEditDesc(detail.description || '');
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const createRole = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiFetch('/api/roles', {
        method: 'POST',
        body: { name: form.name, description: form.description || null },
      });
      setForm({ name: '', description: '' });
      toast.success(t('common.saved'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const updateRole = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected) return;
    try {
      await apiFetch(`/api/roles/${selected.uuid}`, {
        method: 'PATCH',
        body: { description: editDesc || null },
      });
      toast.success(t('common.saved'));
      await openRole(selected.uuid);
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const deleteRole = async (uuid: string) => {
    try {
      await apiFetch(`/api/roles/${uuid}`, { method: 'DELETE' });
      if (selected?.uuid === uuid) setSelected(null);
      toast.success(t('common.saved'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const assignPerm = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected || !permPick) return;
    try {
      await apiFetch(`/api/roles/${selected.uuid}/permissions`, {
        method: 'POST',
        body: { permissionUuids: [permPick], reason: 'Assigned via IAM Console' },
      });
      setPermPick('');
      toast.success(t('common.saved'));
      await openRole(selected.uuid);
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const revokePerm = async (permUuid: string) => {
    if (!selected) return;
    try {
      await apiFetch(`/api/roles/${selected.uuid}/permissions/${permUuid}`, {
        method: 'DELETE',
        body: { reason: 'Removed via IAM Console' },
      });
      toast.success(t('common.saved'));
      await openRole(selected.uuid);
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const columns = useMemo<ColumnDef<RoleSummary, unknown>[]>(
    () => [
      {
        accessorKey: 'name',
        header: t('admin.roleName'),
        cell: ({ row }) => <span className="font-semibold">{row.original.name}</span>,
      },
      {
        accessorKey: 'active',
        header: t('common.status'),
        cell: ({ row }) => (
          <Badge variant={row.original.active ? 'success' : 'destructive'}>
            {row.original.active ? t('common.active') : t('common.inactive')}
          </Badge>
        ),
      },
      {
        id: 'actions',
        header: t('common.actions'),
        enableSorting: false,
        cell: ({ row }) => (
          <div className="flex items-center gap-2">
            <Button type="button" variant="outline" size="sm" onClick={() => void openRole(row.original.uuid)}>
              <Settings2 className="size-3.5" />
              {t('common.edit')}
            </Button>
            <ConfirmDialog
              trigger={
                <Button type="button" variant="destructive-outline" size="sm">
                  <Trash2 className="size-3.5" />
                  {t('common.delete')}
                </Button>
              }
              title={`${t('common.delete')} ${row.original.name}`}
              description={t('common.confirmDelete')}
              confirmLabel={t('common.delete')}
              cancelLabel={t('common.cancel')}
              onConfirm={() => deleteRole(row.original.uuid)}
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
        title={t('admin.rolesTitle')}
        description={t('admin.rolesSubtitle')}
        actions={
          <Button type="button" variant="outline" size="sm" onClick={() => void load()}>
            <RefreshCw className="size-4" />
            {t('common.refresh')}
          </Button>
        }
      />

      <Card>
        <CardContent className="p-5">
          <form onSubmit={createRole} className="grid grid-cols-1 items-end gap-3 md:grid-cols-12">
            <div className="space-y-1.5 md:col-span-4">
              <Label htmlFor="role-name">{t('admin.roleName')}</Label>
              <Input
                id="role-name"
                required
                placeholder="SUPPORT_ADMIN"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
              />
            </div>
            <div className="space-y-1.5 md:col-span-6">
              <Label htmlFor="role-desc">{t('admin.description')}</Label>
              <Input
                id="role-desc"
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
              />
            </div>
            <div className="md:col-span-2">
              <Button type="submit" className="w-full">
                <Plus className="size-4" />
                {t('admin.createRole')}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>

      <Card>
        <CardContent className="p-4">
          <DataTable
            columns={columns}
            data={roles}
            ariaLabel={t('admin.rolesTitle')}
            loading={loading}
            emptyText={t('common.empty')}
          />
        </CardContent>
      </Card>

      <Dialog open={!!selected} onOpenChange={(open) => !open && setSelected(null)}>
        <DialogContent>
          {selected && (
            <>
              <DialogHeader>
                <DialogTitle>{selected.name}</DialogTitle>
              </DialogHeader>
              <div className="space-y-4">
                {!selected.system && (
                  <form onSubmit={updateRole} className="flex items-end gap-2">
                    <div className="flex-1 space-y-1.5">
                      <Label>{t('admin.description')}</Label>
                      <Input value={editDesc} onChange={(e) => setEditDesc(e.target.value)} />
                    </div>
                    <Button type="submit">{t('common.save')}</Button>
                  </form>
                )}

                <form onSubmit={assignPerm} className="flex gap-2">
                  <div className="flex-1">
                    <Select value={permPick} onValueChange={setPermPick}>
                      <SelectTrigger>
                        <SelectValue placeholder={`— ${t('admin.addPermission')} —`} />
                      </SelectTrigger>
                      <SelectContent>
                        {permissions.map((p) => (
                          <SelectItem key={p.uuid} value={p.uuid}>
                            {p.name}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                  </div>
                  <Button type="submit" disabled={!permPick}>
                    {t('admin.addPermission')}
                  </Button>
                </form>

                <div className="space-y-2">
                  <p className="text-xs font-semibold text-muted-foreground">
                    {t('admin.assignedPermissions')} ({selected.permissions.length})
                  </p>
                  <div className="max-h-72 space-y-2 overflow-y-auto pr-1">
                    {selected.permissions.map((p) => (
                      <div
                        key={p.permissionUuid}
                        className="flex items-center justify-between rounded-lg border border-border px-3 py-2"
                      >
                        <span className="font-mono text-xs">{p.name}</span>
                        <Button
                          type="button"
                          variant="destructive-outline"
                          size="sm"
                          onClick={() => void revokePerm(p.permissionUuid)}
                        >
                          {t('admin.revoke')}
                        </Button>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            </>
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
};

export const AdminPermissionsPage: React.FC = () => {
  const { t } = useI18n();
  const [items, setItems] = useState<PermissionItem[]>([]);
  const [form, setForm] = useState({ resource: '', action: '', description: '' });
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const res = await apiFetch<PageResult<PermissionItem>>('/api/permissions?page=0&size=100');
      setItems(res.content);
    } catch (ex) {
      toast.error((ex as Error).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const createPerm = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiFetch('/api/permissions', {
        method: 'POST',
        body: {
          resource: form.resource.trim().toLowerCase(),
          action: form.action.trim().toLowerCase(),
          description: form.description || null,
        },
      });
      setForm({ resource: '', action: '', description: '' });
      toast.success(t('common.saved'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const toggleActive = async (item: PermissionItem) => {
    try {
      await apiFetch(`/api/permissions/${item.uuid}/${item.active ? 'deactivate' : 'activate'}`, {
        method: 'POST',
      });
      toast.success(t('common.saved'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const removePerm = async (uuid: string) => {
    try {
      await apiFetch(`/api/permissions/${uuid}`, { method: 'DELETE' });
      toast.success(t('common.saved'));
      await load();
    } catch (ex) {
      toast.error((ex as Error).message);
    }
  };

  const columns = useMemo<ColumnDef<PermissionItem, unknown>[]>(
    () => [
      {
        accessorKey: 'name',
        header: 'Name',
        cell: ({ row }) => <Badge variant="outline" className="font-mono text-xs">{row.original.name}</Badge>,
      },
      { accessorKey: 'resource', header: t('admin.resource') },
      { accessorKey: 'action', header: t('admin.action') },
      {
        accessorKey: 'active',
        header: t('common.status'),
        cell: ({ row }) => (
          <Badge variant={row.original.active ? 'success' : 'destructive'}>
            {row.original.active ? t('common.active') : t('common.inactive')}
          </Badge>
        ),
      },
      {
        id: 'actions',
        header: t('common.actions'),
        enableSorting: false,
        cell: ({ row }) =>
          row.original.system ? (
            <Badge variant="secondary">SYSTEM</Badge>
          ) : (
            <div className="flex items-center gap-2">
              <Button type="button" variant="outline" size="sm" onClick={() => void toggleActive(row.original)}>
                {row.original.active ? t('admin.disable') : t('admin.enable')}
              </Button>
              <ConfirmDialog
                trigger={
                  <Button type="button" variant="destructive-outline" size="sm">
                    <Trash2 className="size-3.5" />
                    {t('common.delete')}
                  </Button>
                }
                title={`${t('common.delete')} ${row.original.name}`}
                description={t('common.confirmDelete')}
                confirmLabel={t('common.delete')}
                cancelLabel={t('common.cancel')}
                onConfirm={() => removePerm(row.original.uuid)}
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
        title={t('admin.permissionsTitle')}
        description={t('admin.permissionsSubtitle')}
        actions={
          <Button type="button" variant="outline" size="sm" onClick={() => void load()}>
            <RefreshCw className="size-4" />
            {t('common.refresh')}
          </Button>
        }
      />

      <Card>
        <CardContent className="p-5">
          <form onSubmit={createPerm} className="grid grid-cols-1 items-end gap-3 md:grid-cols-12">
            <div className="space-y-1.5 md:col-span-3">
              <Label htmlFor="perm-res">{t('admin.resource')}</Label>
              <Input
                id="perm-res"
                required
                placeholder="invoice"
                value={form.resource}
                onChange={(e) => setForm({ ...form, resource: e.target.value })}
              />
            </div>
            <div className="space-y-1.5 md:col-span-3">
              <Label htmlFor="perm-act">{t('admin.action')}</Label>
              <Input
                id="perm-act"
                required
                placeholder="read"
                value={form.action}
                onChange={(e) => setForm({ ...form, action: e.target.value })}
              />
            </div>
            <div className="space-y-1.5 md:col-span-4">
              <Label htmlFor="perm-desc">{t('admin.description')}</Label>
              <Input
                id="perm-desc"
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
              />
            </div>
            <div className="md:col-span-2">
              <Button type="submit" className="w-full">
                <Plus className="size-4" />
                {t('admin.createPermission')}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>

      <Card>
        <CardContent className="p-4">
          <DataTable
            columns={columns}
            data={items}
            ariaLabel={t('admin.permissionsTitle')}
            loading={loading}
            emptyText={t('common.empty')}
          />
        </CardContent>
      </Card>
    </div>
  );
};
