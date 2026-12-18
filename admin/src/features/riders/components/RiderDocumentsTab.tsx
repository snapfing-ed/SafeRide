import { Card, Row, Col, Empty } from 'antd';
import type { DocumentSummary } from '../types';
import { AuthenticatedImage } from './AuthenticatedImage';

export function RiderDocumentsTab({ documents }: { documents: DocumentSummary[] }) {
  if (documents.length === 0) {
    return <Empty description="No documents uploaded" style={{ marginTop: 40 }} />;
  }

  return (
    <Row gutter={[12, 12]}>
      {documents.map((doc) => (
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
  );
}

