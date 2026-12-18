import { Modal, Form, Input } from 'antd';

interface Props {
  open: boolean;
  onCancel: () => void;
  onConfirm: (reason: string) => void;
  confirmLoading: boolean;
}

export function RejectReasonModal({ open, onCancel, onConfirm, confirmLoading }: Props) {
  const [form] = Form.useForm();

  const handleOk = () => {
    form.validateFields().then((values) => {
      onConfirm(values.reason);
      form.resetFields();
    });
  };

  return (
    <Modal
      title="Reject Rider"
      open={open}
      onCancel={onCancel}
      onOk={handleOk}
      confirmLoading={confirmLoading}
      okText="Reject"
      okButtonProps={{ danger: true }}
    >
      <Form form={form} layout="vertical">
        <Form.Item
          name="reason"
          label="Rejection reason"
          rules={[{ required: true, message: 'A reason is required' }]}
        >
          <Input.TextArea rows={4} placeholder="e.g. Blurry license photo, expired document..." />
        </Form.Item>
      </Form>
    </Modal>
  );
}

