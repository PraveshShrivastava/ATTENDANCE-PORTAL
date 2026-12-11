-- Schema for MySQL 8. Run once:  mysql -u root -p < schema-mysql.sql
-- then point db.* in config.properties at MySQL. Sample data is added on first start.

CREATE DATABASE IF NOT EXISTS attendance_db;
USE attendance_db;

CREATE TABLE IF NOT EXISTS teachers (
    username      VARCHAR(50) PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    password_hash VARCHAR(200) NOT NULL,
    salt          VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS students (
    roll_no      VARCHAR(20) PRIMARY KEY,
    name         VARCHAR(100) NOT NULL,
    phone        VARCHAR(20),
    parent_phone VARCHAR(20),
    email        VARCHAR(100),
    semester     INT NOT NULL DEFAULT 5,
    section      VARCHAR(5) NOT NULL DEFAULT 'A'
);

CREATE TABLE IF NOT EXISTS subjects (
    code   VARCHAR(20) PRIMARY KEY,
    name   VARCHAR(100) NOT NULL,
    ia_max INT NOT NULL DEFAULT 50
);

CREATE TABLE IF NOT EXISTS class_sessions (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    subject_code VARCHAR(20) NOT NULL,
    session_date VARCHAR(10) NOT NULL,
    period       INT NOT NULL DEFAULT 1,
    taken_by     VARCHAR(50),
    UNIQUE (subject_code, session_date, period),
    FOREIGN KEY (subject_code) REFERENCES subjects(code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS attendance (
    session_id INT NOT NULL,
    roll_no    VARCHAR(20) NOT NULL,
    status     CHAR(1) NOT NULL CHECK (status IN ('P', 'A')),
    PRIMARY KEY (session_id, roll_no),
    FOREIGN KEY (session_id) REFERENCES class_sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (roll_no) REFERENCES students(roll_no) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS marks (
    roll_no      VARCHAR(20) NOT NULL,
    subject_code VARCHAR(20) NOT NULL,
    ia1          DOUBLE,
    ia2          DOUBLE,
    PRIMARY KEY (roll_no, subject_code),
    FOREIGN KEY (roll_no) REFERENCES students(roll_no) ON DELETE CASCADE,
    FOREIGN KEY (subject_code) REFERENCES subjects(code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS notifications (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    roll_no      VARCHAR(20),
    phone        VARCHAR(20),
    subject_code VARCHAR(20),
    reason       VARCHAR(255),
    message      TEXT,
    status       VARCHAR(20),
    provider     VARCHAR(20),
    response     TEXT,
    created_at   VARCHAR(19)
);
