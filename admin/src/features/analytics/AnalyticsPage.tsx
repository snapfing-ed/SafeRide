import { useState } from 'react';
import { Card, Row, Col, Space, Typography, Select, Button } from 'antd';
import { DownloadOutlined } from '@ant-design/icons';
import { RideTrendsChart } from './components/RideTrendsChart';
import { RegistrationTrendsChart } from './components/RegistrationTrendsChart';
import { RiderStatusChart } from './components/RiderStatusChart';
import { RevenueTrendsChart } from './components/RevenueTrendsChart';
import { RiderHotspotHeatmap } from './components/RiderHotspotHeatmap';

const RANGE_TO_DAYS: Record<string, number> = {
  last7: 7,
  last30: 30,
  last90: 90,
};

const RANGE_TO_WEEKS: Record<string, number> = {
  last7: 4,
  last30: 8,
  last90: 12,
};

export function AnalyticsPage() {
  const [dateRange, setDateRange] = useState('last30');
  const [region, setRegion] = useState('all');

  const days = RANGE_TO_DAYS[dateRange] ?? 30;
  const weeks = RANGE_TO_WEEKS[dateRange] ?? 8;

  return (
    <Space orientation="vertical" size={24} style={{ width: '100%' }}>
      <div>
        <Typography.Title level={3}>Analytics & Trends</Typography.Title>
        <Typography.Text type="secondary">
          Deep dive into platform performance, rider behaviour, and spatial distribution.
        </Typography.Text>
      </div>

      <Card style={{ borderRadius: 12, border: '1px solid #e0e3e5' }}>
        <Space wrap size={12} style={{ marginBottom: 16 }}>
          <Select
            value={dateRange}
            onChange={setDateRange}
            style={{ width: 180 }}
            options={[
              { value: 'last7', label: 'Last 7 days' },
              { value: 'last30', label: 'Last 30 days' },
              { value: 'last90', label: 'Last 90 days' },
            ]}
          />
          <Select
            value={region}
            onChange={setRegion}
            style={{ width: 180 }}
            disabled
            options={[
              { value: 'all', label: 'All Regions' },
              { value: 'lusaka', label: 'Lusaka' },
              { value: 'copperbelt', label: 'Copperbelt' },
            ]}
          />
          <Button icon={<DownloadOutlined />} disabled>Export CSV</Button>
        </Space>

        <Row gutter={[16, 16]}>
          <Col xs={24} lg={12}>
            <RideTrendsChart days={days} />
          </Col>
          <Col xs={24} lg={12}>
            <RevenueTrendsChart days={days} />
          </Col>
          <Col xs={24} lg={12}>
            <RegistrationTrendsChart weeks={weeks} />
          </Col>
          <Col xs={24} lg={12}>
            <RiderStatusChart />
          </Col>
          <Col xs={24}>
            <RiderHotspotHeatmap />
          </Col>
        </Row>
      </Card>
    </Space>
  );
}
