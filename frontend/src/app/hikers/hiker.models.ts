// SEG3102 Project. Haojian Wang, 300411829
// Shapes of the JSON for /api/hikers (backend: adapters/web/HikerController.kt).

import { TrailDifficulty } from '../core/models';

export type SkillLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';
export type MembershipStatus = 'ACTIVE' | 'EXPIRED' | 'SUSPENDED';

export const SKILL_LEVELS: SkillLevel[] = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT'];

export const SKILL_LABELS: Record<SkillLevel, string> = {
  BEGINNER: 'Beginner',
  INTERMEDIATE: 'Intermediate',
  ADVANCED: 'Advanced',
  EXPERT: 'Expert',
};

export const MEMBERSHIP_STATUSES: MembershipStatus[] = ['ACTIVE', 'EXPIRED', 'SUSPENDED'];

export const MEMBERSHIP_LABELS: Record<MembershipStatus, string> = {
  ACTIVE: 'Active',
  EXPIRED: 'Expired',
  SUSPENDED: 'Suspended',
};

export interface EmergencyContact {
  name: string;
  phone: string;
}

// The profile of a hiker. Dates are 'YYYY-MM-DD'.
export interface HikerProfile {
  name: string;
  email: string;
  phone: string;
  homeAddress: string;
  dateOfBirth: string;
  emergencyContact: EmergencyContact;
  skillLevel: SkillLevel;
}

// Body of POST /api/hikers.
export interface RegisterHikerRequest {
  invitationCode: string;
  password: string;
  profile: HikerProfile;
  waiver: {
    accepted: boolean;
    guardianName: string | null; // only for a hiker under 18
  };
}

// Answer of the register and update calls.
export interface HikerIdResult {
  hikerId: string;
}

// A leader certification. Dates are 'YYYY-MM-DD'.
export interface LeaderCertification {
  certificateNumber: string;
  issueDate: string;
  expiryDate: string;
  organizerLevel: TrailDifficulty;
}

// Answer of GET /api/hikers/{id} and GET /api/hikers?email=...
export interface HikerDetails {
  hikerId: string;
  email: string;
  name: string;
  phone: string;
  homeAddress: string;
  dateOfBirth: string;
  emergencyContact: EmergencyContact;
  skillLevel: SkillLevel;
  membershipStatus: MembershipStatus;
  certification: LeaderCertification | null;
}
