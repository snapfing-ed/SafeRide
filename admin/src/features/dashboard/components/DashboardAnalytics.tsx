import { Card, Row, Col, Tabs, List, Tag, Avatar, Space, Typography, Skeleton, Alert } from 'antd';
import {
  LineChart, Line, BarChart, Bar, PieChart, Pie, Cell,
  XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer,
} from 'recharts';
import {
  UserSwitchOutlined, CarOutlined, WarningOutlined, EnvironmentOutlined,
} from '@ant-design/icons';
import type { RideTrendPoint, RegistrationTrendPoint, RiderStatusCount } from '../../analytics/types';
import type { AdminRiderSummary } from '../../riders/types';
import type { ActiveRide } from '../../rides/types';

const COLORS: Record<string, string> = {
  APPROVED: '#0D7C4B',
  PENDING: '#D97706',
  REJECTED: '#BA1A1A',
  SUSPENDED: '#6E7A70',
};

interface Props {
  rideTrends: RideTrendPoint[];
  registrationTrends: RegistrationTrendPoint[];
  riderStatus: RiderStatusCount[];
  pendingRiders: AdminRiderSummary[];
  activeRides: ActiveRide[];
  loading: boolean;
  error: string | null;
}

export function DashboardAnalytics({ rideTrends, registrationTrends, riderStatus, pendingRiders, activeRides, loading, error }: Props) {
  const statusChartData = riderStatus.map((d) => ({ name: d.status, value: d.count }));
  const hasStatusData = statusChartData.some((d) => d.value > 0);

  return (
    <div>
      <Row gutter={[16, 16]}>
        <Col xs={24} lg={8}>
          <Card title="Ride Trends (Last 30 Days)" variant="outlined" style={{ borderRadius: 12, border: '1px solid #e0e3e5' }}>
            {loading ? <Skeleton active paragraph={{ rows: 5 }} /> : error ? <Alert type="error" message={error} showIcon /> : (
              <ResponsiveContainer width="100%" height={240}>
                <LineChart data={rideTrends} margin={{ top: 5, right: 20, left: 0, bottom: 5 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e0e3e5" />
                  <XAxis dataKey="day" fontSize={12} />
                  <YAxis fontSize={12} />
                  <Tooltip />
                  <Line type="monotone" dataKey="rideCount" name="Rides" stroke="#0D7C4B" strokeWidth={2} dot={{ r: 3 }} activeDot={{ r: 5 }} />
                </LineChart>
              </ResponsiveContainer>
            )}
          </Card>
        </Col>

        <Col xs={24} lg={8}>
          <Card title="Registrations (Last 8 Weeks)" variant="outlined" style={{ borderRadius: 12, border: '1px solid #e0e3e5' }}>
            {loading ? <Skeleton active paragraph={{ rows: 5 }} /> : error ? <Alert type="error" message={error} showIcon /> : (
              <ResponsiveContainer width="100%" height={240}>
                <BarChart data={registrationTrends} margin={{ top: 5, right: 20, left: 0, bottom: 5 }}>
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
        </Col>

        <Col xs={24} lg={8}>
          <Card title="Rider Status Breakdown" variant="outlined" style={{ borderRadius: 12, border: '1px solid #e0e3e5' }}>
            {loading ? <Skeleton active paragraph={{ rows: 5 }} /> : error ? <Alert type="error" message={error} showIcon /> : !hasStatusData ? <Alert type="info" title="No rider status data yet." showIcon /> : (
              <ResponsiveContainer width="100%" height={240}>
                <PieChart>
                  <Pie data={statusChartData} cx="50%" cy="50%" innerRadius={60} outerRadius={80} paddingAngle={5} dataKey="value">
                    {statusChartData.map((entry) => (
                      <Cell key={entry.name} fill={COLORS[entry.name] ?? '#8c8c8c'} />
                    ))}
                  </Pie>
                  <Tooltip />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            )}
          </Card>
        </Col>
      </Row>

      <Card title="Recent Activity" variant="outlined" style={{ borderRadius: 12, border: '1px solid #e0e3e5', marginTop: 16 }}>
        <Tabs
          defaultActiveKey="pending"
          items={[
            {
              key: 'pending',
              label: <Space><UserSwitchOutlined /> Pending Riders</Space>,
              children: loading ? <Skeleton active paragraph={{ rows: 3 }} /> : pendingRiders.length === 0 ? <Typography.Text type="secondary">No pending riders.</Typography.Text> : (
                <List
                  dataSource={pendingRiders}
                  renderItem={(item) => (
                    <List.Item key={item.riderId} style={{ padding: '12px 0' }}>
                      <List.Item.Meta avatar={<Avatar style={{ backgroundColor: '#0D7C4B' }}>{item.fullName[0]}</Avatar>} title={item.fullName} description={item.email} />
                      <Typography.Text type="secondary" style={{ fontSize: 12 }}>{new Date(item.submittedAt).toLocaleDateString()}</Typography.Text>
                    </List.Item>
                  )}
                />
              ),
            },
            {
              key: 'activeRides',
              label: <Space><CarOutlined /> Active Rides</Space>,
              children: loading ? <Skeleton active paragraph={{ rows: 3 }} /> : activeRides.length === 0 ? <Typography.Text type="secondary">No active rides right now.</Typography.Text> : (
                <List
                  dataSource={activeRides}
                  renderItem={(item) => (
                    <List.Item key={item.id} style={{ padding: '12px 0' }}>
                      <List.Item.Meta avatar={<Avatar style={{ backgroundColor: '#1E293B' }} icon={<CarOutlined />} />} title={item.customerName} description={<span style={{ fontSize: 12 }}><EnvironmentOutlined style={{ marginRight: 4 }} />{item.pickupAddress ?? 'Unknown pickup'}</span>} />
                      <Space orientation="vertical" align="end" size={0}>
                        <Tag color="blue">{item.status}</Tag>
                        <Typography.Text type="secondary" style={{ fontSize: 12 }}>{new Date(item.createdAt).toLocaleTimeString()}</Typography.Text>
                      </Space>
                    </List.Item>
                  )}
                />
              ),
            },
            {
              key: 'incidents',
              label: <Space><WarningOutlined /> Open Incidents</Space>,
              children: <Alert type="info" title="Incident reporting is not wired up yet." description="This tab will show real open incidents once the incident management backend is built (Week 19 Day 4)." showIcon />,
            },
          ]}
        />
      </Card>
    </div>
  );
}



