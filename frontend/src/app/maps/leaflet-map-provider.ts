// SEG3102 Project. Mark Chen, 300354734
// D3 bonus (hiking map): MapProvider adapter for Leaflet with OpenStreetMap tiles. If the tile server
// cannot be reached, the map background stays blank but the route and the markers are still drawn,
// because they come from our own API (NCC trail data), not from the map provider.

import { Injectable } from '@angular/core';
import * as L from 'leaflet';
import { GeoPoint, MapProvider, MapView } from './map-provider';

const OTTAWA: L.LatLngTuple = [45.42, -75.7];
const toLatLng = (p: GeoPoint): L.LatLngTuple => [p.latitude, p.longitude];

class LeafletMapView implements MapView {
  private readonly map: L.Map;
  private route: L.Polyline | null = null;
  private start: L.CircleMarker | null = null;
  private meeting: L.CircleMarker | null = null;

  constructor(element: HTMLElement) {
    this.map = L.map(element, { center: OTTAWA, zoom: 11, scrollWheelZoom: false });
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
    }).addTo(this.map);
    // The element may have been laid out after the map was created.
    setTimeout(() => this.map.invalidateSize(), 0);
  }

  showRoute(route: GeoPoint[], startingPoint: GeoPoint | null): void {
    this.route?.remove();
    this.start?.remove();
    this.route = route.length > 1
      ? L.polyline(route.map(toLatLng), { color: '#1d4ed8', weight: 5, opacity: 0.85 }).addTo(this.map)
      : null;
    this.start = startingPoint
      ? L.circleMarker(toLatLng(startingPoint), { radius: 6, color: '#1d4ed8', fillColor: '#ffffff', fillOpacity: 1, weight: 3 })
          .bindTooltip('Trail start')
          .addTo(this.map)
      : null;
  }

  showMeetingPoint(point: GeoPoint | null): void {
    this.meeting?.remove();
    this.meeting = point
      ? L.circleMarker(toLatLng(point), { radius: 9, color: '#ffffff', fillColor: '#dc2626', fillOpacity: 1, weight: 3 })
          .bindTooltip('Meeting point', { permanent: true, direction: 'top', offset: [0, -8] })
          .addTo(this.map)
      : null;
  }

  onPick(handler: (point: GeoPoint) => void): void {
    this.map.getContainer().style.cursor = 'crosshair';
    this.map.on('click', (event: L.LeafletMouseEvent) =>
      handler({ latitude: event.latlng.lat, longitude: event.latlng.lng }));
  }

  fit(): void {
    const bounds = L.latLngBounds([]);
    if (this.route) bounds.extend(this.route.getBounds());
    if (this.meeting) bounds.extend(this.meeting.getLatLng());
    if (bounds.isValid()) this.map.fitBounds(bounds, { padding: [24, 24], maxZoom: 16 });
  }

  destroy(): void {
    this.map.remove();
  }
}

@Injectable()
export class LeafletMapProvider extends MapProvider {
  open(element: HTMLElement): MapView {
    return new LeafletMapView(element);
  }
}
