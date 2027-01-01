export interface Address {
  streetAddress?: string | null;
  locality?: string | null;
  region?: string | null;
  postalCode?: string | null;
  country?: string | null;
}

export interface RoleRef {
  uuid: string;
  name: string;
}

export interface UserProfile {
  uuid: string;
  username: string;
  email: string;
  emailVerified: boolean;
  name: string;
  givenName: string;
  familyName: string;
  middleName?: string | null;
  nickname?: string | null;
  gender?: string | null;
  birthdate?: string | null;
  phoneNumber?: string | null;
  phoneNumberVerified: boolean;
  pictureUrl?: string | null;
  profileUrl?: string | null;
  websiteUrl?: string | null;
  zoneinfo?: string | null;
  locale: 'en' | 'km' | string;
  address?: Address | null;
  enabled: boolean;
  accountNonLocked: boolean;
  lastLoginAt?: string | null;
  version: number;
  roles: RoleRef[];
  createdAt: string;
  updatedAt: string;
}

export interface UserSummary {
  uuid: string;
  username: string;
  email: string;
  name: string;
  locale: string;
  enabled: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface PageMetadata {
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PageResult<T> {
  content: T[];
  page: PageMetadata;
}

export interface LinkedIdentity {
  uuid: string;
  provider: string;
  email?: string | null;
  displayName?: string | null;
  linkedAt: string;
}

export interface SessionInfo {
  id: string;
  clientId: string;
  clientName: string;
  ip: string;
  device: string;
  location: string;
  issuedAt: string;
  expiresAt?: string | null;
  lastActivityAt: string;
  current: boolean;
}

export interface ActivityRecord {
  id: number;
  subject: string;
  event: string;
  success: boolean;
  ip?: string | null;
  device?: string | null;
  occurredAt: string;
  target?: string | null;
  suspicious: boolean;
}

export interface DeactivationRequest {
  subject: string;
  username?: string | null;
  email?: string | null;
  reason: string;
  requestedAt: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  reviewedBy?: string | null;
  reviewedAt?: string | null;
  reviewNote?: string | null;
  version: number;
}

export interface RoleSummary {
  uuid: string;
  name: string;
  active: boolean;
}

export interface RolePermissionAssignment {
  permissionUuid: string;
  name: string;
  resource: string;
  action: string;
  expiresAt?: string | null;
}

export interface RoleDetail {
  uuid: string;
  name: string;
  description?: string | null;
  system: boolean;
  active: boolean;
  permissions: RolePermissionAssignment[];
  createdAt: string;
  updatedAt: string;
  version: number;
}

export interface PermissionItem {
  uuid: string;
  name: string;
  resource: string;
  action: string;
  description?: string | null;
  system: boolean;
  active: boolean;
  createdAt: string;
  updatedAt: string;
  version: number;
}

export interface UserAuthorities {
  roles: { uuid: string; name: string; expiresAt?: string | null }[];
  directPermissions: { name: string; effect: 'GRANT' | 'DENY' }[];
  effectivePermissions: string[];
}

export interface OAuthClient {
  id: string;
  clientId: string;
  clientName: string;
  clientIdIssuedAt?: string | null;
  confidential: boolean;
  authenticationMethods: string[];
  grantTypes: string[];
  redirectUris: string[];
  postLogoutRedirectUris: string[];
  scopes: string[];
  requireProofKey: boolean;
  requireAuthorizationConsent: boolean;
  accessTokenMinutes: number;
  refreshTokenMinutes: number;
}

export interface OAuthClientCreated {
  client: OAuthClient;
  plainSecret?: string | null;
}

export interface WorkspacePolicy {
  sessionMinutes: number;
  accessMinutes: number;
  refreshMinutes: number;
  passwordMinimum: number;
  requireNumber: boolean;
  requireUppercase: boolean;
  requireConsent: boolean;
  version: number;
}

export interface AdminOverview {
  totalUsers: number;
  activeUsers: number;
  lockedUsers: number;
  totalRoles: number;
  totalPermissions: number;
  totalClients: number;
  pendingDeactivations: number;
  recentFailedLogins: number;
  recentActivities: ActivityRecord[];
}
