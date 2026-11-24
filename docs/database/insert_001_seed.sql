-- Academic ERP - Use Case 6.1: Student Fee Payment
-- Demo data. Replace the Google account values with the accounts used for the demo.

INSERT INTO users (user_id, email, first_name, last_name, role)
VALUES
    (1, 'aradhya.chakrabarti@gmail.com', 'Aradhya', 'Chakrabarti', 'ADMIN'),
    (2, 'searemind@gmail.com', 'Demo', 'Student', 'STUDENT')
ON DUPLICATE KEY UPDATE
    first_name = VALUES(first_name),
    last_name = VALUES(last_name),
    role = VALUES(role);

INSERT INTO admins (admin_id, employee_code)
VALUES (1, 'ADMIN1')
ON DUPLICATE KEY UPDATE employee_code = VALUES(employee_code);

INSERT INTO students (student_id, roll_number)
VALUES (2, 'MT2026013')
ON DUPLICATE KEY UPDATE roll_number = VALUES(roll_number);

INSERT INTO bills (bill_id, description, amount, bill_date, deadline, created_by)
VALUES
    (1, 'Semester 1 Tuition Fee', 75000.00, '2026-11-01', '2026-12-15', 1),
    (2, 'Hostel Fee - Term 1', 30000.00, '2026-11-01', '2026-12-15', 1),
    (3, 'Library Fine', 500.00, '2026-11-10', '2026-11-30', 1)
ON DUPLICATE KEY UPDATE
    description = VALUES(description),
    amount = VALUES(amount),
    bill_date = VALUES(bill_date),
    deadline = VALUES(deadline),
    created_by = VALUES(created_by);

INSERT IGNORE INTO bill_assignments (student_id, bill_id)
VALUES
    (2, 1),
    (2, 2),
    (2, 3);

INSERT INTO student_payments (payment_id, student_id, bill_id, description, amount, payment_date, edited)
VALUES
    (1, 2, 1, 'First instalment', 25000.00, '2026-11-05 10:15:00', FALSE),
    (2, 2, 1, 'Second instalment', 10000.00, '2026-11-12 14:30:00', FALSE),
    (3, 2, 2, 'Hostel part payment', 15000.00, '2026-11-15 09:05:00', FALSE)
ON DUPLICATE KEY UPDATE
    description = VALUES(description),
    amount = VALUES(amount),
    payment_date = VALUES(payment_date);
