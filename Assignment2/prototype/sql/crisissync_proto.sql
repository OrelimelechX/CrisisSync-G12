-- CrisisSync G12 - prototype database (Assignment 2, Part B)
-- Run in MySQL Workbench before starting the server.
-- The schema is created here by hand, never from the Java code.
-- Running it again is a full reset: the table is dropped and the 5 items return with version = 1.

CREATE DATABASE IF NOT EXISTS crisissync_proto;
USE crisissync_proto;

DROP TABLE IF EXISTS Equipment;

CREATE TABLE Equipment (
    equipment_id        INT PRIMARY KEY,
    equipment_type      VARCHAR(50) NOT NULL,
    status              VARCHAR(30) NOT NULL,
    current_station_id  INT NOT NULL,
    engine_hours        INT NOT NULL,
    last_status_update  DATETIME NOT NULL,
    version             INT NOT NULL DEFAULT 1
);

INSERT INTO Equipment VALUES
(101, 'Ambulance',           'Available',    1, 420,  NOW(), 1),
(102, 'FireTruck',           'Available',    1, 890,  NOW(), 1),
(103, 'Bulldozer',           'OutOfService', 2, 1540, NOW(), 1),
(104, 'DecontaminationTent', 'Available',    3, 110,  NOW(), 1),
(105, 'Generator',           'Reserved',     2, 630,  NOW(), 1);

-- Before each Race Condition demo: return item 101 to Available.
-- version goes up like in every other change, so a client that still holds the old version gets a Conflict.
-- UPDATE Equipment SET status = 'Available', current_station_id = 1, last_status_update = NOW(), version = version + 1 WHERE equipment_id = 101;
