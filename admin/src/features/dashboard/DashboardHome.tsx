import { useEffect, useState } from 'react';
import {
  Row, Col, Card, Statistic, Alert, Skeleton, Space, Typography,
  List, Tag, Button, Avatar, Badge, theme as antdTheme,
} from 'antd';
import {
  CheckCircleOutlined, ClockCircleOutlined, TeamOutlined,
  UserOutlined, CarOutlined, EnvironmentOutlined,
} from '@ant-design/icons';
import { useNavigate } from 'react-router-dom';
import { apiClient } from '../../core/api/apiClient';
import type { ApiResponse } from '../../core/api/apiClient';
import { SAFERIDE_COLORS } from '../../core/theme/safeRideTheme';
import { fetchPendingRiders } from '../riders/ridersApi';
import type { AdminRiderSummary } from '../riders/types';
import { fetchActiveRides } from '../rides/ridesApi';
import type { ActiveRide } from '../rides/types';
import { fetchRideTrends, fetchRegistrationTrends, fetchRiderStatusCounts } from '../analytics/analyticsApi';
import type { RideTrendPoint, RegistrationTrendPoint, RiderStatusCount } from '../analytics/types';
import { DashboardAnalytics } from './components/DashboardAnalytics';
import { SystemHealthWidget } from './components/SystemHealthWidget';
import { SafetyAlertsFeed } from './components/SafetyAlertsFeed';
import { QuickActionBar } from './components/QuickActionBar';
import { CurrentLoadIndicator } from './components/CurrentLoadIndicator';
import { RecentErrorsFeed } from './components/RecentErrorsFeed';

interface AdminStatistics {
  totalRiders: number;
  totalCustomers: number;
  pendingVerification: number;
  approvedRiders: number;
  onlineRiders: number;
}

