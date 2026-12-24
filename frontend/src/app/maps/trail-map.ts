// SEG3102 Project. Mark Chen, 300354734

import {
  Component, DestroyRef, ElementRef, afterNextRender, effect, inject, input, output, signal, untracked, viewChild,
} from '@angular/core';
import { MapProvider, GeoPoint, MapView } from './map-provider';
import { TrailRoute, TrailRouteService } from './trail-route.service';

/**
 * D3 bonus (hiking map): the route of a trail on a map, with the meeting point.
 * With `editable`, a click on the map chooses the meeting point (Create Hike).
 * Drawing goes through the MapProvider port, so this component does not depend on the map library.
 */
@Component({
  selector: 'app-trail-map',
  template: `
    <div #map class="trail-map" [style.height.px]="height()" role="img"
         [attr.aria-label]="'Map of the trail ' + (routeName() ?? '')"></div>
    @if (failed()) {
      <p class="muted map-note">The route of this trail could not be loaded.</p>
    } @else if (editable()) {
      <p class="muted map-note">Click on the map to choose the meeting point (red). The blue line is the trail.</p>
    } @else {
      <p class="muted map-note">Blue: trail route · Red: meeting point</p>
    }
  `,
})
export class TrailMap {
  readonly trailId = input<string | null>(null);
  readonly meetingPoint = input<GeoPoint | null>(null);
  readonly editable = input(false);
  readonly height = input(260);
  readonly meetingPointChange = output<GeoPoint>();

  private readonly provider = inject(MapProvider);
  private readonly routes = inject(TrailRouteService);
  private readonly element = viewChild.required<ElementRef<HTMLElement>>('map');
  private readonly view = signal<MapView | null>(null);
  private readonly route = signal<TrailRoute | null>(null);
  protected readonly failed = signal(false);
  protected readonly routeName = () => this.route()?.name;

  constructor() {
    afterNextRender(() => {
      const view = this.provider.open(this.element().nativeElement);
      if (this.editable()) view.onPick((point) => this.meetingPointChange.emit(point));
      this.view.set(view);
    });
    inject(DestroyRef).onDestroy(() => this.view()?.destroy());

    // Load the route whenever the trail changes.
    effect((onCleanup) => {
      const trailId = this.trailId();
      this.route.set(null);
      this.failed.set(false);
      if (!trailId) return;
      const subscription = this.routes.route(trailId).subscribe({
        next: (route) => this.route.set(route),
        error: () => this.failed.set(true),
      });
      onCleanup(() => subscription.unsubscribe());
    });

    // Draw the route and frame it with the meeting point; only when the route changes, so that
    // choosing a meeting point does not move the map under the user's pointer.
    effect(() => {
      const view = this.view();
      const route = this.route();
      if (!view) return;
      view.showRoute(route?.route ?? [], route?.startingPoint ?? null);
      view.showMeetingPoint(untracked(this.meetingPoint));
      view.fit();
    });
    effect(() => this.view()?.showMeetingPoint(this.meetingPoint()));
  }
}
