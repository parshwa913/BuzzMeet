-- =============================================================================
-- Migration V2: Add OrganizerTimeZone column to Assignments
-- Run this script ONCE on any existing buzzmeet database that was created
-- before the UTC-first timezone redesign.
--
-- Safe to re-run: uses IF NOT EXISTS checks and UPDATE ... WHERE IS NULL guards.
-- =============================================================================

USE buzzmeet;

-- Ensure the MySQL session and future stored datetimes are treated as UTC
SET time_zone = '+00:00';

-- ---------------------------------------------------------------------------
-- 1. Add OrganizerTimeZone column if it does not already exist
-- ---------------------------------------------------------------------------
SET @col_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'buzzmeet'
      AND TABLE_NAME   = 'Assignments'
      AND COLUMN_NAME  = 'OrganizerTimeZone'
);

SET @add_col = IF(
    @col_exists = 0,
    'ALTER TABLE Assignments ADD COLUMN OrganizerTimeZone VARCHAR(100) NULL COMMENT ''IANA timezone of the organizer at scheduling time, e.g. Asia/Kolkata'' AFTER SecondaryTimeZoneId',
    'SELECT ''OrganizerTimeZone column already exists'' AS migration_note'
);

PREPARE stmt FROM @add_col;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 2. Back-fill OrganizerTimeZone for existing assignments using the
--    organizer's office location timezone.
--    Mapping: Location 1=Tokyo→Asia/Tokyo, 2=São Paulo→America/Sao_Paulo,
--             3=Dallas→America/Chicago, 4=Johannesburg→Africa/Johannesburg,
--             5=Berlin→Europe/Berlin
-- ---------------------------------------------------------------------------
UPDATE Assignments a
JOIN Employee e ON e.id = a.OrganizerId
SET a.OrganizerTimeZone = CASE e.location
    WHEN 1 THEN 'Asia/Tokyo'
    WHEN 2 THEN 'America/Sao_Paulo'
    WHEN 3 THEN 'America/Chicago'
    WHEN 4 THEN 'Africa/Johannesburg'
    WHEN 5 THEN 'Europe/Berlin'
    ELSE 'UTC'
END
WHERE a.OrganizerTimeZone IS NULL;

-- ---------------------------------------------------------------------------
-- 3. Verify result
-- ---------------------------------------------------------------------------
SELECT
    AssignmentId,
    MeetingTitle,
    OrganizerTimeZone,
    StartUTC,
    EndUTC
FROM Assignments
ORDER BY AssignmentId;
