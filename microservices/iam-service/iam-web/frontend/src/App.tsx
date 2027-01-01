import React, { Suspense, lazy } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Toaster } from '@/components/ui/sonner';
import { AuthProvider, useAuth } from '@/context/AuthContext';
import { I18nProvider, useI18n } from '@/i18n/I18nContext';
import { AppLayout } from '@/components/AppLayout';
import {
  ConsentPage,
  FederationCompletePage,
  ForgotPasswordPage,
  LoginLandingPage,
  OAuthCallbackPage,
  RegisterPage,
} from '@/pages/AuthPages';
import {
  AccountActivityPage,
  DeactivationPage,
  LinkedAccountsPage,
  LoginHistoryPage,
  ProfilePage,
  SecurityPage,
  SessionsPage,
} from '@/pages/AccountPages';
const AdminOverviewPage = lazy(() =>
  import('@/pages/AdminOverviewPage').then((m) => ({ default: m.AdminOverviewPage })),
);
import { AdminUsersPage } from '@/pages/AdminUsersPage';
import { AdminPermissionsPage, AdminRolesPage } from '@/pages/AdminRolesPermissionsPage';
import { AdminClientsPage } from '@/pages/AdminClientsPage';
import { AdminAuditLogsPage, AdminPoliciesPage } from '@/pages/AdminAuditPoliciesPage';

const RequireAuth: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { loading, authenticated } = useAuth();
  const { t } = useI18n();
  if (loading) {
    return (
      <div className="auth-shell">
        <div className="auth-loading-state">
          <div className="auth-spinner" aria-hidden="true" />
          <p className="text-sm text-muted-foreground">{t('app.loading')}</p>
        </div>
      </div>
    );
  }
  if (!authenticated) return <Navigate to="/login" replace />;
  return <>{children}</>;
};

const RequireAdmin: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { isAdmin } = useAuth();
  if (!isAdmin) return <Navigate to="/account/profile" replace />;
  return <>{children}</>;
};

const RoleHomeRedirect: React.FC = () => {
  const { loading, authenticated, isAdmin } = useAuth();
  const { t } = useI18n();
  if (loading) {
    return (
      <div className="auth-shell">
        <div className="auth-loading-state">
          <div className="auth-spinner" aria-hidden="true" />
          <p className="text-sm text-muted-foreground">{t('app.loading')}</p>
        </div>
      </div>
    );
  }
  if (!authenticated) return <Navigate to="/login" replace />;
  return <Navigate to={isAdmin ? '/admin/overview' : '/account/profile'} replace />;
};

export const App: React.FC = () => (
  <I18nProvider>
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginLandingPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/auth/callback" element={<OAuthCallbackPage />} />
          <Route path="/oauth2/consent" element={<ConsentPage />} />
          <Route path="/federation/complete" element={<FederationCompletePage />} />

          <Route
            element={
              <RequireAuth>
                <AppLayout />
              </RequireAuth>
            }
          >
            <Route path="/account/profile" element={<ProfilePage />} />
            <Route path="/account/security" element={<SecurityPage />} />
            <Route path="/account/linked-accounts" element={<LinkedAccountsPage />} />
            <Route path="/profile/accounts" element={<LinkedAccountsPage />} />
            <Route path="/account/sessions" element={<SessionsPage />} />
            <Route path="/account/login-history" element={<LoginHistoryPage />} />
            <Route path="/account/activity" element={<AccountActivityPage />} />
            <Route path="/account/deactivation" element={<DeactivationPage />} />

            <Route path="/admin" element={<RequireAdmin><Navigate to="/admin/overview" replace /></RequireAdmin>} />
            <Route
              path="/admin/overview"
              element={
                <RequireAdmin>
                  <Suspense fallback={<div className="p-6 text-sm text-muted-foreground">Loading...</div>}>
                    <AdminOverviewPage />
                  </Suspense>
                </RequireAdmin>
              }
            />
            <Route path="/admin/users" element={<RequireAdmin><AdminUsersPage /></RequireAdmin>} />
            <Route path="/admin/roles" element={<RequireAdmin><AdminRolesPage /></RequireAdmin>} />
            <Route path="/admin/permissions" element={<RequireAdmin><AdminPermissionsPage /></RequireAdmin>} />
            <Route path="/admin/clients" element={<RequireAdmin><AdminClientsPage /></RequireAdmin>} />
            <Route path="/admin/audit-logs" element={<RequireAdmin><AdminAuditLogsPage /></RequireAdmin>} />
            <Route path="/admin/policies" element={<RequireAdmin><AdminPoliciesPage /></RequireAdmin>} />
          </Route>

          <Route path="/" element={<RoleHomeRedirect />} />
          <Route path="*" element={<RoleHomeRedirect />} />
        </Routes>
        <Toaster />
      </BrowserRouter>
    </AuthProvider>
  </I18nProvider>
);