export function DashboardHome() {
  const navigate = useNavigate();
  const { token } = antdTheme.useToken();
  const [stats, setStats] = useState<AdminStatistics | null>(null);
  const [pendingRiders, setPendingRiders] = useState<AdminRiderSummary[]>([]);
  const [activeRides, setActiveRides] = useState<ActiveRide[]>([]);
  const [rideTrends, setRideTrends] = useState<RideTrendPoint[]>([]);
  const [registrationTrends, setRegistrationTrends] = useState<RegistrationTrendPoint[]>([]);
  const [riderStatus, setRiderStatus] = useState<RiderStatusCount[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      apiClient.get<ApiResponse<AdminStatistics>>('/admin/statistics'),
      fetchPendingRiders(0, 5),
      fetchActiveRides(),
      fetchRideTrends(30),
      fetchRegistrationTrends(8),
      fetchRiderStatusCounts(),
    ])
      .then(([statsRes, pendingRes, activeRes, rideTrendsRes, regTrendsRes, riderStatusRes]) => {
        setStats(statsRes.data.data);
        setPendingRiders(pendingRes.content);
        setActiveRides(activeRes);
        setRideTrends(rideTrendsRes);
        setRegistrationTrends(regTrendsRes);
        setRiderStatus(riderStatusRes);
      })
      .catch(() => setError('Failed to load dashboard data.'))
      .finally(() => setLoading(false));
  }, []);

  if (error) return <Alert type="error" message={error} showIcon style={{ marginTop: 32 }} />;

  const statCards = [
    { title: 'Total Riders', value: stats?.totalRiders ?? 0, icon: <TeamOutlined />, color: SAFERIDE_COLORS.primary, path: '/riders' },
    { title: 'Total Customers', value: stats?.totalCustomers ?? 0, icon: <UserOutlined />, color: token.colorText, path: '/' },
    { title: 'Pending Verification', value: stats?.pendingVerification ?? 0, icon: <ClockCircleOutlined />, color: SAFERIDE_COLORS.warning, path: '/riders/pending' },
    { title: 'Approved Riders', value: stats?.approvedRiders ?? 0, icon: <CheckCircleOutlined />, color: SAFERIDE_COLORS.primaryContainer, path: '/riders?status=APPROVED' },
    { title: 'Online Now', value: stats?.onlineRiders ?? 0, icon: <Badge status="processing" />, color: SAFERIDE_COLORS.primaryContainer, path: '/rides/active' },
  ];

  return (
    <div>
      <Space orientation="vertical" size={24} style={{ width: '100%' }}>
        <div>
          <Typography.Title level={3} style={{ marginBottom: 4 }}>Dashboard</Typography.Title>
          <Typography.Text type="secondary">Platform health and real-time activity overview.</Typography.Text>
        </div>

        <QuickActionBar />

        {loading && !stats ? (
          <Row gutter={[16, 16]}>
            {[1, 2, 3, 4, 5].map((i) => (
              <Col xs={24} sm={12} md={8} lg={4} key={i}>
                <Card><Skeleton active paragraph={{ rows: 1 }} /></Card>
              </Col>
            ))}
          </Row>
        ) : (
          <Row gutter={[16, 16]}>
            {statCards.map((card) => (
              <Col xs={24} sm={12} md={8} lg={4} key={card.title}>
                <Card hoverable onClick={() => navigate(card.path)} style={{ borderRadius: 16 }} styles={{ body: { padding: 16 } }}>
                  <Space orientation="vertical" size={4} style={{ width: '100%' }}>
                    <Space align="center" size={8}>
                      <span style={{ color: card.color, fontSize: 20 }}>{card.icon}</span>
                      <Typography.Text type="secondary" style={{ fontSize: 12, fontWeight: 500 }}>{card.title}</Typography.Text>
                    </Space>
                    <Statistic value={card.value} styles={{ content: { fontSize: 28, fontWeight: 700 } }} />
                  </Space>
                </Card>
              </Col>
            ))}
          </Row>
        )}

        <Row gutter={[16, 16]}>
          <Col xs={24} md={8}><SystemHealthWidget /></Col>
          <Col xs={24} md={8}><CurrentLoadIndicator activeRides={activeRides.length} onlineRiders={stats?.onlineRiders ?? 0} /></Col>
          <Col xs={24} md={8}><RecentErrorsFeed /></Col>
        </Row>

        <SafetyAlertsFeed />

        <Row gutter={[16, 16]}>
          <Col xs={24} lg={12}>
            <Card title="Recent Pending Riders" extra={<Button type="link" onClick={() => navigate('/riders/pending')}>View all</Button>} style={{ borderRadius: 16 }}>
              {loading ? <Skeleton active paragraph={{ rows: 5 }} /> : pendingRiders.length === 0 ? <Typography.Text type="secondary">No pending riders.</Typography.Text> : (
                <List
                  dataSource={pendingRiders}
                  renderItem={(rider) => (
                    <List.Item key={rider.riderId} style={{ cursor: 'pointer' }} onClick={() => navigate(`/riders/pending?selected=${rider.riderId}`)}>
                      <List.Item.Meta
                        avatar={<Avatar style={{ backgroundColor: SAFERIDE_COLORS.primaryContainer }}>{rider.fullName[0]}</Avatar>}
                        title={rider.fullName}
                        description={
                          <Space orientation="vertical" size={0}>
                            <span style={{ fontSize: 12 }}>{rider.email}</span>
                            <span style={{ fontSize: 12, color: token.colorTextTertiary }}>{new Date(rider.submittedAt).toLocaleDateString()}</span>
                          </Space>
                        }
                      />
                      <Tag color="gold">Pending</Tag>
                    </List.Item>
                  )}
                />
              )}
            </Card>
          </Col>
          <Col xs={24} lg={12}>
            <Card title="Active Rides Now" extra={<Button type="link" onClick={() => navigate('/rides/active')}>View all</Button>} style={{ borderRadius: 16 }}>
              {loading ? <Skeleton active paragraph={{ rows: 5 }} /> : activeRides.length === 0 ? <Typography.Text type="secondary">No active rides.</Typography.Text> : (
                <List
                  dataSource={activeRides}
                  renderItem={(ride) => (
                    <List.Item key={ride.id}>
                      <List.Item.Meta
                        avatar={<Avatar icon={<CarOutlined />} style={{ backgroundColor: SAFERIDE_COLORS.siderBg }} />}
                        title={ride.customerName}
                        description={
                          <Space orientation="vertical" size={0}>
                            <span style={{ fontSize: 12 }}><EnvironmentOutlined style={{ marginRight: 4 }} />{ride.pickupAddress ?? 'Unknown pickup'}</span>
                            <span style={{ fontSize: 12, color: token.colorTextTertiary }}>{new Date(ride.createdAt).toLocaleTimeString()}</span>
                          </Space>
                        }
                      />
                      <Tag color="blue">{ride.status}</Tag>
                    </List.Item>
                  )}
                />
              )}
            </Card>
          </Col>
        </Row>

        <DashboardAnalytics
          rideTrends={rideTrends}
          registrationTrends={registrationTrends}
          riderStatus={riderStatus}
          pendingRiders={pendingRiders}
          activeRides={activeRides}
          loading={loading}
          error={error}
        />
      </Space>
    </div>
  );
}
