import { useState } from 'react';
import { Card, Descriptions, Button, Space, Popconfirm, message, Empty, Row, Col } from 'antd';
import { CheckOutlined, StopOutlined } from '@ant-design/icons';
import type { AdminRiderDetail } from '../types';
import { RiderStatusBadge } from './RiderStatusBadge';
import { AuthenticatedImage } from './AuthenticatedImage';
import { RejectReasonModal } from './RejectReasonModal';
import { approveRider, rejectRider } from '../ridersApi';

interface Props {
  rider: AdminRiderDetail | null;
  loading: boolean;
  onActionComplete: () => void; // re-fetch list + detail after approve/reject
}

export function RiderDetailPanel({ rider, loading, onActionComplete }: Props) {
  const [rejectModalOpen, setRejectModalOpen] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);

  if (!rider && !loading) {
    return (
      <Card style={{ height: '100%' }}>
        <Empty description="Select a rider to review" style={{ marginTop: 60 }} />
      </Card>
    );
  }
  if (!rider) return <Card loading style={{ height: '100%' }} />;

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
    <Card style={{ height: '100%' }} bodyStyle={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <div style={{ marginBottom: 16 }}>
        <Space align="center" style={{ marginBottom: 8 }}>
          <h3 style={{ margin: 0 }}>{rider.fullName}</h3>
          <RiderStatusBadge status={rider.verificationStatus} />
        </Space>
        <Descriptions column={1} size="small">
          <Descriptions.Item label="Email">{rider.email}</Descriptions.Item>
          <Descriptions.Item label="Phone">{rider.phoneNumber}</Descriptions.Item>
          <Descriptions.Item label="License #">{rider.licenseNumber}</Descriptions.Item>
          {rider.rejectionReason && (
            <Descriptions.Item label="Rejection reason">{rider.rejectionReason}</Descriptions.Item>
          )}
        </Descriptions>
      </div>

      <div style={{ flex: 1, overflowY: 'auto' }}>
        <h4>Documents</h4>
        {rider.documents.length === 0 ? (
          <Empty description="No documents uploaded" />
        ) : (
          <Row gutter={[12, 12]}>
            {rider.documents.map((doc) => (
              <Col span={12} key={doc.documentId}>
                <Card
                  size="small"
                  title={doc.documentType.replace(/_/g, ' ')}
                  extra={<span style={{ fontSize: 12 }}>{doc.status}</span>}
                >
                  <AuthenticatedImage fileUrl={doc.fileUrl} alt={doc.documentType} />
                </Card>
              </Col>
            ))}
          </Row>
        )}
      </div>

      {rider.verificationStatus === 'PENDING' && (
        <Space style={{ marginTop: 16 }}>
          <Popconfirm
            title="Approve this rider?"
            description="They will become visible to customers immediately."
            onConfirm={handleApprove}
            okText="Approve"
          >
            <Button type="primary" icon={<CheckOutlined />} loading={actionLoading}>
              Approve Rider
            </Button>
          </Popconfirm>
          <Button danger icon={<StopOutlined />} onClick={() => setRejectModalOpen(true)}>
            Reject with Reason
          </Button>
        </Space>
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
