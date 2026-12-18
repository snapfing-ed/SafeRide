import { Tag } from 'antd';
import type { RideStatus } from '../types';

const STATUS_CONFIG: Record<RideStatus, { color: string; label: string }> = {
  REQUESTED: { color: 'default', label: 'Requested' },
  ACCEPTED: { color: 'blue', label: 'Accepted' },
  IN_PROGRESS: { color: 'processing', label: 'On Route' },
  COMPLETED: { color: 'green', label: 'Completed' },
  CANCELLED: { color: 'red', label: 'Cancelled' },
  EXPIRED: { color: 'default', label: 'Expired' },
};

export function RideStatusBadge({ status }: { status: RideStatus }) {
  const config = STATUS_CONFIG[status];
  return <Tag color={config.color}>{config.label}</Tag>;
}

