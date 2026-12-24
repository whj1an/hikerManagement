-- SEG3102 Project. Haojian Wang, 300411829
-- Test data for the demo and the README. The fixed UUIDs let the other seed migrations
-- (user accounts in V91, hikes in V92, ...) refer to these rows:
--   administrator account   00000000-0000-0000-0000-00000000a001  (no hiker profile; account seeded by identity)
--   organizer hiker         00000000-0000-0000-0000-00000000b001  (certified to lead every difficulty)
--   hiker                   00000000-0000-0000-0000-00000000b002  (intermediate)
--   hiker                   00000000-0000-0000-0000-00000000b003  (beginner)

INSERT INTO hikers (id, email, name, phone, date_of_birth, skill_level, home_address,
    emergency_contact_name, emergency_contact_phone, waiver_accepted_at, waiver_guardian_name,
    membership_status, membership_changed_by_kind, membership_changed_by_account_id, membership_changed_by_job_id,
    membership_changed_at,
    cert_number, cert_issue_date, cert_expiry_date, cert_organizer_level,
    cert_approved_by_kind, cert_approved_by_account_id, cert_approved_by_job_id, cert_approved_at,
    last_updated_by_kind, last_updated_by_account_id, last_updated_by_job_id, last_updated_at, version)
VALUES
    ('00000000-0000-0000-0000-00000000b001', 'organizer@cairn.test', 'Olivia Organizer', '613-555-0101',
     '1988-04-12', 'EXPERT', '75 Laurier Ave E, Ottawa, ON K1N 6N5', 'Oscar Organizer', '613-555-0102',
     '2026-09-01T13:00:00Z', NULL,
     'ACTIVE', 'SYSTEM', NULL, 'seed-data', '2026-09-01T13:00:00Z',
     'LC-2026-0001', '2026-01-15', '2028-01-14', 'MOST_DIFFICULT',
     'USER', '00000000-0000-0000-0000-00000000a001', NULL, '2026-09-01T13:00:00Z',
     'USER', '00000000-0000-0000-0000-00000000a001', NULL, '2026-09-01T13:00:00Z', 0),

    ('00000000-0000-0000-0000-00000000b002', 'hiker@cairn.test', 'Henry Hiker', '613-555-0201',
     '1995-07-30', 'INTERMEDIATE', '161 Louis-Pasteur Pvt, Ottawa, ON K1N 6N5', 'Hannah Hiker', '613-555-0202',
     '2026-09-02T13:00:00Z', NULL,
     'ACTIVE', 'SYSTEM', NULL, 'seed-data', '2026-09-02T13:00:00Z',
     NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
     'SYSTEM', NULL, 'seed-data', '2026-09-02T13:00:00Z', 0),

    ('00000000-0000-0000-0000-00000000b003', 'beginner@cairn.test', 'Bella Beginner', '613-555-0301',
     '2001-11-05', 'BEGINNER', '800 King Edward Ave, Ottawa, ON K1N 6N5', 'Ben Beginner', '613-555-0302',
     '2026-09-03T13:00:00Z', NULL,
     'ACTIVE', 'SYSTEM', NULL, 'seed-data', '2026-09-03T13:00:00Z',
     NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
     'SYSTEM', NULL, 'seed-data', '2026-09-03T13:00:00Z', 0);

-- Invitations: the seeded hikers used the first three; the rest are free for Register Hiker.
INSERT INTO invitations (code, consumed_by, version) VALUES
    ('CAIRN-SEED-001', '00000000-0000-0000-0000-00000000b001', 0),
    ('CAIRN-SEED-002', '00000000-0000-0000-0000-00000000b002', 0),
    ('CAIRN-SEED-003', '00000000-0000-0000-0000-00000000b003', 0),
    ('CAIRN-2026-A1', NULL, 0),
    ('CAIRN-2026-B2', NULL, 0),
    ('CAIRN-2026-C3', NULL, 0),
    ('CAIRN-2026-D4', NULL, 0),
    ('CAIRN-2026-E5', NULL, 0);
