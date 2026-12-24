// SEG3102 Project. Mark Chen, 300354734
// D3 bonus (hiking map): the port the pages use to draw maps. The pages and TrailMap only know this
// interface; LeafletMapProvider (leaflet-map-provider.ts) is the adapter for the current provider,
// chosen once in app.config.ts. Replacing the map provider only means writing another adapter.

/** A WGS 84 position in decimal degrees, as the backend exchanges it. */
export interface GeoPoint {
  latitude: number;
  longitude: number;
}

/** One map drawn in a page element. */
export interface MapView {
  /** Draws the route of a trail (replacing the previous one) and its starting point. */
  showRoute(route: GeoPoint[], startingPoint: GeoPoint | null): void;
  /** Places the meeting point marker, or removes it with null. */
  showMeetingPoint(point: GeoPoint | null): void;
  /** Calls the handler with the position the user clicks (to choose a meeting point). */
  onPick(handler: (point: GeoPoint) => void): void;
  /** Frames the route and the meeting point. */
  fit(): void;
  destroy(): void;
}

export abstract class MapProvider {
  /** Creates a map in the element. The element must have a height. */
  abstract open(element: HTMLElement): MapView;
}
