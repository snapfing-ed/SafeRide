import { Card, Progress, Typography, Space, Statistic } from 'antd';
import { CarOutlined } from '@ant-design/icons';

interface Props {
  activeRides: number;
  onlineRiders: number;
  threshold?: number;
}

export function CurrentLoadIndicator({ activeRides, onlineRiders, threshold = 50 }: Props) {
  const percent = Math.min(Math.round((activeRides / threshold) * 100), 100);
  const isHigh = activeRides > threshold * 0.8;

  return (
    <Card title="Current Load" variant="outlined" style={{ borderRadius: 12, border: '1px solid #e0e3e5', height: '100%' }}>
      <Space orientation="vertical" size={8} style={{ width: '100%' }}>
        <Statistic title="Active Rides" value={activeRides} prefix={<CarOutlined />} styles={{ content: { fontSize: 24, fontWeight: 700 } }} />
        <Progress percent={percent} strokeColor={isHigh ? '#D97706' : '#0D7C4B'} railColor="#e0e3e5" format={(p) => `${p}% capacity`} />
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>{onlineRiders} riders currently online</Typography.Text>
        {isHigh && <Typography.Text type="warning" style={{ fontSize: 12 }}>⚠ High load — consider onboarding more riders.</Typography.Text>}
      </Space>
    </Card>
  );
}


