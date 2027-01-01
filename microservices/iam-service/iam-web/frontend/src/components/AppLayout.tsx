import React, { useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  Activity,
  AppWindow,
  ChevronDown,
  Clock,
  FileSearch,
  KeyRound,
  LayoutDashboard,
  Link2,
  LogOut,
  type LucideIcon,
  Menu,
  MonitorSmartphone,
  Settings,
  Shield,
  ShieldAlert,
  ShieldCheck,
  User,
  Users,
} from 'lucide-react';
import cstadLogo from '@/assets/cstad-logo.png';
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import { Separator } from '@/components/ui/separator';
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from '@/components/ui/sheet';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/I18nContext';
import { cn, getInitials } from '@/lib/utils';

interface NavItem {
  to: string;
  labelKey: string;
  icon: LucideIcon;
}

const ACCOUNT_NAV: NavItem[] = [
  { to: '/account/profile', labelKey: 'nav.profile', icon: User },
  { to: '/account/security', labelKey: 'nav.security', icon: KeyRound },
  { to: '/account/linked-accounts', labelKey: 'nav.linkedAccounts', icon: Link2 },
  { to: '/account/sessions', labelKey: 'nav.sessions', icon: MonitorSmartphone },
  { to: '/account/login-history', labelKey: 'nav.loginHistory', icon: Clock },
  { to: '/account/activity', labelKey: 'nav.activity', icon: Activity },
  { to: '/account/deactivation', labelKey: 'nav.deactivation', icon: ShieldAlert },
];

const ADMIN_NAV: NavItem[] = [
  { to: '/admin/overview', labelKey: 'nav.overview', icon: LayoutDashboard },
  { to: '/admin/users', labelKey: 'nav.users', icon: Users },
  { to: '/admin/roles', labelKey: 'nav.roles', icon: Shield },
  { to: '/admin/permissions', labelKey: 'nav.permissions', icon: ShieldCheck },
  { to: '/admin/clients', labelKey: 'nav.clients', icon: AppWindow },
  { to: '/admin/audit-logs', labelKey: 'nav.auditLogs', icon: FileSearch },
  { to: '/admin/policies', labelKey: 'nav.policies', icon: Settings },
];

const SidebarNav: React.FC<{ isAdmin: boolean; onNavigate?: () => void }> = ({ isAdmin, onNavigate }) => {
  const { t } = useI18n();

  const renderGroup = (title: string, items: NavItem[]) => (
    <nav className="space-y-1" aria-label={title}>
      <div className="px-3 pb-1 pt-2 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
        {title}
      </div>
      {items.map(({ to, labelKey, icon: Icon }) => (
        <NavLink
          key={to}
          to={to}
          onClick={onNavigate}
          className={({ isActive }) =>
            cn(
              'flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
              isActive
                ? 'bg-primary/10 text-primary font-semibold'
                : 'text-muted-foreground hover:bg-muted hover:text-foreground',
            )
          }
        >
          <Icon className="size-4 shrink-0" aria-hidden="true" />
          <span className="truncate">{t(labelKey)}</span>
        </NavLink>
      ))}
    </nav>
  );

  return (
    <div className="flex h-full flex-col gap-4">
      <div className="flex items-center gap-3 px-2 py-1">
        <img
          src={cstadLogo}
          alt={t('app.brand')}
          width={40}
          height={40}
          className="brand-logo"
        />
        <div className="min-w-0">
          <div className="truncate text-sm font-bold tracking-tight text-foreground">{t('app.brand')}</div>
          <div className="truncate text-[11px] text-muted-foreground">{t('app.subtitle')}</div>
        </div>
      </div>

      <Separator />

      <div className="flex-1 space-y-5 overflow-y-auto pr-1">
        {isAdmin && renderGroup(t('nav.management'), ADMIN_NAV)}
        {renderGroup(t('nav.account'), ACCOUNT_NAV)}
      </div>
    </div>
  );
};

