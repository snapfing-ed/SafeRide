import { useEffect, useState, useCallback } from 'react';
import {
  Card, Table, Tag, Space, Typography, Button, Select, Tabs, Alert,
} from 'antd';
import { FilePdfOutlined, FileExcelOutlined } from '@ant-design/icons';
import { exportToCSV, exportToPDF } from '../../core/utils/export';
import { fetchAllRides } from './reportsApi';
import type { AdminRideRecord, RideStatus } from './types';
import { fetchAllRiders } from '../riders/ridersApi';
import type { AdminRiderSummary } from '../riders/types';
import { fetchIncidents } from '../incidents/incidentApi';
import type { IncidentReport } from '../incidents/types';

const RIDE_STATUS_COLOR: Record<RideStatus, string> = {
  REQUESTED: 'default',
  ACCEPTED: 'blue',
  IN_PROGRESS: 'blue',
  COMPLETED: 'green',
  CANCELLED: 'red',
  EXPIRED: 'default',
};

function TripReportTab() {
  const [rides, setRides] = useState<AdminRideRecord[]>([]);
  const [statusFilter, setStatusFilter] = useState<RideStatus | undefined>();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    fetchAllRides({ size: 100, status: statusFilter })
      .then((res) => setRides(res.content))
      .catch(() => setError('Failed to load trip report.'))
      .finally(() => setLoading(false));
  }, [statusFilter]);

  useEffect(() => { load(); }, [load]);

  const columns = [
    { title: 'ID', dataIndex: 'id', key: 'id', render: (v: string) => v.slice(0, 8) },
    { title: 'Customer', dataIndex: 'customerName', key: 'customerName' },
    { title: 'Rider', dataIndex: 'riderName', key: 'riderName', render: (v: string | null) => v ?? '—' },
    {
      title: 'Status', dataIndex: 'status', key: 'status',
      render: (v: RideStatus) => <Tag color={RIDE_STATUS_COLOR[v]} style={{ borderRadius: 9999 }}>{v}</Tag>,
    },
    { title: 'Pickup', dataIndex: 'pickupAddress', key: 'pickupAddress', ellipsis: true },
    { title: 'Dropoff', dataIndex: 'dropoffAddress', key: 'dropoffAddress', ellipsis: true },
    {
      title: 'Fare (K)', dataIndex: 'fareAmount', key: 'fareAmount',
      render: (v: number | null) => v != null ? v.toFixed(2) : '—',
    },
    { title: 'Created', dataIndex: 'createdAt', key: 'createdAt', render: (v: string) => new Date(v).toLocaleString() },
  ];

  const exportColumns = [
    { header: 'ID', accessor: (r: AdminRideRecord) => r.id },
    { header: 'Customer', accessor: (r: AdminRideRecord) => r.customerName },
    { header: 'Rider', accessor: (r: AdminRideRecord) => r.riderName ?? '' },
    { header: 'Status', accessor: (r: AdminRideRecord) => r.status },
    { header: 'Pickup', accessor: (r: AdminRideRecord) => r.pickupAddress ?? '' },
    { header: 'Dropoff', accessor: (r: AdminRideRecord) => r.dropoffAddress ?? '' },
    { header: 'Fare (K)', accessor: (r: AdminRideRecord) => r.fareAmount ?? '' },
    { header: 'Created', accessor: (r: AdminRideRecord) => new Date(r.createdAt).toLocaleString() },
  ];

  return (
    <>
      <Space wrap size={12} style={{ marginBottom: 16 }}>
        <Select
          allowClear
          placeholder="All Statuses"
          value={statusFilter}
          onChange={setStatusFilter}
          style={{ width: 180 }}
          options={[
            { value: 'COMPLETED', label: 'Completed' },
            { value: 'CANCELLED', label: 'Cancelled' },
            { value: 'EXPIRED', label: 'Expired' },
          ]}
        />
        <Button icon={<FileExcelOutlined />} onClick={() => exportToCSV(rides, exportColumns, 'saferide-trip-report.csv')}>
          Export CSV
        </Button>
        <Button icon={<FilePdfOutlined />} onClick={() => exportToPDF(rides, exportColumns, 'SafeRide Trip Report', 'saferide-trip-report.pdf')}>
          Export PDF
        </Button>
      </Space>
      {error ? (
        <Alert type="error" message={error} showIcon />
      ) : (
        <Table columns={columns} dataSource={rides} rowKey="id" loading={loading} size="small" pagination={{ pageSize: 10 }} />
      )}
    </>
  );
}

