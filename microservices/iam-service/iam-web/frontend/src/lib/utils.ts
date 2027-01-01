import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatDateTime(iso?: string | null): string {
  if (!iso) return '—';
  return new Date(iso).toLocaleString();
}

export function getInitials(givenName?: string | null, familyName?: string | null, fallback = 'IA'): string {
  const letters = `${givenName?.[0] ?? ''}${familyName?.[0] ?? ''}`.toUpperCase();
  return letters || fallback.slice(0, 2).toUpperCase();
}
