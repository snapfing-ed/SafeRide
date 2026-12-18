import { useEffect, useState } from 'react';
import { Card, Skeleton, Alert } from 'antd';
import { PieChart, Pie, Cell, Tooltip, Legend, ResponsiveContainer } from 'recharts';
import { fetchRiderStatusCounts } from '../analyticsApi';
import type { RiderStatusCount } from '../types';

const COLORS: Record<string, string> = {
  APPROVED: '#0D7C4B',
  PENDING: '#D97706',
  REJECTED: '#BA1A1A',
  SUSPENDED: '#6E7A70',
};

export function RiderStatusChart() {
  const [data, setData] = useState<RiderStatusCount[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchRiderStatusCounts()
      .then(setData)
      .catch(() => setError('Failed to load rider status counts.'))
      .finally(() => setLoading(false));
  }, []);

  const chartData = data.map((d) => ({ name: d.status, value: d.count }));
  const hasData = chartData.some((d) => d.value > 0);

  return (
    <Card title="Rider Status Distribution" size="small" style={{ borderRadius: 8, border: '1px solid #e0e3e5' }}>
      {loading ? (
        <Skeleton active paragraph={{ rows: 4 }} />
      ) : error ? (
        <Alert type="error" message={error} showIcon />
      ) : !hasData ? (
        <Alert type="info" message="No rider status data yet." showIcon />
      ) : (
        <ResponsiveContainer width="100%" height={220}>
          <PieChart>
            <Pie data={chartData} cx="50%" cy="50%" innerRadius={50} outerRadius={70} paddingAngle={5} dataKey="value">
              {chartData.map((entry) => (
                <Cell key={entry.name} fill={COLORS[entry.name] ?? '#8c8c8c'} />
              ))}
            </Pie>
            <Tooltip />
            <Legend />
          </PieChart>
        </ResponsiveContainer>
      )}
    </Card>
  );
}

