import { Card, Alert } from 'antd';

export function RecentErrorsFeed() {
  return (
    <Card title="Recent Errors" variant="outlined" style={{ borderRadius: 12, border: '1px solid #e0e3e5', height: '100%' }}>
      <Alert
        type="info"
        title="Error/audit logging is not built yet."
        description="There's no backend table for system errors or admin action history yet. This is a separate observability feature, not part of the current analytics work — flagged as a backlog item rather than faked here."
        showIcon
      />
    </Card>
  );
}