export const AppLayout: React.FC = () => {
  const { user, isAdmin, logout } = useAuth();
  const { lang, setLang, t } = useI18n();
  const [mobileOpen, setMobileOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();

  const allNav = [...ADMIN_NAV, ...ACCOUNT_NAV];
  const currentItem = allNav.find((item) => location.pathname.startsWith(item.to));
  const initials = user ? getInitials(user.givenName, user.familyName, user.username) : 'IA';

  return (
    <div className="flex min-h-dvh bg-background text-foreground">
      {/* Desktop Sidebar */}
      <aside className="sticky top-0 hidden h-dvh w-64 shrink-0 flex-col border-r border-border bg-card px-3 py-4 lg:flex">
        <SidebarNav isAdmin={isAdmin} />
      </aside>

      {/* Main Column */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-3 border-b border-border bg-card/90 px-4 backdrop-blur-md lg:px-8">
          <div className="flex items-center gap-3 min-w-0">
            {/* Mobile Drawer Trigger (hidden on desktop) */}
            <Sheet open={mobileOpen} onOpenChange={setMobileOpen}>
              <SheetTrigger asChild>
                <Button variant="outline" size="icon-sm" className="lg:hidden" aria-label={t('nav.menu')}>
                  <Menu className="size-4" />
                </Button>
              </SheetTrigger>
              <SheetContent>
                <SheetTitle>{t('app.brand')}</SheetTitle>
                <SidebarNav isAdmin={isAdmin} onNavigate={() => setMobileOpen(false)} />
              </SheetContent>
            </Sheet>

            <div className="flex items-center gap-2 min-w-0">
              <span className="hidden text-xs font-medium text-muted-foreground sm:inline">
                {location.pathname.startsWith('/admin') ? t('nav.management') : t('nav.account')}
              </span>
              {currentItem && (
                <>
                  <span className="hidden text-muted-foreground/50 sm:inline">/</span>
                  <span className="truncate text-sm font-semibold text-foreground">{t(currentItem.labelKey)}</span>
                </>
              )}
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            {/* Language Switcher */}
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

            {/* User Profile Dropdown */}
            {user && (
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <Button variant="ghost" className="h-10 gap-2.5 rounded-full pl-1.5 pr-2.5">
                    <Avatar className="size-8">
                      {user.pictureUrl && <AvatarImage src={user.pictureUrl} alt={user.name} />}
                      <AvatarFallback>{initials}</AvatarFallback>
                    </Avatar>
                    <div className="hidden text-left sm:block">
                      <div className="flex items-center gap-1.5 text-xs font-semibold leading-tight text-foreground">
                        <span className="max-w-[130px] truncate">{user.name || user.username}</span>
                        {isAdmin && (
                          <Badge variant="default" className="px-1.5 py-0 text-[10px]">
                            ADMIN
                          </Badge>
                        )}
                      </div>
                      <div className="text-[11px] text-muted-foreground">@{user.username}</div>
                    </div>
                    <ChevronDown className="size-3.5 text-muted-foreground" />
                  </Button>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end" className="w-56">
                  <DropdownMenuLabel className="font-normal">
                    <div className="flex flex-col space-y-1">
                      <p className="text-sm font-semibold leading-none">{user.name || user.username}</p>
                      <p className="text-xs text-muted-foreground truncate">{user.email}</p>
                    </div>
                  </DropdownMenuLabel>
                  <DropdownMenuSeparator />
                  <DropdownMenuItem onSelect={() => navigate('/account/profile')}>
                    <User />
                    {t('nav.profile')}
                  </DropdownMenuItem>
                  <DropdownMenuItem onSelect={() => navigate('/account/security')}>
                    <KeyRound />
                    {t('nav.security')}
                  </DropdownMenuItem>
                  {isAdmin && (
                    <DropdownMenuItem onSelect={() => navigate('/admin/overview')}>
                      <LayoutDashboard />
                      {t('nav.overview')}
                    </DropdownMenuItem>
                  )}
                  <DropdownMenuSeparator />
                  <DropdownMenuItem
                    onSelect={logout}
                    className="text-destructive focus:bg-red-50 focus:text-destructive"
                  >
                    <LogOut />
                    {t('nav.signOut')}
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            )}
          </div>
        </header>

        <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
