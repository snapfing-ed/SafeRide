import { useEffect, useState } from 'react';
import { Card, Skeleton, Alert } from 'antd';
import {
  LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer,
} from 'recharts';
import { fetchRideTrends } from '../analyticsApi';
import type { RideTrendPoint } from '../types';

export function RideTrendsChart({ days = 30 }: { days?: number }) {
  const [data, setData] = useState<RideTrendPoint[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoading(true);
    setError(null);
    fetchRideTrends(days)
      .then(setData)
      .catch(() => setError('Failed to load ride trends.'))
      .finally(() => setLoading(false));
  }, [days]);

  return (
    <Card title={`Rides Over Time (${days}d)`} size="small" style={{ borderRadius: 8 }}>
      {loading ? (
        <Skeleton active paragraph={{ rows: 4 }} />
      ) : error ? (
        <Alert type="error" message={error} showIcon />
      ) : (
        <ResponsiveContainer width="100%" height={220}>
          <LineChart data={data}>
            <CartesianGrid strokeDasharray="3 3" stroke="#E1E8DF" />
            <XAxis dataKey="day" fontSize={12} />
            <YAxis fontSize={12} />
            <Tooltip />
            <Line type="monotone" dataKey="rideCount" name="Rides" stroke="#006139" strokeWidth={2.5} dot={{ r: 3, fill: '#C8F169', stroke: '#006139', strokeWidth: 2 }} />
          </LineChart>
        </ResponsiveContainer>
      )}
    </Card>
  );
}
