import { useEffect, useState } from 'react';
import { Drawer, Space, Button, message, Popconfirm, Tabs, Spin, Avatar } from 'antd';
import { StopOutlined, CheckCircleOutlined, UserOutlined } from '@ant-design/icons';
import type { AdminRiderDetail } from '../types';
import { fetchRiderDetail, suspendRider, activateRider, approveRider, fetchDocumentBlobUrl } from '../ridersApi';
import { RiderStatusBadge } from './RiderStatusBadge';
import { RiderProfileTab } from './RiderProfileTab';
import { RiderDocumentsTab } from './RiderDocumentsTab';
import { RiderRideHistoryTab } from './RiderRideHistoryTab';
import { SuspendReasonModal } from './SuspendReasonModal';

interface Props {
  riderId: string | null;
  onClose: () => void;
  onActionComplete: () => void; // refresh the parent table list
}

export function RiderDetailDrawer({ riderId, onClose, onActionComplete }: Props) {
  const [rider, setRider] = useState<AdminRiderDetail | null>(null);
  const [loading, setLoading] = useState(false);
  const [suspendModalOpen, setSuspendModalOpen] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);
  const [avatarUrl, setAvatarUrl] = useState<string | null>(null);

  useEffect(() => {
    if (!riderId) return;
    setLoading(true);
    setRider(null);
    setAvatarUrl(null);
    fetchRiderDetail(riderId).then(setRider).finally(() => setLoading(false));
  }, [riderId]);

  // Pull the PROFILE_PHOTO document (if any) as an authenticated blob to use
  // as the drawer header avatar, same pattern AuthenticatedImage uses for
  // the Documents tab grid.
  useEffect(() => {
    if (!rider) return;
    const photoDoc = rider.documents.find((d) => d.documentType === 'PROFILE_PHOTO');
    if (!photoDoc) return;

    let currentUrl: string | null = null;
    fetchDocumentBlobUrl(photoDoc.fileUrl).then((url) => {
      currentUrl = url;
      setAvatarUrl(url);
    });

    return () => {
      if (currentUrl) URL.revokeObjectURL(currentUrl);
    };
  }, [rider]);

  const handleSuspend = async (reason: string) => {
    if (!rider) return;
    setActionLoading(true);
    try {
      await suspendRider(rider.riderId, reason);
      message.success('Rider suspended.');
      setSuspendModalOpen(false);
      const refreshed = await fetchRiderDetail(rider.riderId);
      setRider(refreshed);
      onActionComplete();
    } catch {
      message.error('Failed to suspend rider.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleActivate = async () => {
    if (!rider) return;
    setActionLoading(true);
    try {
      await activateRider(rider.riderId);
      message.success('Rider reactivated.');
      const refreshed = await fetchRiderDetail(rider.riderId);
      setRider(refreshed);
      onActionComplete();
    } catch {
      message.error('Failed to reactivate rider.');
    } finally {
      setActionLoading(false);
    }
  };

  // Rejected riders may resubmit or be manually cleared by an admin who
  // has re-checked their documents outside the normal pending queue --
  // e.g. after a phone call confirming the rejection was a mistake.
  // Reuses the same approveRider() call PendingRidersPage uses.
  const handleApprove = async () => {
    if (!rider) return;
    setActionLoading(true);
    try {
      await approveRider(rider.riderId);
      message.success('Rider approved.');
      const refreshed = await fetchRiderDetail(rider.riderId);
      setRider(refreshed);
      onActionComplete();
    } catch {
      message.error('Failed to approve rider.');
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <Drawer
      open={!!riderId}
      onClose={onClose}
      width={480}
      title={
        rider ? (
          <Space align="center">
            <Avatar size={48} src={avatarUrl} icon={<UserOutlined />} />
            <Space direction="vertical" size={0}>
              <Space align="center">
                <span style={{ fontSize: 18, fontWeight: 700 }}>{rider.fullName}</span>
                <RiderStatusBadge status={rider.verificationStatus} />
              </Space>
              <span style={{ fontSize: 12, color: '#8c8c8c' }}>ID: {rider.riderId.slice(0, 8)}</span>
            </Space>
          </Space>
        ) : (
          'Loading...'
        )
      }
    >
      {loading || !rider ? (
        <Spin style={{ display: 'block', margin: '60px auto' }} />
      ) : (
        <>
          <Space style={{ marginBottom: 16, width: '100%' }}>
            {rider.verificationStatus === 'SUSPENDED' ? (
              <Popconfirm title="Reactivate this rider?" onConfirm={handleActivate} okText="Activate">
                <Button type="primary" icon={<CheckCircleOutlined />} loading={actionLoading}>
                  Activate Rider
                </Button>
              </Popconfirm>
            ) : rider.verificationStatus === 'APPROVED' ? (
              <Button danger icon={<StopOutlined />} onClick={() => setSuspendModalOpen(true)}>
                Suspend Rider
              </Button>
            ) : (
              rider.verificationStatus === 'REJECTED' && (
                <Popconfirm title="Approve this rider despite the earlier rejection?" onConfirm={handleApprove} okText="Approve">
                  <Button type="primary" icon={<CheckCircleOutlined />} loading={actionLoading}>
                    Approve Rider
                  </Button>
                </Popconfirm>
              )
            )}
          </Space>

          <Tabs
            items={[
              { key: 'profile', label: 'Profile', children: <RiderProfileTab rider={rider} /> },
              { key: 'documents', label: 'Documents', children: <RiderDocumentsTab documents={rider.documents} /> },
              { key: 'history', label: 'Ride History', children: <RiderRideHistoryTab riderId={rider.riderId} /> },
            ]}
          />
        </>
      )}

      <SuspendReasonModal
        open={suspendModalOpen}
        riderName={rider?.fullName ?? ''}
        onCancel={() => setSuspendModalOpen(false)}
        onConfirm={handleSuspend}
        confirmLoading={actionLoading}
      />
    </Drawer>
  );
}


