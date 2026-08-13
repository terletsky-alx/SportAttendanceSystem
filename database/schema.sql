-- ============================================================
-- СХЕМА БД ДЛЯ СИСТЕМЫ АНАЛИЗА ПОСЕЩАЕМОСТИ СПОРТИВНЫХ СЕКЦИЙ
-- СУБД: PostgreSQL 14+
-- Нормальная форма: 3НФ
-- ============================================================

-- Сначала удаляем существующие таблицы (в правильном порядке из-за FK)
DROP TABLE IF EXISTS loads CASCADE;
DROP TABLE IF EXISTS attendance CASCADE;
DROP TABLE IF EXISTS sessions CASCADE;
DROP TABLE IF EXISTS schedule CASCADE;
DROP TABLE IF EXISTS group_members CASCADE;
DROP TABLE IF EXISTS applications CASCADE;
DROP TABLE IF EXISTS sport_groups CASCADE;
DROP TABLE IF EXISTS users CASCADE;

DROP TYPE IF EXISTS user_role;
DROP TYPE IF EXISTS attendance_status;
DROP TYPE IF EXISTS load_intensity;
DROP TYPE IF EXISTS application_status;

-- ENUM типы
CREATE TYPE user_role AS ENUM ('admin', 'trainer', 'athlete');
CREATE TYPE attendance_status AS ENUM ('present', 'absent', 'excused');
CREATE TYPE load_intensity AS ENUM ('low', 'medium', 'high');
CREATE TYPE application_status AS ENUM ('pending', 'approved', 'rejected');

-- ------------------------------------------------------------
-- Таблица пользователей
-- ------------------------------------------------------------
CREATE TABLE users (
    user_id       SERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(100) NOT NULL UNIQUE,
    phone         VARCHAR(20),
    birth_date    DATE,
    role          user_role    NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_username ON users(username);

-- ------------------------------------------------------------
-- Таблица спортивных групп
-- ------------------------------------------------------------
CREATE TABLE sport_groups (
    group_id     SERIAL PRIMARY KEY,
    group_name   VARCHAR(100) NOT NULL,
    sport_type   VARCHAR(100) NOT NULL,
    trainer_id   INTEGER      NOT NULL,
    max_members  INTEGER      NOT NULL DEFAULT 15 CHECK (max_members > 0),
    price        DECIMAL(8,2) NOT NULL DEFAULT 0 CHECK (price >= 0),
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_group_trainer FOREIGN KEY (trainer_id)
        REFERENCES users(user_id) ON DELETE RESTRICT
);

CREATE INDEX idx_groups_trainer ON sport_groups(trainer_id);

-- ------------------------------------------------------------
-- Связь спортсменов с группами (многие ко многим)
-- ------------------------------------------------------------
CREATE TABLE group_members (
    member_id  SERIAL PRIMARY KEY,
    group_id   INTEGER NOT NULL,
    user_id    INTEGER NOT NULL,
    joined_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_active  BOOLEAN   NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_member_group FOREIGN KEY (group_id)
        REFERENCES sport_groups(group_id) ON DELETE CASCADE,
    CONSTRAINT fk_member_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT uq_group_user UNIQUE (group_id, user_id)
);

-- ------------------------------------------------------------
-- Заявки на зачисление
-- ------------------------------------------------------------
CREATE TABLE applications (
    application_id SERIAL PRIMARY KEY,
    user_id        INTEGER NOT NULL,
    group_id       INTEGER NOT NULL,
    status         application_status NOT NULL DEFAULT 'pending',
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at     TIMESTAMP,
    CONSTRAINT fk_app_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_app_group FOREIGN KEY (group_id)
        REFERENCES sport_groups(group_id) ON DELETE CASCADE
);

CREATE INDEX idx_applications_user ON applications(user_id);
CREATE INDEX idx_applications_group ON applications(group_id);
CREATE INDEX idx_applications_status ON applications(status);

-- ------------------------------------------------------------
-- Расписание занятий
-- ------------------------------------------------------------
CREATE TABLE schedule (
    schedule_id      SERIAL PRIMARY KEY,
    group_id         INTEGER NOT NULL,
    trainer_id       INTEGER NOT NULL,
    day_of_week      SMALLINT NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time       TIME NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    location         VARCHAR(100),
    is_active        BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_schedule_group FOREIGN KEY (group_id)
        REFERENCES sport_groups(group_id) ON DELETE CASCADE,
    CONSTRAINT fk_schedule_trainer FOREIGN KEY (trainer_id)
        REFERENCES users(user_id) ON DELETE RESTRICT
);

-- ------------------------------------------------------------
-- Состоявшиеся занятия (сессии)
-- ------------------------------------------------------------
CREATE TABLE sessions (
    session_id       SERIAL PRIMARY KEY,
    schedule_id      INTEGER,
    group_id         INTEGER NOT NULL,
    trainer_id       INTEGER NOT NULL,
    session_date     DATE NOT NULL,
    start_time       TIME NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    notes            TEXT,
    created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_session_schedule FOREIGN KEY (schedule_id)
        REFERENCES schedule(schedule_id) ON DELETE SET NULL,
    CONSTRAINT fk_session_group FOREIGN KEY (group_id)
        REFERENCES sport_groups(group_id) ON DELETE CASCADE,
    CONSTRAINT fk_session_trainer FOREIGN KEY (trainer_id)
        REFERENCES users(user_id) ON DELETE RESTRICT
);

CREATE INDEX idx_sessions_group ON sessions(group_id);
CREATE INDEX idx_sessions_date ON sessions(session_date);

-- ------------------------------------------------------------
-- Посещаемость
-- ------------------------------------------------------------
CREATE TABLE attendance (
    attendance_id SERIAL PRIMARY KEY,
    session_id    INTEGER NOT NULL,
    user_id       INTEGER NOT NULL,
    status        attendance_status NOT NULL,
    marked_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attendance_session FOREIGN KEY (session_id)
        REFERENCES sessions(session_id) ON DELETE CASCADE,
    CONSTRAINT fk_attendance_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT uq_attendance UNIQUE (session_id, user_id)
);

CREATE INDEX idx_attendance_user ON attendance(user_id);
CREATE INDEX idx_attendance_session ON attendance(session_id);

-- ------------------------------------------------------------
-- Тренировочные нагрузки
-- ------------------------------------------------------------
CREATE TABLE loads (
    load_id          SERIAL PRIMARY KEY,
    session_id       INTEGER NOT NULL,
    user_id          INTEGER NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes >= 0),
    intensity        load_intensity NOT NULL,
    load_value       DECIMAL(8,2) NOT NULL CHECK (load_value >= 0),
    notes            TEXT,
    CONSTRAINT fk_load_session FOREIGN KEY (session_id)
        REFERENCES sessions(session_id) ON DELETE CASCADE,
    CONSTRAINT fk_load_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT uq_load UNIQUE (session_id, user_id)
);

CREATE INDEX idx_loads_user ON loads(user_id);
CREATE INDEX idx_loads_session ON loads(session_id);
