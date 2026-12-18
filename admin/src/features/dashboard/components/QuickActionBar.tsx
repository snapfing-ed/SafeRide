import { Card, Button, Space, Typography } from 'antd';
import { UserSwitchOutlined, CarOutlined, EnvironmentOutlined, WarningOutlined } from '@ant-design/icons';
import { useNavigate } from 'react-router-dom';

export function QuickActionBar() {
  const navigate = useNavigate();

  const actions = [
    { label: 'Verify Next Rider', icon: <UserSwitchOutlined />, path: '/riders/pending', type: 'primary' as const },
    { label: 'View Active Rides', icon: <CarOutlined />, path: '/rides/active', type: 'default' as const },
    { label: 'Rider Management', icon: <EnvironmentOutlined />, path: '/riders', type: 'default' as const },
    { label: 'Safety Alert', icon: <WarningOutlined />, path: '/incidents', type: 'default' as const, danger: true },
  ];

  return (
    <Card title="Quick Actions" variant="outlined" style={{ borderRadius: 12, border: '1px solid #e0e3e5' }}>
      <Space wrap size={8}>
        {actions.map((action) => (
          <Button key={action.label} type={action.type} danger={action.danger} icon={action.icon} onClick={() => navigate(action.path)} style={{ borderRadius: 8 }}>
            {action.label}
          </Button>
        ))}
      </Space>
      <Typography.Text type="secondary" style={{ display: 'block', marginTop: 12, fontSize: 11 }}>
        Shortcuts to the most common operational tasks.
      </Typography.Text>
    </Card>
  );
}



