-- TerraWatch Disaster Management System
-- MySQL 8.4 Schema DDL

CREATE DATABASE IF NOT EXISTS terrawatch_dms
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE terrawatch_dms;

CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(180) NOT NULL UNIQUE,
  full_name VARCHAR(120) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('ROLE_ADMIN', 'ROLE_AUTHORITY', 'ROLE_RESCUER') NOT NULL,
  department VARCHAR(120) DEFAULT NULL,
  phone VARCHAR(40) UNIQUE DEFAULT NULL,
  radio_callsign VARCHAR(40) DEFAULT NULL,
  assigned_region VARCHAR(120) DEFAULT NULL,
  assigned_team_id BIGINT NULL,
  duty_status VARCHAR(20) NOT NULL DEFAULT 'OFF_DUTY',
  shift_started_at TIMESTAMP NULL DEFAULT NULL,
  last_login_at TIMESTAMP NULL DEFAULT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS registered_villages (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  census_code VARCHAR(64) NOT NULL UNIQUE,
  name VARCHAR(160) NOT NULL,
  district VARCHAR(120) NOT NULL,
  latitude DECIMAL(10, 7) NOT NULL,
  longitude DECIMAL(10, 7) NOT NULL,
  boundary_radius_km DECIMAL(6, 2) NOT NULL DEFAULT 2.00,
  estimated_population INT NOT NULL DEFAULT 0,
  INDEX idx_reg_coords (latitude, longitude)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS unregistered_villages (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  detection_code VARCHAR(64) NOT NULL UNIQUE,
  provisional_name VARCHAR(160) NOT NULL,
  latitude DECIMAL(10, 7) NOT NULL,
  longitude DECIMAL(10, 7) NOT NULL,
  nearest_registered_name VARCHAR(160) DEFAULT NULL,
  distance_from_nearest_km DECIMAL(7, 2) DEFAULT NULL,
  estimated_households INT NOT NULL DEFAULT 0,
  geocode_reference VARCHAR(255) DEFAULT NULL,
  source ENUM('SATELLITE_SCAN', 'FIELD_REPORT', 'PIN_DROP') NOT NULL DEFAULT 'SATELLITE_SCAN',
  verification_status ENUM('DETECTED', 'AUTHORITY_NOTIFIED', 'VERIFIED', 'REGISTERED') NOT NULL DEFAULT 'DETECTED',
  detected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  verified_at TIMESTAMP NULL DEFAULT NULL,
  INDEX idx_unreg_status (verification_status),
  INDEX idx_unreg_coords (latitude, longitude)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS disaster_incidents (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  incident_code VARCHAR(64) NOT NULL UNIQUE,
  title VARCHAR(180) NOT NULL,
  disaster_type ENUM('FLOOD', 'LANDSLIDE', 'WILDFIRE', 'EARTHQUAKE', 'CYCLONE', 'DAM_BREACH') NOT NULL,
  severity ENUM('LOW', 'MODERATE', 'HIGH', 'CRITICAL') NOT NULL,
  status ENUM('OPEN', 'DISPATCHED', 'CONTAINED', 'RESOLVED') NOT NULL DEFAULT 'OPEN',
  latitude DECIMAL(10, 7) NOT NULL,
  longitude DECIMAL(10, 7) NOT NULL,
  impact_radius_km DECIMAL(6, 2) NOT NULL DEFAULT 3.00,
  estimated_affected INT NOT NULL DEFAULT 0,
  notes TEXT,
  unregistered_village_id BIGINT NULL,
  reported_by_id BIGINT NULL,
  reported_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_inc_unreg_village FOREIGN KEY (unregistered_village_id) REFERENCES unregistered_villages(id) ON DELETE SET NULL,
  CONSTRAINT fk_inc_reported_by FOREIGN KEY (reported_by_id) REFERENCES users(id) ON DELETE SET NULL,
  INDEX idx_inc_status_sev (status, severity),
  INDEX idx_inc_coords (latitude, longitude)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS rescue_teams (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  callsign VARCHAR(64) NOT NULL UNIQUE,
  team_name VARCHAR(160) NOT NULL,
  specialty ENUM('MEDICAL', 'SEARCH_RESCUE', 'EVACUATION', 'HAZMAT', 'AERIAL_SUPPORT') NOT NULL,
  base_latitude DECIMAL(10, 7) NOT NULL,
  base_longitude DECIMAL(10, 7) NOT NULL,
  capacity INT NOT NULL DEFAULT 12,
  status ENUM('AVAILABLE', 'EN_ROUTE', 'ON_SITE', 'OFF_DUTY') NOT NULL DEFAULT 'AVAILABLE',
  commander_name VARCHAR(120) DEFAULT NULL,
  radio_channel VARCHAR(40) DEFAULT NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_team_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dispatch_assignments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  incident_id BIGINT NOT NULL,
  rescue_team_id BIGINT NOT NULL,
  assigned_by_id BIGINT NULL,
  distance_km DECIMAL(8, 2) DEFAULT NULL,
  eta_minutes INT DEFAULT NULL,
  route_polyline MEDIUMTEXT DEFAULT NULL,
  assignment_status ENUM('DISPATCHED', 'EN_ROUTE', 'ON_SITE', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'DISPATCHED',
  dispatched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  arrived_at TIMESTAMP NULL DEFAULT NULL,
  completed_at TIMESTAMP NULL DEFAULT NULL,
  CONSTRAINT fk_disp_inc FOREIGN KEY (incident_id) REFERENCES disaster_incidents(id) ON DELETE CASCADE,
  CONSTRAINT fk_disp_team FOREIGN KEY (rescue_team_id) REFERENCES rescue_teams(id) ON DELETE CASCADE,
  CONSTRAINT fk_disp_user FOREIGN KEY (assigned_by_id) REFERENCES users(id) ON DELETE SET NULL,
  INDEX idx_disp_status (assignment_status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS authority_alerts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  alert_type ENUM('UNREGISTERED_VILLAGE', 'INCIDENT_REPORTED', 'TEAM_DISPATCHED', 'STATUS_UPDATE') NOT NULL,
  severity ENUM('LOW', 'MODERATE', 'HIGH', 'CRITICAL') NOT NULL,
  title VARCHAR(180) NOT NULL,
  message TEXT NOT NULL,
  incident_id BIGINT NULL,
  unregistered_village_id BIGINT NULL,
  acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
  acknowledged_by_id BIGINT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  acknowledged_at TIMESTAMP NULL DEFAULT NULL,
  CONSTRAINT fk_alert_inc FOREIGN KEY (incident_id) REFERENCES disaster_incidents(id) ON DELETE SET NULL,
  CONSTRAINT fk_alert_unreg FOREIGN KEY (unregistered_village_id) REFERENCES unregistered_villages(id) ON DELETE SET NULL,
  CONSTRAINT fk_alert_ack_user FOREIGN KEY (acknowledged_by_id) REFERENCES users(id) ON DELETE SET NULL,
  INDEX idx_alert_ack_created (acknowledged, created_at DESC)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS field_reports (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  report_code VARCHAR(24) NOT NULL UNIQUE,
  report_type ENUM('CASUALTY_UPDATE', 'ROAD_BLOCKED', 'SUPPLY_REQUEST', 'VILLAGE_SIGHTING', 'ALL_CLEAR') NOT NULL,
  urgency ENUM('LOW', 'MODERATE', 'HIGH', 'CRITICAL') NOT NULL,
  title VARCHAR(160) NOT NULL,
  summary TEXT NOT NULL,
  affected_count INT NOT NULL DEFAULT 0,
  supplies_needed VARCHAR(300) DEFAULT NULL,
  latitude DECIMAL(10, 7) DEFAULT NULL,
  longitude DECIMAL(10, 7) DEFAULT NULL,
  submitted_by VARCHAR(120) NOT NULL,
  submitted_by_email VARCHAR(180) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_report_created (created_at DESC)
) ENGINE=InnoDB;
