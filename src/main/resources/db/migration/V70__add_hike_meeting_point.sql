-- SEG3102 Project. Mark Chen, 300354734
-- D3 bonus (hiking map): the meeting point of a hike (domain.hikes.Hike.meetingPoint).
-- Numbered after V60 because existing hikes take the starting point of their trail (trails table).

ALTER TABLE hikes
    ADD COLUMN meeting_latitude  DOUBLE PRECISION,
    ADD COLUMN meeting_longitude DOUBLE PRECISION;

UPDATE hikes h
SET meeting_latitude = t.latitude, meeting_longitude = t.longitude
FROM trails t
WHERE t.id = h.trail_id;

ALTER TABLE hikes
    ALTER COLUMN meeting_latitude  SET NOT NULL,
    ALTER COLUMN meeting_longitude SET NOT NULL,
    ADD CONSTRAINT ck_hikes_meeting_point
        CHECK (meeting_latitude BETWEEN -90 AND 90 AND meeting_longitude BETWEEN -180 AND 180);
