import { useEffect, useState, useCallback } from 'react';
import { Card, Tag, Empty, Spin, Button, Row, Col, Space, theme as antdTheme } from 'antd';
import { EnvironmentOutlined, FlagOutlined } from '@ant-design/icons';
import type { RideHistoryItem, RideStatus } from '../types';
import { fetchRiderRideHistory } from '../ridersApi';
import { SAFERIDE_COLORS } from '../../../core/theme/safeRideTheme';

const STATUS_COLORS: Record<RideStatus, string> = {
  REQUESTED: 'default',
  ACCEPTED: 'blue',
  IN_PROGRESS: 'processing',
  COMPLETED: 'green',
  CANCELLED: 'red',
  EXPIRED: 'default',
};

export function RiderRideHistoryTab({ riderId }: { riderId: string }) {
  const { token } = antdTheme.useToken();
  const [rides, setRides] = useState<RideHistoryItem[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);

  const loadPage = useCallback((pageToLoad: number, append: boolean) => {
    setLoading(true);
    fetchRiderRideHistory(riderId, pageToLoad)
      .then((res) => {
        setRides((prev) => (append ? [...prev, ...res.content] : res.content));
        setTotalPages(res.totalPages);
        setPage(pageToLoad);
      })
      .finally(() => setLoading(false));
  }, [riderId]);

  useEffect(() => {
    loadPage(0, false);
  }, [loadPage]);

  if (loading && rides.length === 0) {
    return <Spin style={{ display: 'block', margin: '40px auto' }} />;
  }

  if (rides.length === 0) {
    return <Empty description="No rides yet" style={{ marginTop: 40 }} />;
  }

  return (
    <div>
      <Row gutter={[0, 12]}>
        {rides.map((ride) => (
          <Col span={24} key={ride.id}>
            <Card size="small" style={{ borderRadius: 12 }}>
              <Row justify="space-between" align="middle" style={{ marginBottom: 8, paddingBottom: 8, borderBottom: `1px solid ${token.colorBorderSecondary}` }}>
                <span style={{ fontSize: 12, color: token.colorTextTertiary }}>{ride.id.slice(0, 8)}</span>
                <Tag color={STATUS_COLORS[ride.status]}>{ride.status.replace('_', ' ')}</Tag>
              </Row>
              <Row justify="space-between" align="top">
                <Col span={14}>
                  <Space orientation="vertical" size={4}>
                    <Space size={6}>
                      <EnvironmentOutlined style={{ color: SAFERIDE_COLORS.primary }} />
                      {ride.pickupAddress ?? 'Unknown pickup'}
                    </Space>
                    <Space size={6}>
                      <FlagOutlined style={{ color: token.colorTextTertiary }} />
                      {ride.dropoffAddress ?? 'Unknown dropoff'}
                    </Space>
                  </Space>
                  {ride.cancellationReason && (
                    <div style={{ color: SAFERIDE_COLORS.error, fontSize: 12, marginTop: 4 }}>
                      Cancelled: {ride.cancellationReason}
                    </div>
                  )}
                </Col>
                <Col span={10} style={{ textAlign: 'right' }}>
                  <div style={{ fontWeight: 600 }}>
                    {ride.fareAmount != null ? `K ${ride.fareAmount.toFixed(2)}` : 'N/A'}
                  </div>
                  <div style={{ fontSize: 12, color: token.colorTextTertiary, marginTop: 4 }}>
                    {new Date(ride.createdAt).toLocaleString()}
                  </div>
                </Col>
              </Row>
            </Card>
          </Col>
        ))}
      </Row>

      {page + 1 < totalPages && (
        <div style={{ textAlign: 'center', marginTop: 16 }}>
          <Button loading={loading} onClick={() => loadPage(page + 1, true)}>
            Load More Trips
          </Button>
        </div>
      )}
    </div>
  );
}
