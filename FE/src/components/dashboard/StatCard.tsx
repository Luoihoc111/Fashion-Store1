import React from 'react';
import { TrendingUp, TrendingDown } from 'lucide-react';
import { cn } from '@/lib/utils';

export interface StatCardProps {
  title: string;
  value: string;
  change: number;
  periodLabel?: string;
  icon: React.ReactNode;
  iconBgColor?: string;
}

export const StatCard: React.FC<StatCardProps> = ({
  title,
  value,
  change,
  periodLabel = 'so với kỳ trước',
  icon,
  iconBgColor = 'bg-blue-50 text-blue-600 dark:bg-blue-950/40 dark:text-blue-400',
}) => {
  const isPositive = change >= 0;

  return (
    <div className="rounded-[14px] border border-slate-200 bg-white p-5 shadow-sm transition hover:shadow-md dark:border-slate-800 dark:bg-slate-900">
      <div className="flex items-center justify-between">
        <span className="text-xs font-semibold text-slate-500 dark:text-slate-400">
          {title}
        </span>
        <div
          className={cn(
            'flex h-10 w-10 items-center justify-center rounded-[12px]',
            iconBgColor
          )}
        >
          {icon}
        </div>
      </div>

      <div className="mt-3">
        <h3 className="text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
          {value}
        </h3>
        <div className="mt-2 flex items-center gap-1.5 text-xs">
          <span
            className={cn(
              'inline-flex items-center gap-0.5 font-bold',
              isPositive
                ? 'text-emerald-600 dark:text-emerald-400'
                : 'text-rose-600 dark:text-rose-400'
            )}
          >
            {isPositive ? (
              <TrendingUp className="h-3.5 w-3.5" />
            ) : (
              <TrendingDown className="h-3.5 w-3.5" />
            )}
            {isPositive ? `+${change}%` : `${change}%`}
          </span>
          <span className="text-slate-400 dark:text-slate-500">{periodLabel}</span>
        </div>
      </div>
    </div>
  );
};

