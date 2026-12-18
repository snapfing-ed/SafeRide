import { Descriptions, Card, Empty, Space } from 'antd';
import { CarOutlined } from '@ant-design/icons';
import type { AdminRiderDetail } from '../types';

export function RiderProfileTab({ rider }: { rider: AdminRiderDetail }) {
  const hasVehicle = rider.vehicleMake != null;

  return (
    <div>
      <Descriptions column={1} bordered size="small" title="Personal Information">
        <Descriptions.Item label="Full Name">{rider.fullName}</Descriptions.Item>
        <Descriptions.Item label="Email">{rider.email}</Descriptions.Item>
        <Descriptions.Item label="Phone Number">{rider.phoneNumber}</Descriptions.Item>
        <Descriptions.Item label="License Number">{rider.licenseNumber}</Descriptions.Item>
        {rider.rejectionReason && (
          <Descriptions.Item label="Rejection Reason">{rider.rejectionReason}</Descriptions.Item>
        )}
      </Descriptions>

      <Card
        title={
          <Space>
            <CarOutlined style={{ color: '#006139' }} />
            Vehicle Details
          </Space>
        }
        size="small"
        style={{ marginTop: 16 }}
      >
        {hasVehicle ? (
          <Descriptions column={1} size="small">
            <Descriptions.Item label="Vehicle">
              {rider.vehicleMake} {rider.vehicleModel}
              {rider.vehicleYear ? ` (${rider.vehicleYear})` : ''}
            </Descriptions.Item>
            <Descriptions.Item label="Color">{rider.vehicleColor}</Descriptions.Item>
            <Descriptions.Item label="Plate Number">{rider.vehiclePlateNumber}</Descriptions.Item>
          </Descriptions>
        ) : (
          <Empty description="No vehicle on file" image={Empty.PRESENTED_IMAGE_SIMPLE} />
        )}
      </Card>
    </div>
  );
}

