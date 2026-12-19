import { useEffect, useState } from 'react';
import { Card, Tag, Typography, Space, Skeleton } from 'antd';
import { CheckCircleFilled, CloseCircleFilled } from '@ant-design/icons';
import { apiClient } from '../../../core/api/apiClient';
import type { ApiResponse } from '../../../core/api/apiClient';

interface HealthResponse {
  version?: string;
  status?: string;
  service?: string;
  timestamp?: string;
}

export function SystemHealthWidget() {
  const [health, setHealth] = useState<HealthResponse | null>(null);
  const [isUp, setIsUp] = useState<boolean | null>(null);

  useEffect(() => {
    const checkHealth = () => {
      apiClient
        .get<ApiResponse<HealthResponse>>('/health')
        .then((res) => {
          setIsUp(true);
          setHealth(res.data.data ?? {});
        })
        .catch(() => {
          setIsUp(false);
          setHealth(null);
        });
    };

    checkHealth();
    const interval = setInterval(checkHealth, 30000);

    return () => clearInterval(interval);
  }, []);

  return (
    <Card title="System Health" variant="borderless" style={{ borderRadius: 12, border: '1px solid #e0e3e5' }}>
      {isUp === null ? (
        <Skeleton active paragraph={{ rows: 1 }} />
      ) : (
        <Space direction="vertical" size={4} style={{ width: '100%' }}>
          <Space align="center" size={8}>
            {isUp ? <CheckCircleFilled style={{ color: '#0D7C4B', fontSize: 18 }} /> : <CloseCircleFilled style={{ color: '#BA1A1A', fontSize: 18 }} />}
            <Typography.Text strong>{isUp ? 'API Operational' : 'API Unavailable'}</Typography.Text>
          </Space>
          {health?.version && <Typography.Text type="secondary" style={{ fontSize: 12 }}>Version: {health.version}</Typography.Text>}
          <Tag color={isUp ? 'green' : 'red'} style={{ borderRadius: 9999 }}>{isUp ? 'Healthy' : 'Down'}</Tag>
        </Space>
      )}
    </Card>
  );
}

