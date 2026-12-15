-- Birth and Death Register (Government & Public Services)
-- MySQL 8.0+ Schema and Sample Seed Data

CREATE DATABASE IF NOT EXISTS birth_death_register
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE birth_death_register;

-- 1. Hospitals Table
CREATE TABLE IF NOT EXISTS hospitals (
    hospital_id INT AUTO_INCREMENT PRIMARY KEY,
    registration_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    hospital_type ENUM('GOVERNMENT', 'PRIVATE', 'MATERNITY_CENTER', 'PRIMARY_HEALTH_CENTER') NOT NULL DEFAULT 'GOVERNMENT',
    district VARCHAR(100) NOT NULL,
    state_name VARCHAR(100) NOT NULL,
    contact_number VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Vital Records Table (Birth & Death)
CREATE TABLE IF NOT EXISTS records (
    record_id INT AUTO_INCREMENT PRIMARY KEY,
    registration_no VARCHAR(40) NOT NULL UNIQUE,
    record_type ENUM('BIRTH', 'DEATH') NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    gender ENUM('MALE', 'FEMALE', 'OTHER') NOT NULL,
    event_date DATE NOT NULL,
    event_time TIME NULL,
    place_of_event VARCHAR(150) NOT NULL,
    hospital_id INT NULL,
    father_name VARCHAR(120) NOT NULL,
    mother_name VARCHAR(120) NOT NULL,
    informant_name VARCHAR(120) NOT NULL,
    cause_of_death VARCHAR(255) NULL,
    permanent_address VARCHAR(255) NOT NULL,
    status ENUM('PENDING', 'VERIFIED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_records_hospital
        FOREIGN KEY (hospital_id) REFERENCES hospitals(hospital_id)
        ON UPDATE CASCADE
        ON DELETE SET NULL
);

-- 3. Certificates Table
CREATE TABLE IF NOT EXISTS certificates (
    certificate_id INT AUTO_INCREMENT PRIMARY KEY,
    certificate_no VARCHAR(40) NOT NULL UNIQUE,
    record_id INT NOT NULL UNIQUE,
    issue_date DATE NOT NULL,
    issuing_authority VARCHAR(150) NOT NULL,
    registrar_name VARCHAR(120) NOT NULL,
    remarks VARCHAR(255) NULL,
    certificate_status ENUM('ISSUED', 'REVOKED') NOT NULL DEFAULT 'ISSUED',
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_certificates_record
        FOREIGN KEY (record_id) REFERENCES records(record_id)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

-- Indexes for fast searching in public service portals
CREATE INDEX idx_records_type_status ON records(record_type, status);
CREATE INDEX idx_records_event_date ON records(event_date);
CREATE INDEX idx_certificates_status ON certificates(certificate_status);

-- Sample Seed Data: Hospitals
INSERT IGNORE INTO hospitals (hospital_id, registration_code, name, hospital_type, district, state_name, contact_number) VALUES
(1, 'HOSP-GOV-001', 'District Civil General Hospital', 'GOVERNMENT', 'Central District', 'National Capital Territory', '011-23451001'),
(2, 'HOSP-GOV-002', 'State Maternal & Child Care Center', 'MATERNITY_CENTER', 'North District', 'National Capital Territory', '011-23451002'),
(3, 'HOSP-PVT-003', 'CityCare Multi-Specialty Hospital', 'PRIVATE', 'East District', 'National Capital Territory', '011-23451003'),
(4, 'HOSP-PHC-004', 'Sunrise Primary Health Center', 'PRIMARY_HEALTH_CENTER', 'South District', 'National Capital Territory', '011-23451004');

-- Sample Seed Data: Vital Records
INSERT IGNORE INTO records (
    record_id, registration_no, record_type, full_name, gender, event_date, event_time,
    place_of_event, hospital_id, father_name, mother_name, informant_name, cause_of_death, permanent_address, status
) VALUES
(1, 'REG-B-2026-0001', 'BIRTH', 'Aarav Sharma', 'MALE', '2026-08-14', '06:42:00',
 'District Civil General Hospital', 1, 'Rajesh Sharma', 'Meera Sharma', 'Rajesh Sharma', NULL, '14 Civic Lines, Central District', 'VERIFIED'),
(2, 'REG-B-2026-0002', 'BIRTH', 'Ananya Verma', 'FEMALE', '2026-09-02', '14:15:00',
 'State Maternal & Child Care Center', 2, 'Vikram Verma', 'Pooja Verma', 'Vikram Verma', NULL, '22 Rose Avenue, North District', 'VERIFIED'),
(3, 'REG-B-2026-0003', 'BIRTH', 'Kabir Nair', 'MALE', '2026-10-19', '22:05:00',
 'CityCare Multi-Specialty Hospital', 3, 'Suresh Nair', 'Lakshmi Nair', 'Dr. R. Menon', NULL, '88 Lake View Road, East District', 'PENDING'),
(4, 'REG-D-2026-0001', 'DEATH', 'Harish Chandra Gupta', 'MALE', '2026-09-11', '03:30:00',
 'District Civil General Hospital', 1, 'Late Ramesh Gupta', 'Late Savitri Gupta', 'Nitin Gupta', 'Natural Causes / Cardiac Arrest', '09 Old Market Street, Central District', 'VERIFIED'),
(5, 'REG-D-2026-0002', 'DEATH', 'Kamala Devi', 'FEMALE', '2026-11-05', '17:50:00',
 'Sunrise Primary Health Center', 4, 'Late Mohan Lal', 'Late Shanti Devi', 'Sunil Kumar', 'Acute Respiratory Failure', '45 Green Park Colony, South District', 'PENDING');

-- Sample Seed Data: Certificates
INSERT IGNORE INTO certificates (
    certificate_id, certificate_no, record_id, issue_date, issuing_authority, registrar_name, remarks, certificate_status
) VALUES
(1, 'CERT-B-2026-1001', 1, '2026-08-20', 'Municipal Civil Registration Office - Central', 'S. K. Deshmukh (Registrar)', 'Verified against hospital birth register', 'ISSUED'),
(2, 'CERT-B-2026-1002', 2, '2026-09-08', 'Municipal Civil Registration Office - North', 'A. K. Malhotra (Registrar)', 'Issued within statutory timeline', 'ISSUED'),
(3, 'CERT-D-2026-2001', 4, '2026-09-15', 'Municipal Civil Registration Office - Central', 'S. K. Deshmukh (Registrar)', 'Medical cause verified by attending physician', 'ISSUED');
