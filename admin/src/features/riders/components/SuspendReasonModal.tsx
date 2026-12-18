import { Modal, Form, Select, Input, theme as antdTheme } from 'antd';

interface Props {
  open: boolean;
  riderName: string;
  onCancel: () => void;
  onConfirm: (reason: string) => void;
  confirmLoading: boolean;
}

const SUSPEND_REASONS = [
  { value: 'Safety violation', label: 'Safety violation' },
  { value: 'Document expiry', label: 'Document expiry' },
  { value: 'Fraudulent activity', label: 'Fraudulent activity' },
  { value: 'Other', label: 'Other' },
];

export function SuspendReasonModal({ open, riderName, onCancel, onConfirm, confirmLoading }: Props) {
  const { token } = antdTheme.useToken();
  const [form] = Form.useForm();

  const handleOk = () => {
    form.validateFields().then((values) => {
      const fullReason = values.notes
        ? `${values.reasonCategory}: ${values.notes}`
        : values.reasonCategory;
      onConfirm(fullReason);
      form.resetFields();
    });
  };

  return (
    <Modal
      title={`Suspend Rider: ${riderName}`}
      open={open}
      onCancel={onCancel}
      onOk={handleOk}
      confirmLoading={confirmLoading}
      okText="Confirm Suspension"
      okButtonProps={{ danger: true }}
    >
      <p style={{ color: token.colorTextSecondary, marginBottom: 16 }}>
        This action will immediately disable the rider's access to the platform.
      </p>
      <Form form={form} layout="vertical">
        <Form.Item
          name="reasonCategory"
          label="Reason for suspension"
          rules={[{ required: true, message: 'Please select a reason' }]}
        >
          <Select placeholder="Select a reason..." options={SUSPEND_REASONS} />
        </Form.Item>
        <Form.Item name="notes" label="Additional notes">
          <Input.TextArea rows={3} placeholder="Provide context for this suspension..." />
        </Form.Item>
      </Form>
    </Modal>
  );
}
