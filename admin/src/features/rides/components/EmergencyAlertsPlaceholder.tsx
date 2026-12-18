import { Card, Space } from 'antd';
import { WarningOutlined } from '@ant-design/icons';

export function EmergencyAlertsPlaceholder() {
  return (
    <Card
      style={{ background: '#fff1f0', border: '1px solid #ffccc7', marginBottom: 16 }}
      size="small"
    >
      <Space>
        <WarningOutlined style={{ color: '#ba1a1a', fontSize: 20 }} />
        <div>
          <div style={{ fontWeight: 700, color: '#ba1a1a' }}>Emergency Alerts</div>
          <div style={{ fontSize: 12, color: '#8c8c8c' }}>
            Not yet available — incident reporting is planned for a future update.
          </div>
        </div>
      </Space>
    </Card>
  );
}

