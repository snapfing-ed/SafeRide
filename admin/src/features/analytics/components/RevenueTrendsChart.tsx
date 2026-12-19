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
    <Card title={`Revenue Trends (K, ${days}d)`} size="small" style={{ borderRadius: 8 }}>
      {loading ? (
        <Skeleton active paragraph={{ rows: 4 }} />
      ) : error ? (
        <Alert type="error" message={error} showIcon />
      ) : (
        <ResponsiveContainer width="100%" height={220}>
          <AreaChart data={data}>
            <CartesianGrid strokeDasharray="3 3" stroke="#E1E8DF" />
            <XAxis dataKey="day" fontSize={12} />
            <YAxis fontSize={12} />
            <Tooltip />
            <Area type="monotone" dataKey="revenue" name="Revenue (K)" stroke="#006139" fill="#C8F169" fillOpacity={0.38} />
          </AreaChart>
        </ResponsiveContainer>
      )}
    </Card>
  );
}