function RiderPerformanceTab() {
  const [riders, setRiders] = useState<AdminRiderSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchAllRiders(0, 100)
      .then((res) => setRiders(res.content))
      .catch(() => setError('Failed to load rider performance report.'))
      .finally(() => setLoading(false));
  }, []);

  const columns = [
    { title: 'Rider', dataIndex: 'fullName', key: 'fullName' },
    { title: 'Email', dataIndex: 'email', key: 'email' },
    { title: 'License', dataIndex: 'licenseNumber', key: 'licenseNumber' },
    { title: 'Status', dataIndex: 'verificationStatus', key: 'verificationStatus' },
    { title: 'Avg Rating', dataIndex: 'averageRating', key: 'averageRating', render: (v: number) => v.toFixed(2) },
    { title: 'Total Rides', dataIndex: 'totalRides', key: 'totalRides' },
  ];

  const exportColumns = [
    { header: 'Rider', accessor: (r: AdminRiderSummary) => r.fullName },
    { header: 'Email', accessor: (r: AdminRiderSummary) => r.email },
    { header: 'License', accessor: (r: AdminRiderSummary) => r.licenseNumber },
    { header: 'Status', accessor: (r: AdminRiderSummary) => r.verificationStatus },
    { header: 'Avg Rating', accessor: (r: AdminRiderSummary) => r.averageRating.toFixed(2) },
    { header: 'Total Rides', accessor: (r: AdminRiderSummary) => r.totalRides },
  ];

  return (
    <>
      <Space wrap size={12} style={{ marginBottom: 16 }}>
        <Button icon={<FileExcelOutlined />} onClick={() => exportToCSV(riders, exportColumns, 'saferide-rider-performance.csv')}>
          Export CSV
        </Button>
        <Button icon={<FilePdfOutlined />} onClick={() => exportToPDF(riders, exportColumns, 'SafeRide Rider Performance', 'saferide-rider-performance.pdf')}>
          Export PDF
        </Button>
      </Space>
      {error ? (
        <Alert type="error" message={error} showIcon />
      ) : (
        <Table columns={columns} dataSource={riders} rowKey="riderId" loading={loading} size="small" pagination={{ pageSize: 10 }} />
      )}
    </>
  );
}

function IncidentSummaryTab() {
  const [incidents, setIncidents] = useState<IncidentReport[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchIncidents(0, 100)
      .then((res) => setIncidents(res.content))
      .catch(() => setError('Failed to load incident summary.'))
      .finally(() => setLoading(false));
  }, []);

  const columns = [
    { title: 'ID', dataIndex: 'id', key: 'id', render: (v: string) => v.slice(0, 8) },
    { title: 'Type', dataIndex: 'incidentType', key: 'incidentType', render: (v: string) => v.replace(/_/g, ' ') },
    { title: 'Severity', dataIndex: 'severity', key: 'severity' },
    { title: 'Status', dataIndex: 'status', key: 'status', render: (v: string) => v.replace('_', ' ') },
    { title: 'Reported By', dataIndex: 'reportedByName', key: 'reportedByName' },
    { title: 'Created', dataIndex: 'createdAt', key: 'createdAt', render: (v: string) => new Date(v).toLocaleString() },
  ];

  const exportColumns = [
    { header: 'ID', accessor: (r: IncidentReport) => r.id },
    { header: 'Type', accessor: (r: IncidentReport) => r.incidentType.replace(/_/g, ' ') },
    { header: 'Severity', accessor: (r: IncidentReport) => r.severity },
    { header: 'Status', accessor: (r: IncidentReport) => r.status },
    { header: 'Reported By', accessor: (r: IncidentReport) => r.reportedByName },
    { header: 'Created', accessor: (r: IncidentReport) => new Date(r.createdAt).toLocaleString() },
  ];

  return (
    <>
      <Space wrap size={12} style={{ marginBottom: 16 }}>
        <Button icon={<FileExcelOutlined />} onClick={() => exportToCSV(incidents, exportColumns, 'saferide-incident-summary.csv')}>
          Export CSV
        </Button>
        <Button icon={<FilePdfOutlined />} onClick={() => exportToPDF(incidents, exportColumns, 'SafeRide Incident Summary', 'saferide-incident-summary.pdf')}>
          Export PDF
        </Button>
      </Space>
      {error ? (
        <Alert type="error" message={error} showIcon />
      ) : incidents.length === 0 && !loading ? (
        <Alert type="info" message="No incidents reported yet." showIcon />
      ) : (
        <Table columns={columns} dataSource={incidents} rowKey="id" loading={loading} size="small" pagination={{ pageSize: 10 }} />
      )}
    </>
  );
}

export function ReportsPage() {
  return (
    <Space direction="vertical" size={24} style={{ width: '100%' }}>
      <div>
        <Typography.Title level={3}>Reports</Typography.Title>
        <Typography.Text type="secondary">
          Generate, view, and export operational reports.
        </Typography.Text>
      </div>

      <Card style={{ borderRadius: 12, border: '1px solid #e0e3e5' }}>
        <Tabs
          defaultActiveKey="trips"
          items={[
            { key: 'trips', label: 'Trip Report', children: <TripReportTab /> },
            { key: 'riders', label: 'Rider Performance', children: <RiderPerformanceTab /> },
            { key: 'incidents', label: 'Incident Summary', children: <IncidentSummaryTab /> },
          ]}
        />
      </Card>
    </Space>
  );
}


