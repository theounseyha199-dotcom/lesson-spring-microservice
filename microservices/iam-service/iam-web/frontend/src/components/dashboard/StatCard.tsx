import * as React from 'react';
import { type LucideIcon } from 'lucide-react';
import { Card, CardContent } from '@/components/ui/card';
import { cn } from '@/lib/utils';

type StatTone = 'blue' | 'emerald' | 'amber' | 'rose' | 'indigo' | 'slate';

const TONE_MAP: Record<StatTone, string> = {
  blue: 'bg-blue-50 text-blue-600 ring-blue-100',
  emerald: 'bg-emerald-50 text-emerald-600 ring-emerald-100',
  amber: 'bg-amber-50 text-amber-600 ring-amber-100',
  rose: 'bg-rose-50 text-rose-600 ring-rose-100',
  indigo: 'bg-indigo-50 text-indigo-600 ring-indigo-100',
  slate: 'bg-slate-100 text-slate-600 ring-slate-200',
};

interface StatCardProps {
  label: string;
  value: number | string;
  icon: LucideIcon;
  tone?: StatTone;
  hint?: string;
}

export const StatCard: React.FC<StatCardProps> = ({ label, value, icon: Icon, tone = 'blue', hint }) => (
  <Card className="transition-shadow hover:shadow-md">
    <CardContent className="flex items-start justify-between gap-3 p-5">
      <div className="space-y-1.5 min-w-0">
        <p className="text-xs font-medium text-muted-foreground truncate">{label}</p>
        <p className="text-2xl font-bold tracking-tight tabular-nums text-foreground">{value}</p>
        {hint && <p className="text-xs text-muted-foreground truncate">{hint}</p>}
      </div>
      <div className={cn('flex size-10 shrink-0 items-center justify-center rounded-xl ring-1', TONE_MAP[tone])}>
        <Icon className="size-5" aria-hidden="true" />
      </div>
    </CardContent>
  </Card>
);
