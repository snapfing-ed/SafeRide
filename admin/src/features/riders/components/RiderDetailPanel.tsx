import { useState } from 'react';
import {
  Card,
  Descriptions,
  Button,
  Space,
  Popconfirm,
  message,
  Empty,
  Row,
  Col,
  Avatar,
  theme as antdTheme,
} from 'antd';
import { CheckOutlined, StopOutlined, UserOutlined } from '@ant-design/icons';
import type { AdminRiderDetail } from '../types';
import { RiderStatusBadge } from './RiderStatusBadge';
import { AuthenticatedImage } from './AuthenticatedImage';
import { RejectReasonModal } from './RejectReasonModal';
import { approveRider, rejectRider } from '../ridersApi';
import { SAFERIDE_COLORS } from '../../../core/theme/safeRideTheme';

interface Props {
  rider: AdminRiderDetail | null;
  loading: boolean;
  onActionComplete: () => void;
}

export function RiderDetailPanel({ rider, loading, onActionComplete }: Props) {
  const { token } = antdTheme.useToken();
  const [rejectModalOpen, setRejectModalOpen] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);

  if (!rider && !loading) {
    return (
      <Card style={{ height: '100%', borderRadius: 16 }}>
        <Empty description="Select a rider to review" style={{ marginTop: 60 }} />
      </Card>
    );
  }
  if (!rider) return <Card loading style={{ height: '100%', borderRadius: 16 }} />;

  const handleApprove = async () => {
    setActionLoading(true);
    try {
      await approveRider(rider.riderId);
      message.success('Rider approved.');
      onActionComplete();
    } catch {
      message.error('Failed to approve rider.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleReject = async (reason: string) => {
    setActionLoading(true);
    try {
      await rejectRider(rider.riderId, reason);
      message.success('Rider rejected.');
      setRejectModalOpen(false);
      onActionComplete();
    } catch {
      message.error('Failed to reject rider.');
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <Card
      style={{
        height: '100%',
        borderRadius: 16,
        boxShadow: '0 10px 15px -3px rgba(0,0,0,0.02)',
        display: 'flex',
        flexDirection: 'column',
        overflow: 'hidden',
      }}
      styles={{ body: { display: 'flex', flexDirection: 'column', height: '100%', padding: 0 } }}
    >
      {/* Hero (avatar + name + status) */}
      <div
        style={{
          padding: 24,
          textAlign: 'center',
          borderBottom: `1px solid ${token.colorBorderSecondary}`,
          background: token.colorBgContainer,
        }}
      >
        <Avatar
          size={96}
          icon={<UserOutlined />}
          style={{ backgroundColor: SAFERIDE_COLORS.primaryContainer, marginBottom: 12 }}
        />
        <div style={{ fontSize: 20, fontWeight: 700, color: token.colorText }}>{rider.fullName}</div>
        <Space style={{ marginTop: 8 }}>
          <RiderStatusBadge status={rider.verificationStatus} />
        </Space>
        <div
          style={{
            fontSize: 12,
            color: token.colorTextTertiary,
            fontFamily: 'JetBrains Mono, monospace',
            marginTop: 4,
          }}
        >
          ID: {rider.riderId.slice(0, 8)}
        </div>
      </div>

      {/* Personal Information */}
      <div style={{ padding: 16, borderBottom: `1px solid ${token.colorBorderSecondary}` }}>
        <h4 style={{ marginBottom: 12, fontSize: 14, fontWeight: 600 }}>Personal Information</h4>
        <Descriptions column={1} size="small" colon={false}>
          <Descriptions.Item label="Email">{rider.email}</Descriptions.Item>
          <Descriptions.Item label="Phone">{rider.phoneNumber}</Descriptions.Item>
          <Descriptions.Item label="License #">{rider.licenseNumber || '—'}</Descriptions.Item>
          {rider.rejectionReason && (
            <Descriptions.Item label="Rejection Reason">
              <span style={{ color: SAFERIDE_COLORS.error }}>{rider.rejectionReason}</span>
            </Descriptions.Item>
          )}
        </Descriptions>
      </div>

      {/* Documents */}
      <div style={{ flex: 1, overflowY: 'auto', padding: 16 }}>
        <h4
          style={{
            marginBottom: 12,
            fontSize: 12,
            fontWeight: 600,
            color: token.colorTextSecondary,
            textTransform: 'uppercase',
            letterSpacing: '0.02em',
          }}
        >
          Documents &amp; Verification
        </h4>
        {rider.documents.length === 0 ? (
          <Empty description="No documents uploaded" />
        ) : (
          <Row gutter={[12, 12]}>
            {rider.documents.map((doc) => (
              <Col span={12} key={doc.documentId}>
                <Card
                  size="small"
                  title={<span style={{ fontSize: 13 }}>{doc.documentType.replace(/_/g, ' ')}</span>}
                  extra={<span style={{ fontSize: 12, color: token.colorTextTertiary }}>{doc.status}</span>}
                  style={{ borderRadius: 8 }}
                >
                  <AuthenticatedImage fileUrl={doc.fileUrl} alt={doc.documentType} />
                </Card>
              </Col>
            ))}
          </Row>
        )}
      </div>

      {/* Actions (BASIC_PENDING or PENDING) */}
      {(rider.verificationStatus === 'BASIC_PENDING' || rider.verificationStatus === 'PENDING') && (
        <div
          style={{
            padding: 16,
            borderTop: `1px solid ${token.colorBorderSecondary}`,
            display: 'flex',
            flexDirection: 'column',
            gap: 8,
          }}
        >
          <Popconfirm
            title={rider.verificationStatus === 'BASIC_PENDING' ? 'Pre-approve for onboarding?' : 'Approve this rider?'}
            description={rider.verificationStatus === 'BASIC_PENDING' ? 'They will unlock full document and vehicle submission.' : 'They will become visible to customers immediately.'}
            onConfirm={handleApprove}
            okText="Approve"
          >
            <Button type="primary" block icon={<CheckOutlined />} loading={actionLoading}>
              {rider.verificationStatus === 'BASIC_PENDING' ? 'Approve for Onboarding' : 'Approve Rider'}
            </Button>
          </Popconfirm>
          <Button danger block icon={<StopOutlined />} onClick={() => setRejectModalOpen(true)}>
            Reject with Reason
          </Button>
        </div>
      )}

      <RejectReasonModal
        open={rejectModalOpen}
        onCancel={() => setRejectModalOpen(false)}
        onConfirm={handleReject}
        confirmLoading={actionLoading}
      />
    </Card>
  );
}
