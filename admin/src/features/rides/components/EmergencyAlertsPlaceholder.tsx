import { Card, Space, theme as antdTheme } from 'antd';
import { WarningOutlined } from '@ant-design/icons';
import { SAFERIDE_COLORS } from '../../../core/theme/safeRideTheme';

export function EmergencyAlertsPlaceholder() {
  const { token } = antdTheme.useToken();

  return (
    <Card
      style={{
        background: token.colorErrorBg,
        border: `1px solid ${token.colorErrorBorder}`,
        borderRadius: 12,
        marginBottom: 16,
      }}
      size="small"
    >
      <Space>
        <WarningOutlined style={{ color: SAFERIDE_COLORS.error, fontSize: 20 }} />
        <div>
          <div style={{ fontWeight: 700, color: SAFERIDE_COLORS.error }}>Emergency Alerts</div>
          <div style={{ fontSize: 12, color: token.colorTextSecondary }}>
            Not yet available — incident reporting is planned for a future update.
          </div>
        </div>
      </Space>
    </Card>
  );
}
