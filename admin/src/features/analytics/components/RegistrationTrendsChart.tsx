import { useEffect, useState } from 'react';
import { Card, Skeleton, Alert } from 'antd';
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer,
} from 'recharts';
import { fetchRegistrationTrends } from '../analyticsApi';
import type { RegistrationTrendPoint } from '../types';

export function RegistrationTrendsChart({ weeks = 8 }: { weeks?: number }) {
  const [data, setData] = useState<RegistrationTrendPoint[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoading(true);
    setError(null);
    fetchRegistrationTrends(weeks)
      .then(setData)
      .catch(() => setError('Failed to load registration trends.'))
      .finally(() => setLoading(false));
  }, [weeks]);

  return (
    <Card title={`Registrations (${weeks}w)`} size="small" style={{ borderRadius: 8, border: '1px solid #e0e3e5' }}>
      {loading ? (
        <Skeleton active paragraph={{ rows: 4 }} />
      ) : error ? (
        <Alert type="error" message={error} showIcon />
      ) : (
        <ResponsiveContainer width="100%" height={220}>
          <BarChart data={data}>
            <CartesianGrid strokeDasharray="3 3" stroke="#e0e3e5" />
            <XAxis dataKey="weekLabel" fontSize={12} />
            <YAxis fontSize={12} />
            <Tooltip />
            <Legend />
            <Bar dataKey="riderCount" name="Riders" fill="#0D7C4B" radius={[4, 4, 0, 0]} />
            <Bar dataKey="customerCount" name="Customers" fill="#1E293B" radius={[4, 4, 0, 0]} />
          </BarChart>
        </ResponsiveContainer>
      )}
    </Card>
  );
}
