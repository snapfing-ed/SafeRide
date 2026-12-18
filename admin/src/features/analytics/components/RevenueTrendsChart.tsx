import { useEffect, useState } from 'react';
import { Card, Skeleton, Alert } from 'antd';
import {
  AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer,
} from 'recharts';
import { fetchRideTrends } from '../analyticsApi';
import type { RideTrendPoint } from '../types';

export function RevenueTrendsChart({ days = 30 }: { days?: number }) {
  const [data, setData] = useState<RideTrendPoint[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoading(true);
    setError(null);
    fetchRideTrends(days)
      .then(setData)
      .catch(() => setError('Failed to load revenue trends.'))
      .finally(() => setLoading(false));
  }, [days]);

  return (
    <Card title={`Revenue Trends (K, ${days}d)`} size="small" style={{ borderRadius: 8, border: '1px solid #e0e3e5' }}>
      {loading ? (
        <Skeleton active paragraph={{ rows: 4 }} />
      ) : error ? (
        <Alert type="error" message={error} showIcon />
      ) : (
        <ResponsiveContainer width="100%" height={220}>
          <AreaChart data={data}>
            <CartesianGrid strokeDasharray="3 3" stroke="#e0e3e5" />
            <XAxis dataKey="day" fontSize={12} />
            <YAxis fontSize={12} />
            <Tooltip />
            <Area type="monotone" dataKey="revenue" name="Revenue (K)" stroke="#0D7C4B" fill="#0D7C4B" fillOpacity={0.1} />
          </AreaChart>
        </ResponsiveContainer>
      )}
    </Card>
  );
}
