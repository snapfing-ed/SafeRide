import { Descriptions } from 'antd';
import type { AdminRiderDetail } from '../types';

export function RiderProfileTab({ rider }: { rider: AdminRiderDetail }) {
  return (
    <Descriptions column={1} bordered size="small">
      <Descriptions.Item label="Full Name">{rider.fullName}</Descriptions.Item>
      <Descriptions.Item label="Email">{rider.email}</Descriptions.Item>
      <Descriptions.Item label="Phone Number">{rider.phoneNumber}</Descriptions.Item>
      <Descriptions.Item label="License Number">{rider.licenseNumber}</Descriptions.Item>
      {rider.rejectionReason && (
        <Descriptions.Item label="Rejection Reason">{rider.rejectionReason}</Descriptions.Item>
      )}
    </Descriptions>
  );
}
