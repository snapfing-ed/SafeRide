import { useEffect, useState } from 'react';
import { Card, Row, Col, Statistic, Spin, Alert } from 'antd';
import { apiClient } from '../../core/api/apiClient';
import type { ApiResponse } from '../../core/api/apiClient';

interface AdminStatistics {
  totalRiders: number;
  totalCustomers: number;
  pendingVerification: number;
  approvedRiders: number;
  onlineRiders: number;
}

export function DashboardHome() {
  const [stats, setStats] = useState<AdminStatistics | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiClient
      .get<ApiResponse<AdminStatistics>>('/admin/statistics')
      .then((res) => setStats(res.data.data))
      .catch(() => setError('Failed to load statistics.'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <Spin size="large" style={{ display: 'block', marginTop: 60 }} />;
  if (error) return <Alert type="error" message={error} showIcon />;
  if (!stats) return null;

  return (
    <Row gutter={16}>
      <Col span={4}><Card><Statistic title="Total Riders" value={stats.totalRiders} /></Card></Col>
      <Col span={4}><Card><Statistic title="Total Customers" value={stats.totalCustomers} /></Card></Col>
      <Col span={5}><Card><Statistic title="Pending Verification" value={stats.pendingVerification} /></Card></Col>
      <Col span={5}><Card><Statistic title="Approved Riders" value={stats.approvedRiders} /></Card></Col>
      <Col span={4}><Card><Statistic title="Online Now" value={stats.onlineRiders} /></Card></Col>
    </Row>
  );
}