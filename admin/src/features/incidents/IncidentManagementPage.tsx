import { useEffect, useState, useCallback } from 'react';
import {
  Card,
  Table,
  Tag,
  Space,
  Typography,
  Button,
  Modal,
  Select,
  Input,
  InputNumber,
  Pagination,
  Skeleton,
  Alert,
  Form,
  Divider,
  message,
} from 'antd';
import {
  PlusOutlined,
  EyeOutlined,
} from '@ant-design/icons';
import type { IncidentReport, IncidentStatus, IncidentSeverity, IncidentType } from './types';
import {
  fetchIncidents,
  fetchIncidentDetail,
  createIncident,
  updateIncidentStatus,
  assignIncident,
} from './incidentApi';

const SEVERITY_COLOR: Record<IncidentSeverity, string> = {
  LOW: 'green',
  MEDIUM: 'orange',
  HIGH: 'red',
  CRITICAL: 'volcano',
};

const STATUS_COLOR: Record<IncidentStatus, string> = {
  OPEN: 'red',
  UNDER_INVESTIGATION: 'orange',
  RESOLVED: 'green',
  CLOSED: 'default',
};

const STATUS_OPTIONS = [
  { value: 'OPEN', label: 'Open' },
  { value: 'UNDER_INVESTIGATION', label: 'Under Investigation' },
  { value: 'RESOLVED', label: 'Resolved' },
  { value: 'CLOSED', label: 'Closed' },
];

const SEVERITY_OPTIONS = [
  { value: 'LOW', label: 'Low' },
  { value: 'MEDIUM', label: 'Medium' },
  { value: 'HIGH', label: 'High' },
  { value: 'CRITICAL', label: 'Critical' },
];

const INCIDENT_TYPE_OPTIONS = [
  'RECKLESS_RIDING',
  'ABDUCTION_OF_CUSTOMER',
  'ABDUCTION_OF_RIDER',
  'ASSAULT',
  'THEFT',
  'ROUTE_DEVIATION',
  'HARASSMENT',
  'ACCIDENT',
  'IMPERSONATION',
  'OTHER',
].map((t) => ({ value: t, label: t.replace(/_/g, ' ') }));

