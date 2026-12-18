import { useEffect, useState } from 'react';
import { Card, List, Tag, Typography, Space, Avatar, Skeleton, Alert } from 'antd';
import { WarningOutlined } from '@ant-design/icons';
import { fetchIncidents } from '../../incidents/incidentApi'; 
import type { IncidentReport } from '../../incidents/types';

export function SafetyAlertsFeed() {
  const [alerts, setAlerts] = useState<IncidentReport[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    // Fetch OPEN incidents and filter to HIGH/CRITICAL severity client-side.
    // Backend currently only supports status filtering, not severity.
    fetchIncidents(0, 20, 'OPEN')
      .then((res) => {
        const high = res.content.filter(
          (inc) => inc.severity === 'HIGH' || inc.severity === 'CRITICAL'
        );
        setAlerts(high.slice(0, 5));
      })
      .catch(() => setError('Failed to load safety alerts.'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <Card
      title="Safety Alerts"
      variant="outlined"
      style={{ borderRadius: 12, border: '1px solid #e0e3e5', height: '100%' }}
    >
      {loading ? (
        <Skeleton active paragraph={{ rows: 3 }} />
      ) : error ? (
        <Alert type="error" message={error} showIcon />
      ) : alerts.length === 0 ? (
        <Typography.Text type="secondary">No high‑severity open incidents.</Typography.Text>
      ) : (
        <List
          dataSource={alerts}
          renderItem={(alert) => (
            <List.Item key={alert.id} style={{ padding: '10px 0' }}>
              <List.Item.Meta
                avatar={<Avatar icon={<WarningOutlined />} style={{ backgroundColor: '#BA1A1A', color: '#fff' }} />}
                title={
                  <Space>
                    <span style={{ fontSize: 13, fontWeight: 600 }}>{alert.description}</span>
                    <Tag color="red" style={{ borderRadius: 9999, fontSize: 10 }}>{alert.severity}</Tag>
                  </Space>
                }
                description={
                  <Space orientation="vertical" size={0}>
                    <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                      {alert.incidentType.replace(/_/g, ' ')}
                    </Typography.Text>
                    <Typography.Text type="secondary" style={{ fontSize: 11, color: '#8c8c8c' }}>
                      {new Date(alert.createdAt).toLocaleString()}
                    </Typography.Text>
                  </Space>
                }
              />
            </List.Item>
          )}
        />
      )}
    </Card>
  );
}



