import React from 'react';
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from 'recharts';
import { RevenueDataPoint, DateFilterOption } from '@/types';
import { formatCurrency } from '@/lib/utils';
import { useThemeStore } from '@/store/useThemeStore';

interface RevenueChartProps {
  data: RevenueDataPoint[];
  period: DateFilterOption['value'];
  onPeriodChange: (p: DateFilterOption['value']) => void;
}

const filterOptions: DateFilterOption[] = [
  { label: '7 ngày', value: '7d' },
  { label: '30 ngày', value: '30d' },
  { label: '3 tháng', value: '3m' },
  { label: '12 tháng', value: '12m' },
];

export const RevenueChart: React.FC<RevenueChartProps> = ({
  data,
  period,
  onPeriodChange,
}) => {
  const { theme } = useThemeStore();
  const isDark = theme === 'dark';

  return (
    <div className="rounded-[14px] border border-slate-200 bg-white p-5 sm:p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
      {/* Chart Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-6 border-b border-slate-100 dark:border-slate-800">
        <div>
          <h3 className="text-base font-bold text-slate-900 dark:text-slate-100">
            Biểu đồ Doanh thu & Lợi nhuận
          </h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Dữ liệu tổng hợp bán hàng theo mốc thời gian lựa chọn
          </p>
        </div>

        {/* Period Selector Buttons */}
        <div className="inline-flex rounded-[11px] bg-slate-100 p-1 dark:bg-slate-800">
          {filterOptions.map((opt) => (
            <button
              key={opt.value}
              onClick={() => onPeriodChange(opt.value)}
              className={`rounded-[8px] px-3 py-1.5 text-xs font-semibold transition ${
                period === opt.value
                  ? 'bg-white text-blue-600 shadow-sm dark:bg-slate-900 dark:text-blue-400'
                  : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-200'
              }`}
            >
              {opt.label}
            </button>
          ))}
        </div>
      </div>

      {/* Recharts Area Container */}
      <div className="mt-6 h-72 sm:h-80 w-full">
        <ResponsiveContainer width="100%" height="100%">
          <AreaChart data={data} margin={{ top: 10, right: 10, left: 0, bottom: 0 }}>
            <defs>
              <linearGradient id="colorRevenue" x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%" stopColor="#2563eb" stopOpacity={0.4} />
                <stop offset="95%" stopColor="#2563eb" stopOpacity={0.0} />
              </linearGradient>
              <linearGradient id="colorProfit" x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%" stopColor="#10b981" stopOpacity={0.4} />
                <stop offset="95%" stopColor="#10b981" stopOpacity={0.0} />
              </linearGradient>
            </defs>

            <CartesianGrid
              strokeDasharray="3 3"
              vertical={false}
              stroke={isDark ? '#1e293b' : '#f1f5f9'}
            />

            <XAxis
              dataKey="date"
              axisLine={false}
              tickLine={false}
              tick={{ fill: isDark ? '#94a3b8' : '#64748b', fontSize: 11 }}
            />

            <YAxis
              axisLine={false}
              tickLine={false}
              tick={{ fill: isDark ? '#94a3b8' : '#64748b', fontSize: 11 }}
              tickFormatter={(val) =>
                val >= 1000000 ? `${(val / 1000000).toFixed(0)}M` : `${val}`
              }
            />

            <Tooltip
              content={({ active, payload }) => {
                if (active && payload && payload.length) {
                  return (
                    <div className="rounded-[12px] border border-slate-200 bg-white p-3 shadow-xl dark:border-slate-800 dark:bg-slate-900 text-xs">
                      <p className="font-bold text-slate-800 dark:text-slate-200 mb-1">
                        {payload[0]?.payload?.date}
                      </p>
                      <div className="space-y-1">
                        <div className="flex items-center gap-2">
                          <span className="h-2 w-2 rounded-full bg-blue-600" />
                          <span className="text-slate-500 dark:text-slate-400">Doanh thu:</span>
                          <span className="font-bold text-slate-900 dark:text-slate-100">
                            {formatCurrency(payload[0]?.value as number)}
                          </span>
                        </div>
                        <div className="flex items-center gap-2">
                          <span className="h-2 w-2 rounded-full bg-emerald-500" />
                          <span className="text-slate-500 dark:text-slate-400">Lợi nhuận:</span>
                          <span className="font-bold text-emerald-600 dark:text-emerald-400">
                            {formatCurrency(payload[1]?.value as number)}
                          </span>
                        </div>
                        <div className="flex items-center gap-2 pt-1 border-t border-slate-100 dark:border-slate-800">
                          <span className="text-slate-500 dark:text-slate-400">Số đơn hàng:</span>
                          <span className="font-bold text-slate-800 dark:text-slate-200">
                            {payload[0]?.payload?.orders} đơn
                          </span>
                        </div>
                      </div>
                    </div>
                  );
                }
                return null;
              }}
            />

            <Area
              type="monotone"
              dataKey="revenue"
              name="Doanh thu"
              stroke="#2563eb"
              strokeWidth={2.5}
              fillOpacity={1}
              fill="url(#colorRevenue)"
            />
            <Area
              type="monotone"
              dataKey="profit"
              name="Lợi nhuận"
              stroke="#10b981"
              strokeWidth={2}
              fillOpacity={1}
              fill="url(#colorProfit)"
            />
          </AreaChart>
        </ResponsiveContainer>
      </div>
    </div>
  );
};

