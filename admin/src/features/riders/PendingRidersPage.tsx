import { useEffect, useState, useCallback } from 'react';
import { Table, Row, Col, Typography, theme as antdTheme } from 'antd';
import type { TableProps } from 'antd';
import type { AdminRiderSummary, AdminRiderDetail } from './types';
import { fetchPendingRiders, fetchRiderDetail } from './ridersApi';
import { RiderStatusBadge } from './components/RiderStatusBadge';
import { RiderDetailPanel } from './components/RiderDetailPanel';

export function PendingRidersPage() {
  const { token } = antdTheme.useToken();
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

  const columns: TableProps<AdminRiderSummary>['columns'] = [
    {
      title: 'Name',
      dataIndex: 'fullName',
      key: 'fullName',
      render: (name: string) => (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <div
            style={{
              width: 32,
              height: 32,
              borderRadius: 8,
              backgroundColor: token.colorFillAlter,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              fontWeight: 600,
              fontSize: 12,
              color: token.colorTextSecondary,
            }}
          >
            {(name?.split(' ').map((w) => w[0]).join('') ?? 'U').slice(0, 2).toUpperCase()}
          </div>
          <span style={{ fontWeight: 500 }}>{name}</span>
        </div>
      ),
    },
    {
      title: 'Date Applied',
      dataIndex: 'submittedAt',
      key: 'submittedAt',
      render: (val: string) => new Date(val).toLocaleString(),
    },
    {
      title: 'License #',
      dataIndex: 'licenseNumber',
      key: 'licenseNumber',
      render: (val: string) => <span style={{ fontFamily: 'JetBrains Mono, monospace', fontSize: 12 }}>{val}</span>,
    },
    {
      title: 'Status',
      dataIndex: 'verificationStatus',
      key: 'verificationStatus',
      align: 'center',
      render: (status: AdminRiderSummary['verificationStatus']) => <RiderStatusBadge status={status} />,
    },
  ];

  return (
    <div>
      <Typography.Title level={3}>Rider Verification Queue</Typography.Title>
      <Typography.Text type="secondary">Review and approve new rider applications.</Typography.Text>

      <Row gutter={16} style={{ marginTop: 16 }}>
        <Col span={14}>
          <Table
            rowKey="riderId"
            columns={columns}
            dataSource={riders}
            loading={loading}
            onRow={(record) => ({
              onClick: () => loadDetail(record.riderId),
              style: {
                cursor: 'pointer',
                background: record.riderId === selectedId ? token.colorFillAlter : undefined,
              },
            })}
            pagination={{
              current: page + 1,
              pageSize: 20,
              total,
              onChange: (p) => setPage(p - 1),
            }}
            size="small"
          />
        </Col>
        <Col span={10}>
          <RiderDetailPanel
            rider={detail}
            loading={detailLoading}
            onActionComplete={handleActionComplete}
          />
        </Col>
      </Row>
    </div>
  );
}
