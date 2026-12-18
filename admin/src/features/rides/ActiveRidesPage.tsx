import { useEffect, useState, useCallback, useRef } from 'react';
import { Typography, Row, Col, Card, List, Empty, Spin, Tag } from 'antd';
import type { ActiveRide } from './types';
import { fetchActiveRides } from './ridesApi';
import { subscribeToTopic } from '../../core/api/stompClient';
import { RideStatusBadge } from './components/RideStatusBadge';
import { EmergencyAlertsPlaceholder } from './components/EmergencyAlertsPlaceholder';
import { ActiveRidesMap } from './components/ActiveRidesMap';

export function ActiveRidesPage() {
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
    // Poll as a fallback in addition to live STOMP updates, in case a
    // subscription is missed or a ride transitions while unsubscribed.
    const interval = setInterval(loadRides, 30000);
    return () => clearInterval(interval);
  }, [loadRides]);

  // Subscribe to /topic/rides/{id}/status for every currently-active ride.
  // When a ride's status changes to something no longer "active"
  // (COMPLETED/CANCELLED/EXPIRED), remove it from the list live rather than
  // waiting for the next poll.
  useEffect(() => {
    const currentIds = new Set(rides.map((r) => r.id));
    const subscribed = unsubscribersRef.current;

    // Subscribe to any new ride not already subscribed.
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

    // Unsubscribe from rides no longer in the list.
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
          <Card style={{ height: 600 }} bodyStyle={{ height: '100%', padding: 8 }}>
            {loading ? (
              <Spin style={{ display: 'block', margin: '200px auto' }} />
            ) : (
              <ActiveRidesMap rides={rides} />
            )}
          </Card>
        </Col>
        <Col span={8}>
          <Card title="Active Rides" style={{ height: 600, overflowY: 'auto' }} loading={loading}>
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
                      <div style={{ fontSize: 13, color: '#595959' }}>
                        Rider: {ride.riderName ?? 'Unassigned'}
                      </div>
                      <div style={{ fontSize: 13, color: '#595959' }}>
                        Customer: {ride.customerName}
                      </div>
                      <div style={{ fontSize: 12, color: '#8c8c8c', marginTop: 4 }}>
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



