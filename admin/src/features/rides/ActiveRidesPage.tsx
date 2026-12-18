import { useEffect, useState, useCallback, useRef } from 'react';
import { Typography, Row, Col, Card, List, Empty, Spin, Tag, theme as antdTheme } from 'antd';
import type { ActiveRide } from './types';
import { fetchActiveRides } from './ridesApi';
import { subscribeToTopic } from '../../core/api/stompClient';
import { RideStatusBadge } from './components/RideStatusBadge';
import { EmergencyAlertsPlaceholder } from './components/EmergencyAlertsPlaceholder';
import { ActiveRidesMap } from './components/ActiveRidesMap';

export function ActiveRidesPage() {
  const { token } = antdTheme.useToken();
  const [rides, setRides] = useState<ActiveRide[]>([]);
  const [loading, setLoading] = useState(true);
  const unsubscribersRef = useRef<Map<string, () => void>>(new Map());

  const loadRides = useCallback(() => {
    setLoading(true);
    fetchActiveRides()
      .then(setRides)
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    loadRides();
    const interval = setInterval(loadRides, 30000);
    return () => clearInterval(interval);
  }, [loadRides]);

  useEffect(() => {
    const currentIds = new Set(rides.map((r) => r.id));
    const subscribed = unsubscribersRef.current;

    rides.forEach((ride) => {
      if (subscribed.has(ride.id)) return;
      const unsubscribe = subscribeToTopic(`/topic/rides/${ride.id}/status`, (body) => {
        const updated = body as ActiveRide;
        setRides((prev) => {
          if (['COMPLETED', 'CANCELLED', 'EXPIRED'].includes(updated.status)) {
            return prev.filter((r) => r.id !== updated.id);
          }
          return prev.map((r) => (r.id === updated.id ? { ...r, ...updated } : r));
        });
      });
      subscribed.set(ride.id, unsubscribe);
    });

    subscribed.forEach((unsubscribe, id) => {
      if (!currentIds.has(id)) {
        unsubscribe();
        subscribed.delete(id);
      }
    });
  }, [rides]);

  useEffect(() => {
    const subscribed = unsubscribersRef.current;
    return () => {
      subscribed.forEach((unsubscribe) => unsubscribe());
      subscribed.clear();
    };
  }, []);

  return (
    <div>
      <Typography.Title level={3}>
        Ride Monitoring <Tag color="processing">{rides.length} Active</Tag>
      </Typography.Title>
      <Typography.Text type="secondary">
        Live view of all in-progress rides platform-wide.
      </Typography.Text>

      <div style={{ margin: '16px 0' }}>
        <EmergencyAlertsPlaceholder />
      </div>

      <Row gutter={16}>
        <Col span={16}>
          <Card style={{ height: 600, borderRadius: 16 }} styles={{ body: { height: '100%', padding: 8 } }}>
            {loading ? (
              <Spin style={{ display: 'block', margin: '200px auto' }} />
            ) : (
              <ActiveRidesMap rides={rides} />
            )}
          </Card>
        </Col>
        <Col span={8}>
          <Card title="Active Rides" style={{ height: 600, overflowY: 'auto', borderRadius: 16 }} loading={loading}>
            {rides.length === 0 ? (
              <Empty description="No active rides" />
            ) : (
              <List
                dataSource={rides}
                renderItem={(ride) => (
                  <List.Item>
                    <div style={{ width: '100%' }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 4 }}>
                        <span style={{ fontWeight: 600 }}>{ride.id.slice(0, 8)}</span>
                        <RideStatusBadge status={ride.status} />
                      </div>
                      <div style={{ fontSize: 13, color: token.colorTextSecondary }}>
                        Rider: {ride.riderName ?? 'Unassigned'}
                      </div>
                      <div style={{ fontSize: 13, color: token.colorTextSecondary }}>
                        Customer: {ride.customerName}
                      </div>
                      <div style={{ fontSize: 12, color: token.colorTextTertiary, marginTop: 4 }}>
                        {ride.pickupAddress ?? 'Unknown pickup'}
                      </div>
                    </div>
                  </List.Item>
                )}
              />
            )}
          </Card>
        </Col>
      </Row>
    </div>
  );
}
