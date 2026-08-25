import { useEffect, useState, useCallback } from 'react';
import { Table, Row, Col, Typography, Tag } from 'antd';
import type { AdminRiderSummary, AdminRiderDetail } from './types';
import { fetchPendingRiders, fetchRiderDetail } from './ridersApi';
import { RiderStatusBadge } from './components/RiderStatusBadge';
import { RiderDetailPanel } from './components/RiderDetailPanel';

export function PendingRidersPage() {
  const [riders, setRiders] = useState<AdminRiderSummary[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);

  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [detail, setDetail] = useState<AdminRiderDetail | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const loadList = useCallback(() => {
    setLoading(true);
    fetchPendingRiders(page)
      .then((res) => {
        setRiders(res.content);
        setTotal(res.totalElements);
      })
      .finally(() => setLoading(false));
  }, [page]);

  useEffect(() => {
    loadList();
  }, [loadList]);

  const loadDetail = useCallback((riderId: string) => {
    setSelectedId(riderId);
    setDetailLoading(true);
    fetchRiderDetail(riderId)
      .then(setDetail)
      .finally(() => setDetailLoading(false));
  }, []);

  const handleActionComplete = () => {
    loadList();
    setSelectedId(null);
    setDetail(null);
  };

  const columns = [
    { title: 'Name', dataIndex: 'fullName', key: 'fullName' },
    {
      title: 'Date Applied',
      dataIndex: 'submittedAt',
      key: 'submittedAt',
      render: (val: string) => new Date(val).toLocaleString(),
    },
    { title: 'License #', dataIndex: 'licenseNumber', key: 'licenseNumber' },
    {
      title: 'Status',
      dataIndex: 'verificationStatus',
      key: 'verificationStatus',
      render: (status: AdminRiderSummary['verificationStatus']) => <RiderStatusBadge status={status} />,
    },
  ];

  return (
    <div>
      <Typography.Title level={3}>
        Rider Verification Queue <Tag color="gold">{total} Pending</Tag>
      </Typography.Title>

      <Row gutter={16}>
        <Col span={14}>
          <Table
            rowKey="riderId"
            columns={columns}
            dataSource={riders}
            loading={loading}
            onRow={(record) => ({
              onClick: () => loadDetail(record.riderId),
              style: { cursor: 'pointer', background: record.riderId === selectedId ? '#f0f5ff' : undefined },
            })}
            pagination={{
              current: page + 1,
              pageSize: 20,
              total,
              onChange: (p) => setPage(p - 1),
            }}
          />
        </Col>
        <Col span={10}>
          <RiderDetailPanel rider={detail} loading={detailLoading} onActionComplete={handleActionComplete} />
        </Col>
      </Row>
    </div>
  );
}
