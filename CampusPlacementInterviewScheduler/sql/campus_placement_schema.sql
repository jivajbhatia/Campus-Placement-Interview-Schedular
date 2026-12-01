-- ============================================================================
-- JAVA-P078: Campus Placement Interview Scheduler
-- Database Schema and Sample Seed Data (MySQL 8.x / 9.x compatible)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS campus_placement_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE campus_placement_db;

-- Drop tables in reverse foreign-key order for clean re-initialization
DROP TABLE IF EXISTS interviews;
DROP TABLE IF EXISTS interview_slots;
DROP TABLE IF EXISTS applications;
DROP TABLE IF EXISTS interviewers;
DROP TABLE IF EXISTS interview_panels;
DROP TABLE IF EXISTS job_roles;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS companies;

-- 1. Companies Table
CREATE TABLE companies (
    company_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    industry VARCHAR(80) NOT NULL,
    location VARCHAR(120) NOT NULL,
    contact_person VARCHAR(100) NOT NULL,
    contact_email VARCHAR(120) NOT NULL,
    contact_phone VARCHAR(20) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Job Roles Table
CREATE TABLE job_roles (
    role_id INT AUTO_INCREMENT PRIMARY KEY,
    company_id INT NOT NULL,
    title VARCHAR(120) NOT NULL,
    description TEXT NOT NULL,
    required_skills VARCHAR(255) NOT NULL,
    min_cgpa DECIMAL(4, 2) NOT NULL DEFAULT 6.00,
    package_lpa DECIMAL(6, 2) NOT NULL,
    max_openings INT NOT NULL DEFAULT 5,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_job_roles_company
        FOREIGN KEY (company_id) REFERENCES companies(company_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT chk_min_cgpa CHECK (min_cgpa >= 0.00 AND min_cgpa <= 10.00),
    CONSTRAINT chk_package_lpa CHECK (package_lpa > 0),
    UNIQUE KEY uk_company_role (company_id, title)
);

-- 3. Interview Panels Table
CREATE TABLE interview_panels (
    panel_id INT AUTO_INCREMENT PRIMARY KEY,
    company_id INT NOT NULL,
    role_id INT NULL,
    panel_name VARCHAR(100) NOT NULL,
    room_or_link VARCHAR(150) NOT NULL,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_panels_company
        FOREIGN KEY (company_id) REFERENCES companies(company_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_panels_role
        FOREIGN KEY (role_id) REFERENCES job_roles(role_id)
        ON DELETE SET NULL
        ON UPDATE CASCADE,
    UNIQUE KEY uk_company_panel (company_id, panel_name)
);

-- 4. Interviewers Table
CREATE TABLE interviewers (
    interviewer_id INT AUTO_INCREMENT PRIMARY KEY,
    panel_id INT NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    designation VARCHAR(100) NOT NULL,
    expertise VARCHAR(150) NOT NULL,
    CONSTRAINT fk_interviewers_panel
        FOREIGN KEY (panel_id) REFERENCES interview_panels(panel_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);

-- 5. Students Table
CREATE TABLE students (
    student_id INT AUTO_INCREMENT PRIMARY KEY,
    roll_number VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    department VARCHAR(60) NOT NULL,
    cgpa DECIMAL(4, 2) NOT NULL,
    skills VARCHAR(255) NOT NULL,
    is_eligible BOOLEAN NOT NULL DEFAULT TRUE,
    is_placed BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_student_cgpa CHECK (cgpa >= 0.00 AND cgpa <= 10.00)
);

-- 6. Placement Applications Table
CREATE TABLE applications (
    application_id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    role_id INT NOT NULL,
    status ENUM('PENDING', 'SHORTLISTED', 'REJECTED', 'SELECTED') NOT NULL DEFAULT 'PENDING',
    preferred_slot VARCHAR(60) DEFAULT 'Morning',
    applied_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_applications_student
        FOREIGN KEY (student_id) REFERENCES students(student_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_applications_role
        FOREIGN KEY (role_id) REFERENCES job_roles(role_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    UNIQUE KEY uk_student_role (student_id, role_id)
);

-- 7. Interview Slots Table
CREATE TABLE interview_slots (
    slot_id INT AUTO_INCREMENT PRIMARY KEY,
    panel_id INT NOT NULL,
    slot_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    is_booked BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_slots_panel
        FOREIGN KEY (panel_id) REFERENCES interview_panels(panel_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT chk_slot_time CHECK (end_time > start_time),
    UNIQUE KEY uk_panel_slot_time (panel_id, slot_date, start_time, end_time)
);

-- 8. Interviews Table
CREATE TABLE interviews (
    interview_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    slot_id INT NOT NULL,
    status ENUM('SCHEDULED', 'COMPLETED', 'RESCHEDULED', 'CANCELLED') NOT NULL DEFAULT 'SCHEDULED',
    outcome ENUM('PENDING', 'SELECTED', 'REJECTED', 'ON_HOLD') NOT NULL DEFAULT 'PENDING',
    remarks VARCHAR(255) DEFAULT 'Initial interview scheduled',
    scheduled_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_interviews_application
        FOREIGN KEY (application_id) REFERENCES applications(application_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_interviews_slot
        FOREIGN KEY (slot_id) REFERENCES interview_slots(slot_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
);

-- ============================================================================
-- SAMPLE SEED DATA FOR DEMONSTRATION
-- ============================================================================

INSERT INTO companies (name, industry, location, contact_person, contact_email, contact_phone) VALUES
('TechNova Systems', 'Software & Cloud', 'Bengaluru', 'Ananya Sharma', 'ananya.sharma@technova.in', '9876543210'),
('FinEdge Analytics', 'FinTech', 'Hyderabad', 'Rohan Mehta', 'rohan.mehta@finedge.co', '9822334455'),
('CloudPulse Labs', 'DevOps & SaaS', 'Pune', 'Priya Nair', 'priya.nair@cloudpulse.io', '9811223344'),
('DataOrbit AI', 'Artificial Intelligence', 'Gurugram', 'Vikram Verma', 'vikram.verma@dataorbit.ai', '9899001122');

INSERT INTO job_roles (company_id, title, description, required_skills, min_cgpa, package_lpa, max_openings, is_active) VALUES
(1, 'Software Engineer Intern', 'Backend services development using Java and MySQL.', 'Java, SQL, OOP, DSA', 7.00, 10.50, 6, TRUE),
(1, 'Cloud Associate', 'Manage microservices deployment and monitoring.', 'Java, Linux, Docker, Git', 7.50, 12.00, 4, TRUE),
(2, 'Java Backend Developer', 'Build high-throughput payment and ledger APIs.', 'Java, JDBC, MySQL, Spring', 7.50, 14.00, 3, TRUE),
(3, 'Platform Engineer Trainee', 'Automate CI/CD pipelines and backend tooling.', 'Java, Python, Linux, SQL', 6.50, 9.00, 5, TRUE),
(4, 'Data Engineering Intern', 'Develop ETL pipelines and analytics workflows.', 'Python, SQL, Java, DSA', 8.00, 15.00, 2, TRUE);

INSERT INTO interview_panels (company_id, role_id, panel_name, room_or_link, is_available) VALUES
(1, 1, 'TechNova Panel A', 'Placement Block - Room 201', TRUE),
(1, 2, 'TechNova Cloud Panel', 'Placement Block - Room 202', TRUE),
(2, 3, 'FinEdge Core Java Panel', 'https://meet.finedge.co/java-panel', TRUE),
(3, 4, 'CloudPulse Ops Panel', 'Seminar Hall B - Desk 3', TRUE),
(4, 5, 'DataOrbit AI Panel', 'https://meet.dataorbit.ai/room1', TRUE);

INSERT INTO interviewers (panel_id, name, email, phone, designation, expertise) VALUES
(1, 'Siddharth Rao', 'siddharth.rao@technova.in', '9000112233', 'Senior SDE', 'Java, System Design, DSA'),
(1, 'Meera Krishnan', 'meera.k@technova.in', '9000112234', 'Tech Lead', 'MySQL, OOP, Concurrency'),
(2, 'Arjun Kapoor', 'arjun.kapoor@technova.in', '9000112235', 'Cloud Architect', 'Docker, Linux, Microservices'),
(3, 'Neha Kulkarni', 'neha.kulkarni@finedge.co', '9000223344', 'Principal Engineer', 'Core Java, JDBC, FinTech APIs'),
(4, 'Karan Malhotra', 'karan.m@cloudpulse.io', '9000334455', 'DevOps Manager', 'CI/CD, Linux, SQL'),
(5, 'Dr. Kavita Iyer', 'kavita.iyer@dataorbit.ai', '9000445566', 'Lead Data Engineer', 'Python, SQL, Distributed Systems');

INSERT INTO students (roll_number, name, email, phone, department, cgpa, skills, is_eligible, is_placed) VALUES
('24CSE001', 'Aarav Sharma', 'aarav.sharma@college.edu', '9111223301', 'CSE', 8.65, 'Java, SQL, OOP, DSA, Git', TRUE, FALSE),
('24CSE002', 'Diya Patel', 'diya.patel@college.edu', '9111223302', 'CSE', 9.10, 'Java, JDBC, MySQL, Spring, DSA', TRUE, FALSE),
('24CSE003', 'Kabir Verma', 'kabir.verma@college.edu', '9111223303', 'CSE', 7.80, 'Java, Python, SQL, Linux', TRUE, FALSE),
('24IT004', 'Sneha Reddy', 'sneha.reddy@college.edu', '9111223304', 'IT', 8.20, 'Java, Docker, Linux, Git, SQL', TRUE, FALSE),
('24ECE005', 'Rohan Gupta', 'rohan.gupta@college.edu', '9111223305', 'ECE', 6.40, 'C++, Python, SQL', TRUE, FALSE),
('24CSE006', 'Anjali Nair', 'anjali.nair@college.edu', '9111223306', 'CSE', 8.95, 'Python, SQL, Java, DSA, OOP', TRUE, FALSE);

INSERT INTO applications (student_id, role_id, status, preferred_slot) VALUES
(1, 1, 'SHORTLISTED', 'Morning (09:30 - 12:30)'),
(2, 3, 'SHORTLISTED', 'Morning (09:30 - 12:30)'),
(3, 4, 'SHORTLISTED', 'Afternoon (14:00 - 17:00)'),
(4, 2, 'PENDING', 'Morning (09:30 - 12:30)'),
(6, 5, 'SHORTLISTED', 'Afternoon (14:00 - 17:00)'),
(1, 3, 'PENDING', 'Afternoon (14:00 - 17:00)');

INSERT INTO interview_slots (panel_id, slot_date, start_time, end_time, is_booked) VALUES
(1, '2026-12-05', '09:30:00', '10:30:00', TRUE),
(1, '2026-12-05', '10:45:00', '11:45:00', FALSE),
(1, '2026-12-05', '14:00:00', '15:00:00', FALSE),
(2, '2026-12-05', '11:00:00', '12:00:00', FALSE),
(3, '2026-12-05', '09:30:00', '10:30:00', TRUE),
(3, '2026-12-06', '10:00:00', '11:00:00', FALSE),
(4, '2026-12-06', '14:00:00', '15:00:00', TRUE),
(5, '2026-12-06', '15:30:00', '16:30:00', TRUE);

INSERT INTO interviews (application_id, slot_id, status, outcome, remarks) VALUES
(1, 1, 'SCHEDULED', 'PENDING', 'Technical Round 1 - Core Java and DSA'),
(2, 5, 'COMPLETED', 'SELECTED', 'Strong JDBC & OOP fundamentals; offer extended'),
(3, 7, 'RESCHEDULED', 'PENDING', 'Moved to afternoon slot per panel availability'),
(5, 8, 'CANCELLED', 'PENDING', 'Candidate requested cancellation due to exam clash');

-- Reflect completed selection on application & student for consistency
UPDATE applications SET status = 'SELECTED' WHERE application_id = 2;
UPDATE students SET is_placed = TRUE WHERE student_id = 2;
UPDATE interview_slots SET is_booked = FALSE WHERE slot_id = 8;
