import { MapContainer, TileLayer, Marker, Popup } from 'react-leaflet';
import type { ActiveRide } from '../types';
import 'leaflet/dist/leaflet.css';
import L from 'leaflet';

// Leaflet's default marker icons reference image files that Vite doesn't
// bundle correctly out of the box -- rebuild the default icon from CDN URLs
// so pins actually render instead of showing broken image icons.
const defaultIcon = L.icon({
  iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
  iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
  shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
  iconSize: [25, 41],
  iconAnchor: [12, 41],
});

// Lusaka, Zambia -- sensible default center given SafeRide's service area.
const DEFAULT_CENTER: [number, number] = [-15.3875, 28.3228];

export function ActiveRidesMap({ rides }: { rides: ActiveRide[] }) {
  return (
    <MapContainer
      center={DEFAULT_CENTER}
      zoom={12}
      style={{ height: '100%', width: '100%', borderRadius: 12 }}
    >
      <TileLayer
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
      />
      {rides.map((ride) => (
        <Marker
          key={ride.id}
          position={[ride.pickupLatitude, ride.pickupLongitude]}
          icon={defaultIcon}
        >
          <Popup>
            <strong>{ride.id.slice(0, 8)}</strong>
            <br />
            Rider: {ride.riderName ?? 'Unassigned'}
            <br />
            Customer: {ride.customerName}
            <br />
            {ride.pickupAddress ?? 'Unknown pickup'}
          </Popup>
        </Marker>
      ))}
    </MapContainer>
  );
}

