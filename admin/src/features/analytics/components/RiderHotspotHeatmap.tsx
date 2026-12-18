import { useEffect, useState } from 'react';
import { Card, Skeleton, Alert, Space, Typography } from 'antd';
import { MapContainer, TileLayer, CircleMarker, Tooltip } from 'react-leaflet';
import 'leaflet/dist/leaflet.css';
import { fetchRiderHotspots } from '../analyticsApi';
import type { RiderHotspot } from '../types';

// Default center: Zambia, roughly central -- used only when we have zero
// rider positions to derive a center from.
const ZAMBIA_CENTER: [number, number] = [-13.5, 28.0];
const DEFAULT_ZOOM = 6;

export function RiderHotspotHeatmap() {
  const [riders, setRiders] = useState<RiderHotspot[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchRiderHotspots()
      .then(setRiders)
      .catch(() => setError('Failed to load rider locations.'))
      .finally(() => setLoading(false));
  }, []);

  // Center on the average position of known riders once we have at least
  // one; otherwise fall back to a Zambia-wide view. This scales naturally
  // as more riders report positions -- no hardcoded city list to maintain.
  const center: [number, number] = riders.length > 0
    ? [
        riders.reduce((sum, r) => sum + r.latitude, 0) / riders.length,
        riders.reduce((sum, r) => sum + r.longitude, 0) / riders.length,
      ]
    : ZAMBIA_CENTER;

  const zoom = riders.length > 0 ? 10 : DEFAULT_ZOOM;

  return (
    <Card
      title="Rider Locations"
      size="small"
      style={{ borderRadius: 8, border: '1px solid #e0e3e5' }}
    >
      {loading ? (
        <Skeleton active paragraph={{ rows: 6 }} />
      ) : error ? (
        <Alert type="error" message={error} showIcon />
      ) : riders.length === 0 ? (
        <Alert type="info" message="No riders have reported a location yet." showIcon />
      ) : (
        <>
          <MapContainer center={center} zoom={zoom} style={{ height: 320, borderRadius: 8 }}>
            <TileLayer
              attribution='&copy; OpenStreetMap contributors'
              url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
            />
            {riders.map((rider) => (
              <CircleMarker
                key={rider.riderId}
                center={[rider.latitude, rider.longitude]}
                radius={10}
                pathOptions={{
                  color: rider.online ? '#0D7C4B' : '#6E7A70',
                  fillColor: rider.online ? '#0D7C4B' : '#6E7A70',
                  fillOpacity: 0.5,
                }}
              >
                <Tooltip>
                  <Typography.Text strong>{rider.fullName}</Typography.Text><br />
                  <Typography.Text>{rider.online ? 'Online' : 'Offline'}</Typography.Text>
                </Tooltip>
              </CircleMarker>
            ))}
          </MapContainer>

          <Space size={8} style={{ marginTop: 12 }}>
            <span style={{ background: '#0D7C4B', width: 12, height: 12, borderRadius: 9999, display: 'inline-block' }} />
            <span style={{ fontSize: 12 }}>Online</span>
            <span style={{ background: '#6E7A70', width: 12, height: 12, borderRadius: 9999, display: 'inline-block', marginLeft: 8 }} />
            <span style={{ fontSize: 12 }}>Offline</span>
          </Space>
        </>
      )}
    </Card>
  );
}

