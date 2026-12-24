// SEG3102 Project. Mark Chen, 300354734

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { GeoPoint, MapProvider, MapView } from './map-provider';
import { TrailMap } from './trail-map';

/** Records what TrailMap asks the map provider to draw. */
class FakeView implements MapView {
  route: GeoPoint[] = [];
  start: GeoPoint | null = null;
  meeting: GeoPoint | null = null;
  pick: ((point: GeoPoint) => void) | null = null;
  fits = 0;
  destroyed = false;
  showRoute(route: GeoPoint[], start: GeoPoint | null) { this.route = route; this.start = start; }
  showMeetingPoint(point: GeoPoint | null) { this.meeting = point; }
  onPick(handler: (point: GeoPoint) => void) { this.pick = handler; }
  fit() { this.fits++; }
  destroy() { this.destroyed = true; }
}

describe('TrailMap (D3 bonus: hiking map)', () => {
  let view: FakeView;

  beforeEach(() => {
    view = new FakeView();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        { provide: MapProvider, useValue: { open: () => view } },
      ],
    });
  });

  it('draws the route of the trail and the meeting point', async () => {
    const fixture = TestBed.createComponent(TrailMap);
    fixture.componentRef.setInput('trailId', 'ncc-7');
    fixture.componentRef.setInput('meetingPoint', { latitude: 45.49, longitude: -75.85 });
    await fixture.whenStable();
    TestBed.inject(HttpTestingController).expectOne('/api/trails/ncc-7/route').flush({
      trailId: 'ncc-7', name: 'Lauriault', startingPoint: { latitude: 45.48, longitude: -75.84 },
      route: [{ latitude: 45.48, longitude: -75.84 }, { latitude: 45.5, longitude: -75.86 }],
    });
    await fixture.whenStable();

    expect(view.route.length).toBe(2);
    expect(view.start).toEqual({ latitude: 45.48, longitude: -75.84 });
    expect(view.meeting).toEqual({ latitude: 45.49, longitude: -75.85 });
    expect(view.fits).toBeGreaterThan(0);
    expect(view.pick).toBeNull();
    fixture.destroy();
    expect(view.destroyed).toBe(true);
  });

  it('lets the organizer pick the meeting point when editable', async () => {
    const fixture = TestBed.createComponent(TrailMap);
    fixture.componentRef.setInput('editable', true);
    const picked: GeoPoint[] = [];
    fixture.componentInstance.meetingPointChange.subscribe((point) => picked.push(point));
    await fixture.whenStable();

    view.pick!({ latitude: 45.5, longitude: -75.9 });
    expect(picked).toEqual([{ latitude: 45.5, longitude: -75.9 }]);
    expect(fixture.nativeElement.textContent).toContain('Click on the map to choose the meeting point');
  });
});
