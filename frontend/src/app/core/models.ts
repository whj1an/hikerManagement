// SEG3102 Project. Mark Chen, 300354734
// Shapes of the JSON exchanged with the backend web adapters (src/main/kotlin/adapters/web).

import { GeoPoint } from '../maps/map-provider';

export type Role = 'HIKER' | 'ORGANIZER' | 'ADMINISTRATOR';
export type TrailDifficulty = 'EASY' | 'MODERATE' | 'DIFFICULT' | 'MOST_DIFFICULT';
export type HikeStatus = 'OPEN' | 'FULL' | 'CLOSED' | 'CANCELLED' | 'COMPLETED';
export type TrailSeason = 'YEAR_ROUND' | 'SUMMER' | 'WINTER';

export const DIFFICULTIES: readonly TrailDifficulty[] = ['EASY', 'MODERATE', 'DIFFICULT', 'MOST_DIFFICULT'];

export const DIFFICULTY_LABELS: Record<TrailDifficulty, string> = {
  EASY: 'Easy',
  MODERATE: 'Moderate',
  DIFFICULT: 'Difficult',
  MOST_DIFFICULT: 'Most difficult',
};

/** Body of every rejected request (adapters.web.ErrorResponse). */
export interface ErrorResponse {
  code: string;
  message: string;
}

/** One hike of GET /api/hikes. */
export interface HikeSummary {
  hikeId: string;
  title: string;
  description: string;
  trailId: string;
  trailName: string;
  startingPoint: string;
  organizerName: string;
  startAt: string;
  expectedDurationMinutes: number;
  registrationDeadline: string;
  capacity: number;
  remainingSpots: number;
  difficulty: TrailDifficulty;
  status: HikeStatus;
  /** Null for visitors; true when the signed-in hiker's skill level suits the hike. */
  matchesSkill: boolean | null;
  mySignUp?: SignUpResult;
  /** D3 bonus (hiking map): where the group meets. */
  meetingPoint?: GeoPoint;
}

/** Query of GET /api/hikes. */
export interface HikeSearch {
  trailName?: string;
  date?: string;
  difficulty?: TrailDifficulty | '';
  matchingSkillOnly?: boolean;
  includeFull?: boolean;
}

/** Body of POST /api/hikes. Times are ISO-8601 strings with an offset. */
export interface CreateHikeRequest {
  title: string;
  description: string;
  trailId: string;
  startAt: string;
  expectedDurationMinutes: number;
  registrationDeadline: string;
  capacity: number;
  /** D3 bonus (hiking map): omitted to meet at the trail's starting point. */
  meetingPoint?: GeoPoint;
}

export interface CreateHikeResult {
  hikeId: string;
  status: HikeStatus;
}

export interface CancelHikeResult {
  hikeId: string;
  status: HikeStatus;
  cancelledSignUpCount: number;
}

/** One trail of GET /api/trails. */
export interface TrailSummary {
  trailId: string;
  name: string;
  difficulty: TrailDifficulty;
  openSeason: TrailSeason;
  sector: string;
  area: string;
}

export interface SignUpResult {
  signUpId: string;
  status: 'CONFIRMED' | 'WAITLISTED';
  waitlistPosition: number | null;
}

export interface HikeJobResult {
  eligible: number;
  changed: number;
  rejected: number;
}
