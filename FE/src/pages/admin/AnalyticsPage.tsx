import React, { useEffect, useState } from 'react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  Legend,
} from 'recharts';
import {
  DollarSign,
  ShoppingCart,
  Users,
  Percent,
  Calendar,
} from 'lucide-react';
import { StatCard } from '@/components/dashboard/StatCard';
import { formatCurrency } from '@/lib/utils';
import { useThemeStore } from '@/store/useThemeStore';
import { useProductStore } from '@/store/useProductStore';
import { orderService } from '@/services';
import { CategorySalesPoint, DateFilterOption, RevenueDataPoint } from '@/types';

const categorySalesShare: CategorySalesPoint[] = [];
const orderStatusDistribution: { name: string; count: number; percent: number; color: string }[] = [];
const customerGrowthData: { month: string; newCustomers: number; returningCustomers: number }[] = [];

export const AnalyticsPage: React.FC = () => {
  const [period, setPeriod] = useState<DateFilterOption['value']>('12m');
  const { theme } = useThemeStore();
  const { products, fetchProducts } = useProductStore();
  const [chartData, setChartData] = useState<RevenueDataPoint[]>([]);
  const isDark = theme === 'dark';

  useEffect(() => {
    fetchProducts();
    orderService
      .getRevenueChart()
      .then((res) => {
        setChartData(
          (res || []).map((m) => ({
            date: `T${m.month}`,
            revenue: m.profit,
            profit: m.profit,
            orders: 0,
          }))
        );
      })
      .catch(() => setChartData([]));
  }, [fetchProducts]);

  const totalRevenue = chartData.reduce((sum, item) => sum + item.revenue, 0);
  const analytics = {
    summary: {
      revenue: totalRevenue,
      revenueChange: 0,
      orders: 0,
      ordersChange: 0,
      customers: 0,
      customersChange: 0,
      conversionRate: 0,
      conversionRateChange: 0,
    },
    chartData,
  };

  return (
    <div className="space-y-6">
      {/* Page Title & Filter */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h2 className="text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
            Báo cáo & Phân tích chuyên sâu
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Dữ liệu tổng hợp hiệu suất kinh doanh, hành vi khách hàng và doanh số bán lẻ
          </p>
        </div>

        <div className="flex items-center gap-2 rounded-[11px] border border-slate-200 bg-white p-1 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <Calendar className="h-4 w-4 text-slate-400 ml-2" />
          <select
            value={period}
            onChange={(e) => setPeriod(e.target.value as DateFilterOption['value'])}
            className="bg-transparent text-xs font-semibold text-slate-700 dark:text-slate-200 focus:outline-none pr-3 py-1"
          >
            <option value="7d">7 ngày gần nhất</option>
            <option value="30d">30 ngày gần nhất</option>
            <option value="3m">3 tháng gần nhất</option>
            <option value="12m">12 tháng gần nhất</option>
          </select>
        </div>
      </div>

      {/* 4 KPI Cards: Revenue, Orders, Customers, Conversion Rate */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          title="Tổng doanh thu"
          value={formatCurrency(analytics.summary.revenue)}
          change={analytics.summary.revenueChange}
          icon={<DollarSign className="h-5 w-5" />}
          iconBgColor="bg-emerald-50 text-emerald-600 dark:bg-emerald-950/40 dark:text-emerald-400"
        />
        <StatCard
          title="Tổng số đơn hoàn tất"
          value={`${analytics.summary.orders} đơn`}
          change={analytics.summary.ordersChange}
          icon={<ShoppingCart className="h-5 w-5" />}
          iconBgColor="bg-blue-50 text-blue-600 dark:bg-blue-950/40 dark:text-blue-400"
        />
        <StatCard
          title="Khách hàng phát sinh"
          value={`${analytics.summary.customers} khách`}
          change={analytics.summary.customersChange}
          icon={<Users className="h-5 w-5" />}
          iconBgColor="bg-purple-50 text-purple-600 dark:bg-purple-950/40 dark:text-purple-400"
        />
        <StatCard
          title="Tỉ lệ chuyển đổi (CR)"
          value={`${analytics.summary.conversionRate}%`}
          change={analytics.summary.conversionRateChange}
          icon={<Percent className="h-5 w-5" />}
          iconBgColor="bg-amber-50 text-amber-600 dark:bg-amber-950/40 dark:text-amber-400"
        />
      </div>

      {/* Grid 2 Charts: Doanh thu theo tháng (BarChart) + Tỷ trọng ngành hàng (PieChart) */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Doanh thu & Lợi nhuận (2 cols) */}
        <div className="lg:col-span-2 rounded-[14px] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="pb-4 border-b border-slate-100 dark:border-slate-800">
            <h3 className="text-base font-bold text-slate-900 dark:text-slate-100">
              Doanh thu & Lợi nhuận qua các kỳ
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              So sánh tương quan giữa doanh số và lợi nhuận ròng
            </p>
          </div>
          <div className="mt-6 h-72 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={analytics.chartData}>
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
                  formatter={(value: any) => [formatCurrency(Number(value)), '']}
                  contentStyle={{
                    backgroundColor: isDark ? '#0f172a' : '#ffffff',
                    borderColor: isDark ? '#1e293b' : '#e2e8f0',
                    borderRadius: '10px',
                    fontSize: '12px',
                  }}
                />
                <Legend
                  wrapperStyle={{ fontSize: '11px', paddingTop: '10px' }}
                />
                <Bar dataKey="revenue" name="Doanh thu" fill="#2563eb" radius={[6, 6, 0, 0]} />
                <Bar dataKey="profit" name="Lợi nhuận" fill="#10b981" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Sales by Category (Pie Chart) */}
        <div className="rounded-[14px] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 flex flex-col justify-between">
          <div className="pb-4 border-b border-slate-100 dark:border-slate-800">
            <h3 className="text-base font-bold text-slate-900 dark:text-slate-100">
              Doanh số theo Danh mục
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Tỷ trọng phần trăm đóng góp doanh thu
            </p>
          </div>
          <div className="h-60 w-full flex items-center justify-center my-2">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={categorySalesShare}
                  cx="50%"
                  cy="50%"
                  innerRadius={55}
                  outerRadius={80}
                  paddingAngle={4}
                  dataKey="value"
                >
                  {categorySalesShare.map((entry, index) => (
                    <Cell key={`cell-${index}`} fill={entry.color} />
                  ))}
                </Pie>
                <Tooltip
                  formatter={(val) => [`${val}%`, 'Tỷ trọng']}
                  contentStyle={{
                    backgroundColor: isDark ? '#0f172a' : '#ffffff',
                    borderColor: isDark ? '#1e293b' : '#e2e8f0',
                    borderRadius: '10px',
                    fontSize: '12px',
                  }}
                />
              </PieChart>
            </ResponsiveContainer>
          </div>
          <div className="space-y-1.5 pt-2 border-t border-slate-100 dark:border-slate-800 text-xs">
            {categorySalesShare.map((item) => (
              <div key={item.name} className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span
                    className="h-2.5 w-2.5 rounded-full"
                    style={{ backgroundColor: item.color }}
                  />
                  <span className="text-slate-600 dark:text-slate-300">{item.name}</span>
                </div>
                <span className="font-bold text-slate-900 dark:text-slate-100">
                  {item.value}%
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Grid 2 Charts: Customer Growth + Order Status Distribution */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Customer Growth */}
        <div className="rounded-[14px] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="pb-4 border-b border-slate-100 dark:border-slate-800">
            <h3 className="text-base font-bold text-slate-900 dark:text-slate-100">
              Tăng trưởng Khách hàng
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Khách hàng mới so với tổng người dùng hoạt động
            </p>
          </div>
          <div className="mt-6 h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={customerGrowthData}>
                <CartesianGrid
                  strokeDasharray="3 3"
                  vertical={false}
                  stroke={isDark ? '#1e293b' : '#f1f5f9'}
                />
                <XAxis
                  dataKey="month"
                  axisLine={false}
                  tickLine={false}
                  tick={{ fill: isDark ? '#94a3b8' : '#64748b', fontSize: 11 }}
                />
                <YAxis
                  axisLine={false}
                  tickLine={false}
                  tick={{ fill: isDark ? '#94a3b8' : '#64748b', fontSize: 11 }}
                />
                <Tooltip
                  contentStyle={{
                    backgroundColor: isDark ? '#0f172a' : '#ffffff',
                    borderColor: isDark ? '#1e293b' : '#e2e8f0',
                    borderRadius: '10px',
                    fontSize: '12px',
                  }}
                />
                <Legend wrapperStyle={{ fontSize: '11px', paddingTop: '10px' }} />
                <Bar
                  dataKey="newUsers"
                  name="Khách đăng ký mới"
                  fill="#8b5cf6"
                  radius={[6, 6, 0, 0]}
                />
                <Bar
                  dataKey="activeUsers"
                  name="Khách hoạt động"
                  fill="#3b82f6"
                  radius={[6, 6, 0, 0]}
                />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Order Status Breakdown */}
        <div className="rounded-[14px] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="pb-4 border-b border-slate-100 dark:border-slate-800">
            <h3 className="text-base font-bold text-slate-900 dark:text-slate-100">
              Phân bổ Trạng thái Đơn hàng
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Tỷ lệ hoàn thành đơn trên tổng số đơn phát sinh
            </p>
          </div>
          <div className="mt-6 space-y-4">
            {orderStatusDistribution.map((status) => (
              <div key={status.name} className="space-y-1.5">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-semibold text-slate-700 dark:text-slate-300">
                    {status.name}
                  </span>
                  <span className="font-bold text-slate-900 dark:text-slate-100">
                    {status.count} đơn ({status.percent}%)
                  </span>
                </div>
                <div className="h-2 w-full rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                  <div
                    style={{
                      width: `${status.percent}%`,
                      backgroundColor: status.color,
                    }}
                    className="h-full rounded-full transition-all duration-500"
                  />
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Top Products Performance Table */}
      <div className="rounded-[14px] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="pb-4 border-b border-slate-100 dark:border-slate-800">
          <h3 className="text-base font-bold text-slate-900 dark:text-slate-100">
            Hiệu suất Sản phẩm Hàng đầu
          </h3>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Xếp hạng sản phẩm đóng góp giá trị cao nhất
          </p>
        </div>
        <div className="mt-4 overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-[11px] font-bold text-slate-500 uppercase tracking-wider dark:bg-slate-800/60 dark:text-slate-400">
              <tr>
                <th className="py-2.5 px-3">Top</th>
                <th className="py-2.5 px-3">Sản phẩm</th>
                <th className="py-2.5 px-3">Ngành hàng</th>
                <th className="py-2.5 px-3 text-right">Đơn giá</th>
                <th className="py-2.5 px-3 text-center">Đã bán</th>
                <th className="py-2.5 px-3 text-right">Ước tính doanh thu</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60 font-medium">
              {products.slice(0, 5).map((p, idx) => (
                <tr key={p.id}>
                  <td className="py-3 px-3 font-bold text-slate-400">#{idx + 1}</td>
                  <td className="py-3 px-3">
                    <div className="flex items-center gap-2.5">
                      <img
                        src={p.image}
                        alt={p.name}
                        className="h-8 w-8 rounded-[6px] object-cover shrink-0"
                      />
                      <span className="font-bold text-slate-900 dark:text-slate-100 truncate max-w-xs">
                        {p.name}
                      </span>
                    </div>
                  </td>
                  <td className="py-3 px-3 text-slate-600 dark:text-slate-300">{p.category}</td>
                  <td className="py-3 px-3 text-right">{formatCurrency(p.price)}</td>
                  <td className="py-3 px-3 text-center font-bold text-blue-600 dark:text-blue-400">
                    {p.salesCount} chiếc
                  </td>
                  <td className="py-3 px-3 text-right font-bold text-slate-900 dark:text-slate-100">
                    {formatCurrency(p.price * p.salesCount)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};

