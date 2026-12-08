-- Academic ERP - Use Case 6.1: Student Fee Payment
-- Implementation schema for MySQL (MariaDB).
-- Run this script first, then alter_001_constraints.sql and insert_001_seed.sql.
-- Table and column names follow the Academic-ERP reference for the fee-payment slice.

-- Login identity for every actor. The role decides which profile table links to it.
CREATE TABLE IF NOT EXISTS users (
    user_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    email           VARCHAR(120)    NOT NULL,
    first_name      VARCHAR(60)     NOT NULL,
    last_name       VARCHAR(60)     NOT NULL,
    role            VARCHAR(10)     NOT NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_users_email (email),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'STUDENT'))
) ENGINE = InnoDB;

-- Student profile. student_id reuses the user_id so the join is one-to-one.
CREATE TABLE IF NOT EXISTS Students (
    student_id      BIGINT UNSIGNED NOT NULL,
    roll_number     VARCHAR(20)     NOT NULL,
    PRIMARY KEY (student_id),
    UNIQUE KEY uq_students_roll_number (roll_number),
    CONSTRAINT fk_students_user
        FOREIGN KEY (student_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB;

-- Admin profile. admin_id reuses the user_id and the staff code is kept unique.
CREATE TABLE IF NOT EXISTS Employees (
    admin_id        BIGINT UNSIGNED NOT NULL,
    employee_code   VARCHAR(20)     NOT NULL,
    PRIMARY KEY (admin_id),
    UNIQUE KEY uq_employees_employee_code (employee_code),
    CONSTRAINT fk_employees_user
        FOREIGN KEY (admin_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB;

-- Bills carry the admin who raised them.
CREATE TABLE IF NOT EXISTS Bills (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    description     VARCHAR(255)    NOT NULL,
    amount          DECIMAL(12, 2)  NOT NULL,
    bill_date       DATE            NOT NULL,
    deadline        DATE            NOT NULL,
    created_by      BIGINT UNSIGNED NOT NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_bills_created_by (created_by),
    CONSTRAINT fk_bills_created_by
        FOREIGN KEY (created_by) REFERENCES Employees (admin_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB;

-- A bill applies to a student through one assignment row.
CREATE TABLE IF NOT EXISTS Student_Bills (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id      BIGINT UNSIGNED NOT NULL,
    bill_id         BIGINT UNSIGNED NOT NULL,
    assigned_at     TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_student_bills_student_bill (student_id, bill_id),
    KEY idx_student_bills_student (student_id),
    KEY idx_student_bills_bill (bill_id),
    CONSTRAINT fk_student_bills_student
        FOREIGN KEY (student_id) REFERENCES Students (student_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_student_bills_bill
        FOREIGN KEY (bill_id) REFERENCES Bills (id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB;

-- Every instalment paid by a student against a bill.
CREATE TABLE IF NOT EXISTS Student_Payment (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id      BIGINT UNSIGNED NOT NULL,
    bill_id         BIGINT UNSIGNED NOT NULL,
    description     VARCHAR(255)    NULL,
    amount          DECIMAL(12, 2)  NOT NULL,
    payment_date    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    edited          BOOLEAN         NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    KEY idx_student_payment_student (student_id),
    KEY idx_student_payment_bill (bill_id),
    KEY idx_student_payment_date (payment_date),
    CONSTRAINT fk_student_payment_student
        FOREIGN KEY (student_id) REFERENCES Students (student_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_student_payment_bill
        FOREIGN KEY (bill_id) REFERENCES Bills (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB;
