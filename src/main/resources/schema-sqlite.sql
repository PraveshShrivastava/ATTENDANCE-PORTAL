-- Schema for SQLite (created automatically on first start)

CREATE TABLE IF NOT EXISTS teachers (
    username      TEXT PRIMARY KEY,
    full_name     TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    salt          TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS students (
    roll_no      TEXT PRIMARY KEY,
    name         TEXT NOT NULL,
    phone        TEXT,
    parent_phone TEXT,
    email        TEXT,
    semester     INTEGER NOT NULL DEFAULT 5,
    section      TEXT NOT NULL DEFAULT 'A'
);

CREATE TABLE IF NOT EXISTS subjects (
    code   TEXT PRIMARY KEY,
    name   TEXT NOT NULL,
    ia_max INTEGER NOT NULL DEFAULT 50
);

CREATE TABLE IF NOT EXISTS class_sessions (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    subject_code TEXT NOT NULL REFERENCES subjects(code) ON DELETE CASCADE,
    session_date TEXT NOT NULL,
    period       INTEGER NOT NULL DEFAULT 1,
    taken_by     TEXT,
    UNIQUE (subject_code, session_date, period)
);

CREATE TABLE IF NOT EXISTS attendance (
    session_id INTEGER NOT NULL REFERENCES class_sessions(id) ON DELETE CASCADE,
    roll_no    TEXT NOT NULL REFERENCES students(roll_no) ON DELETE CASCADE,
    status     TEXT NOT NULL CHECK (status IN ('P', 'A')),
    PRIMARY KEY (session_id, roll_no)
);

CREATE TABLE IF NOT EXISTS marks (
    roll_no      TEXT NOT NULL REFERENCES students(roll_no) ON DELETE CASCADE,
    subject_code TEXT NOT NULL REFERENCES subjects(code) ON DELETE CASCADE,
    ia1          REAL,
    ia2          REAL,
    PRIMARY KEY (roll_no, subject_code)
);

CREATE TABLE IF NOT EXISTS notifications (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    roll_no      TEXT,
    phone        TEXT,
    subject_code TEXT,
    reason       TEXT,
    message      TEXT,
    status       TEXT,
    provider     TEXT,
    response     TEXT,
    created_at   TEXT
);