export function IncidentManagementPage() {
  const [incidents, setIncidents] = useState<IncidentReport[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState<IncidentStatus | undefined>();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [detail, setDetail] = useState<IncidentReport | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [createForm] = Form.useForm();

  const [nextStatus, setNextStatus] = useState<IncidentStatus>('OPEN');
  const [resolutionNotes, setResolutionNotes] = useState('');
  const [updatingStatus, setUpdatingStatus] = useState(false);

  const [assignToUserId, setAssignToUserId] = useState('');
  const [assigning, setAssigning] = useState(false);

  const loadList = useCallback(() => {
    setLoading(true);
    setError(null);
    fetchIncidents(page, 20, statusFilter)
      .then((res) => {
        setIncidents(res.content);
        setTotal(res.totalElements);
      })
      .catch(() => setError('Failed to load incidents.'))
      .finally(() => setLoading(false));
  }, [page, statusFilter]);

  useEffect(() => {
    loadList();
  }, [loadList]);

  const openDetail = useCallback((id: string) => {
    setSelectedId(id);
    setDetailLoading(true);
    fetchIncidentDetail(id)
      .then((data) => {
        setDetail(data);
        setNextStatus(data.status);
        setResolutionNotes(data.resolutionNotes ?? '');
        setAssignToUserId(data.assignedToUserId ?? '');
      })
      .catch(() => setDetail(null))
      .finally(() => setDetailLoading(false));
  }, []);

  const handleCreate = async (values: {
    incidentType: IncidentType;
    severity?: IncidentSeverity;
    description: string;
    rideId?: string;
    reportedAgainstId?: string;
    incidentAddress?: string;
    incidentLatitude?: number;
    incidentLongitude?: number;
    evidenceUrl?: string;
  }) => {
    setCreating(true);
    try {
      await createIncident(values);
      message.success('Incident reported successfully.');
      setCreateOpen(false);
      createForm.resetFields();
      loadList();
    } catch {
      message.error('Failed to report incident.');
    } finally {
      setCreating(false);
    }
  };

  const handleUpdateStatus = async () => {
    if (!detail) return;
    setUpdatingStatus(true);
    try {
      const updated = await updateIncidentStatus(
        detail.id,
        nextStatus,
        resolutionNotes.trim() || undefined
      );
      setDetail(updated);
      setNextStatus(updated.status);
      setResolutionNotes(updated.resolutionNotes ?? '');
      message.success('Incident status updated.');
      loadList();
    } catch {
      message.error('Failed to update incident status.');
    } finally {
      setUpdatingStatus(false);
    }
  };

  const handleAssign = async () => {
    if (!detail) return;
    const trimmed = assignToUserId.trim();
    if (!trimmed) {
      message.warning('Enter a valid user UUID.');
      return;
    }
    setAssigning(true);
    try {
      const updated = await assignIncident(detail.id, trimmed);
      setDetail(updated);
      message.success('Incident assigned.');
      loadList();
    } catch {
      message.error('Failed to assign incident. Verify the user UUID.');
    } finally {
      setAssigning(false);
    }
  };

  const columns = [
    { title: 'ID', dataIndex: 'id', key: 'id', render: (val: string) => val.slice(0, 8) },
    { title: 'Title', dataIndex: 'description', key: 'description', ellipsis: true },
    {
      title: 'Type',
      dataIndex: 'incidentType',
      key: 'incidentType',
      render: (val: string) => <Tag>{val.replace(/_/g, ' ')}</Tag>,
    },
    {
      title: 'Severity',
      dataIndex: 'severity',
      key: 'severity',
      render: (val: IncidentSeverity) => (
        <Tag color={SEVERITY_COLOR[val]} style={{ borderRadius: 9999 }}>{val}</Tag>
      ),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      key: 'status',
      render: (val: IncidentStatus) => (
        <Tag color={STATUS_COLOR[val]} style={{ borderRadius: 9999 }}>{val.replace(/_/g, ' ')}</Tag>
      ),
    },
    {
      title: 'Reported',
      dataIndex: 'createdAt',
      key: 'createdAt',
      render: (val: string) => new Date(val).toLocaleString(),
    },
    {
      title: 'Actions',
      key: 'actions',
      align: 'center' as const,
      render: (_: unknown, record: IncidentReport) => (
        <Button size="small" icon={<EyeOutlined />} onClick={() => openDetail(record.id)}>
          View
        </Button>
      ),
    },
  ];

  return (
    <Space orientation="vertical" size={24} style={{ width: '100%' }}>
      <div>
        <Typography.Title level={3}>Incident Management</Typography.Title>
        <Typography.Text type="secondary">Investigate and resolve safety incidents.</Typography.Text>
      </div>

      <Card style={{ borderRadius: 12, border: '1px solid #e0e3e5' }}>
        <Space wrap size={12} style={{ marginBottom: 16 }}>
          <Select
            allowClear
            placeholder="All Statuses"
            value={statusFilter}
            onChange={(val) => { setStatusFilter(val); setPage(0); }}
            style={{ width: 180 }}
            options={STATUS_OPTIONS}
          />
          <Button type="primary" icon={<PlusOutlined />} onClick={() => setCreateOpen(true)}>
            Report New Incident
          </Button>
        </Space>

        {error ? (
          <Alert type="error" title={error} showIcon />
        ) : (
          <>
            <Table
              columns={columns}
              dataSource={incidents}
              rowKey="id"
              loading={loading}
              size="small"
              pagination={false}
            />
            <Pagination
              current={page + 1}
              pageSize={20}
              total={total}
              onChange={(p) => setPage(p - 1)}
              style={{ marginTop: 16, textAlign: 'right' }}
            />
          </>
        )}
      </Card>

      {/* Report New Incident Modal */}
      <Modal
        title="Report New Incident"
        open={createOpen}
        onCancel={() => setCreateOpen(false)}
        onOk={() => createForm.submit()}
        confirmLoading={creating}
        okText="Submit Report"
        width={600}
      >
        <Form
          form={createForm}
          layout="vertical"
          initialValues={{ severity: 'MEDIUM' }}
          onFinish={handleCreate}
        >
          <Form.Item
            name="incidentType"
            label="Incident Type"
            rules={[{ required: true, message: 'Select an incident type' }]}
          >
            <Select placeholder="Select type" options={INCIDENT_TYPE_OPTIONS} />
          </Form.Item>
          <Form.Item name="severity" label="Severity">
            <Select options={SEVERITY_OPTIONS} />
          </Form.Item>
          <Form.Item
            name="description"
            label="Description"
            rules={[
              { required: true, message: 'Description is required' },
              { min: 5, message: 'Minimum 5 characters' },
              { max: 2000, message: 'Maximum 2000 characters' },
            ]}
          >
            <Input.TextArea rows={4} placeholder="Describe what happened..." />
          </Form.Item>
          <Form.Item name="rideId" label="Ride ID (optional UUID)">
            <Input placeholder="Ride UUID if applicable" />
          </Form.Item>
          <Form.Item name="incidentAddress" label="Incident Address (optional)">
            <Input placeholder="Location description or street" />
          </Form.Item>
          <Space size="middle" style={{ width: '100%' }}>
            <Form.Item name="incidentLatitude" label="Latitude (optional)">
              <InputNumber style={{ width: 200 }} step={0.0001} />
            </Form.Item>
            <Form.Item name="incidentLongitude" label="Longitude (optional)">
              <InputNumber style={{ width: 200 }} step={0.0001} />
            </Form.Item>
          </Space>
          <Form.Item name="evidenceUrl" label="Evidence URL (optional)">
            <Input placeholder="https://..." />
          </Form.Item>
        </Form>
      </Modal>

      {/* Detail Modal */}
      <Modal
        title={detail ? `Incident ${detail.id.slice(0, 8)}` : 'Incident Detail'}
        open={!!selectedId}
        onCancel={() => { setSelectedId(null); setDetail(null); }}
        footer={<Button onClick={() => { setSelectedId(null); setDetail(null); }}>Close</Button>}
        width={640}
      >
        {detailLoading ? (
          <Skeleton active paragraph={{ rows: 6 }} />
        ) : detail ? (
          <Space orientation="vertical" size={12} style={{ width: '100%' }}>
            <p><strong>Description:</strong> {detail.description}</p>
            <p><strong>Type:</strong> {detail.incidentType.replace(/_/g, ' ')}</p>
            <p><strong>Severity:</strong> {detail.severity}</p>
            <p><strong>Status:</strong> {detail.status.replace(/_/g, ' ')}</p>
            <p><strong>Reported By:</strong> {detail.reportedByName}</p>
            {detail.reportedAgainstName && (
              <p><strong>Reported Against:</strong> {detail.reportedAgainstName}</p>
            )}
            <p><strong>Assigned To:</strong> {detail.assignedToName ?? 'Unassigned'}</p>
            {detail.incidentAddress && (
              <p><strong>Address:</strong> {detail.incidentAddress}</p>
            )}
            {detail.evidenceUrl && (
              <p>
                <strong>Evidence:</strong>{' '}
                <a href={detail.evidenceUrl} target="_blank" rel="noreferrer">View</a>
              </p>
            )}

            <Divider>Update Status</Divider>
            <Space orientation="vertical" size={8} style={{ width: '100%' }}>
              <Select
                value={nextStatus}
                onChange={setNextStatus}
                options={STATUS_OPTIONS}
                style={{ width: 220 }}
              />
              <Input.TextArea
                rows={3}
                value={resolutionNotes}
                onChange={(e) => setResolutionNotes(e.target.value)}
                placeholder="Add resolution notes..."
              />
              <Button type="primary" onClick={handleUpdateStatus} loading={updatingStatus}>
                Save Status
              </Button>
            </Space>

            <Divider>Assign Incident</Divider>
            <Space style={{ width: '100%' }}>
              <Input
                value={assignToUserId}
                onChange={(e) => setAssignToUserId(e.target.value)}
                placeholder="Admin / investigator user UUID"
                style={{ width: 340 }}
              />
              <Button onClick={handleAssign} loading={assigning}>
                Assign
              </Button>
            </Space>
          </Space>
        ) : (
          <Alert type="info" title="No incident found." showIcon />
        )}
      </Modal>
    </Space>
  );
}

