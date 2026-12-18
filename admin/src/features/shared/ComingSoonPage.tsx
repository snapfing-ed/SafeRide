import { Result } from 'antd';
import { ToolOutlined } from '@ant-design/icons';

export function ComingSoonPage({ title }: { title: string }) {
  return (
    <Result
      icon={<ToolOutlined />}
      title={title}
      subTitle="This feature is planned for a future update."
    />
  );
}

