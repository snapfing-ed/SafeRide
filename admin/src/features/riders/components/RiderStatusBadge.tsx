import { Tag } from 'antd';
import type { VerificationStatus } from '../types';

const STATUS_CONFIG: Record<VerificationStatus, { color: string; label: string }> = {
  BASIC_PENDING: { color: 'blue', label: 'Basic Pending' },
  ONBOARDING: { color: 'cyan', label: 'Onboarding' },
  PENDING: { color: 'gold', label: 'Pending Review' },
  APPROVED: { color: 'green', label: 'Approved' },
  REJECTED: { color: 'red', label: 'Rejected' },
  SUSPENDED: { color: 'volcano', label: 'Suspended' },
};

export function RiderStatusBadge({ status }: { status: VerificationStatus }) {
  const config = STATUS_CONFIG[status] ?? { color: 'default', label: status };
  return <Tag color={config.color}>{config.label}</Tag>;
}