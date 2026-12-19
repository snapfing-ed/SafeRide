import { useEffect, useState, useCallback } from 'react';
import { Table, Typography, Input, Select, Space, Button, theme as antdTheme } from 'antd';
import { SearchOutlined, EyeOutlined } from '@ant-design/icons';
import type { AdminRiderSummary, VerificationStatus } from './types';
import { fetchAllRiders } from './ridersApi';
import { RiderStatusBadge } from './components/RiderStatusBadge';
import { RiderDetailDrawer } from './components/RiderDetailDrawer';

const STATUS_OPTIONS: { value: VerificationStatus | 'ALL'; label: string }[] = [
  { value: 'ALL', label: 'Status: All' },
  { value: 'BASIC_PENDING', label: 'Basic Pending' },
  { value: 'ONBOARDING', label: 'Onboarding' },
  { value: 'PENDING', label: 'Pending Review' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'REJECTED', label: 'Rejected' },
  { value: 'SUSPENDED', label: 'Suspended' },
];

export function RiderManagementPage() {
  const { token } = antdTheme.useToken();
  const [riders, setRiders] = useState<AdminRiderSummary[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState<VerificationStatus | 'ALL'>('ALL');
  const [searchTerm, setSearchTerm] = useState('');
  const [loading, setLoading] = useState(true);
  const [selectedRiderId, setSelectedRiderId] = useState<string | null>(null);

  const loadList = useCallback(() => {
    setLoading(true);
    fetchAllRiders(page, 20, statusFilter === 'ALL' ? undefined : statusFilter)
      .then((res) => {
        setRiders(res.content);
        setTotal(res.totalElements);
      })
      .finally(() => setLoading(false));
  }, [page, statusFilter]);

  useEffect(() => {
    loadList();
  }, [loadList]);

  // Client-side search filter over the current page's results - the backend
  // doesn't expose a name/license search param yet, so this is a lightweight
  // narrowing of what's already loaded rather than a true server-side search.
  const visibleRiders = riders.filter((r) => {
    if (!searchTerm) return true;
    const term = searchTerm.toLowerCase();
    return r.fullName.toLowerCase().includes(term) || (r.licenseNumber ?? '').toLowerCase().includes(term);
  });

  const columns = [
    {
      title: 'Rider',
      dataIndex: 'fullName',
      key: 'fullName',
      render: (name: string, record: AdminRiderSummary) => (
        <div>
          <div style={{ fontWeight: 600 }}>{name}</div>
          <div style={{ fontSize: 12, color: token.colorTextTertiary }}>ID: {record.riderId.slice(0, 8)}</div>
        </div>
      ),
    },
    { title: 'License Number', dataIndex: 'licenseNumber', key: 'licenseNumber', render: (val: string | null) => val || '—' },
    { title: 'Email', dataIndex: 'email', key: 'email' },
    {
      title: 'Status',
      dataIndex: 'verificationStatus',
      key: 'verificationStatus',
      render: (status: VerificationStatus) => <RiderStatusBadge status={status} />,
    },
    {
      title: 'Submitted',
      dataIndex: 'submittedAt',
      key: 'submittedAt',
      render: (val: string) => new Date(val).toLocaleDateString(),
    },
    {
      title: 'Actions',
      key: 'actions',
      align: 'center' as const,
      render: (_: unknown, record: AdminRiderSummary) => (
        <Button
          type="text"
          icon={<EyeOutlined />}
          onClick={() => setSelectedRiderId(record.riderId)}
        />
      ),
    },
  ];

  return (
    <div>
      <Typography.Title level={3}>Rider Management</Typography.Title>
      <Typography.Text type="secondary">
        View and manage all registered riders on the platform.
      </Typography.Text>

      <Space style={{ margin: '16px 0', width: '100%', justifyContent: 'space-between' }} wrap>
        <Input
          placeholder="Search by name or license..."
          prefix={<SearchOutlined />}
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
          style={{ width: 320 }}
          allowClear
        />
        <Select
          value={statusFilter}
          onChange={(val) => {
            setStatusFilter(val);
            setPage(0);
          }}
          options={STATUS_OPTIONS}
          style={{ width: 180 }}
        />
      </Space>

      <Table
        rowKey="riderId"
        columns={columns}
        dataSource={visibleRiders}
        loading={loading}
        onRow={(record) => ({
          onClick: () => setSelectedRiderId(record.riderId),
          style: { cursor: 'pointer' },
        })}
        pagination={{
          current: page + 1,
          pageSize: 20,
          total,
          onChange: (p) => setPage(p - 1),
        }}
      />

      <RiderDetailDrawer
        riderId={selectedRiderId}
        onClose={() => setSelectedRiderId(null)}
        onActionComplete={loadList}
      />
    </div>
  );
}
