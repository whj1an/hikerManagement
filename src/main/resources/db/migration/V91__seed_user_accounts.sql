-- SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)
-- Test accounts for the demo and the README. Every account uses the demo password
-- Cairn-demo-2026 (stored as a BCrypt hash). The hiker accounts belong to the V90 hikers.

INSERT INTO user_accounts (id, login_email, hiker_id, roles, password_hash, password_algorithm,
    password_changed_at, enabled, version)
VALUES
    ('00000000-0000-0000-0000-00000000a001', 'admin@cairn.test', NULL, 'ADMINISTRATOR',
     '$2y$10$H01/zuPk0.xfxNdawxnvv.mJwPQcTk6sG37.SNlFfVkNsfIvIzlf.', 'bcrypt', '2026-09-01T13:00:00Z', TRUE, 0),
    ('00000000-0000-0000-0000-00000000c001', 'organizer@cairn.test', '00000000-0000-0000-0000-00000000b001', 'HIKER',
     '$2y$10$H01/zuPk0.xfxNdawxnvv.mJwPQcTk6sG37.SNlFfVkNsfIvIzlf.', 'bcrypt', '2026-09-01T13:00:00Z', TRUE, 0),
    ('00000000-0000-0000-0000-00000000c002', 'hiker@cairn.test', '00000000-0000-0000-0000-00000000b002', 'HIKER',
     '$2y$10$H01/zuPk0.xfxNdawxnvv.mJwPQcTk6sG37.SNlFfVkNsfIvIzlf.', 'bcrypt', '2026-09-02T13:00:00Z', TRUE, 0),
    ('00000000-0000-0000-0000-00000000c003', 'beginner@cairn.test', '00000000-0000-0000-0000-00000000b003', 'HIKER',
     '$2y$10$H01/zuPk0.xfxNdawxnvv.mJwPQcTk6sG37.SNlFfVkNsfIvIzlf.', 'bcrypt', '2026-09-03T13:00:00Z', TRUE, 0);
