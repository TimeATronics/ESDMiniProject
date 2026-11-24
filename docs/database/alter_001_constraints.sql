-- Academic ERP - Use Case 6.1: Student Fee Payment
-- Domain constraints for the fee-payment slice. Foreign keys live next to the
-- tables in create_001_tables.sql.

ALTER TABLE bills
    ADD CONSTRAINT chk_bills_amount_positive CHECK (amount > 0),
    ADD CONSTRAINT chk_bills_deadline_order CHECK (deadline >= bill_date);

ALTER TABLE student_payments
    ADD CONSTRAINT chk_student_payments_amount_positive CHECK (amount > 0);
