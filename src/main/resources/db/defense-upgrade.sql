-- Defensive upgrade for an existing Library Management System database.
-- Run once after the original schema has been applied:
--   psql -h 127.0.0.1 -U library_app -d library_db -f src/main/resources/db/defense-upgrade.sql
--
-- This script keeps existing rows. If a legacy row violates a new constraint,
-- PostgreSQL stops the transaction and reports the offending constraint.

BEGIN;

-- Audit trail: loan status and return-date changes are appended, never overwritten.
CREATE TABLE IF NOT EXISTS loan_audit (
    audit_id BIGSERIAL PRIMARY KEY,
    loan_id INTEGER NOT NULL,
    action VARCHAR(10) NOT NULL CHECK (action IN ('INSERT', 'UPDATE', 'DELETE')),
    old_status VARCHAR(20),
    new_status VARCHAR(20),
    old_return_date DATE,
    new_return_date DATE,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    changed_by TEXT NOT NULL DEFAULT current_user
);

COMMENT ON TABLE loan_audit IS
    'Append-only audit trail for loan status and return-date changes.';

CREATE OR REPLACE FUNCTION log_loan_change()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        INSERT INTO loan_audit (loan_id, action, old_status, new_status, old_return_date, new_return_date)
        VALUES (NEW.loan_id, 'INSERT', NULL, NEW.status, NULL, NEW.return_date);
        RETURN NEW;
    ELSIF TG_OP = 'UPDATE' THEN
        IF OLD.status IS DISTINCT FROM NEW.status
                OR OLD.return_date IS DISTINCT FROM NEW.return_date THEN
            INSERT INTO loan_audit (loan_id, action, old_status, new_status, old_return_date, new_return_date)
            VALUES (NEW.loan_id, 'UPDATE', OLD.status, NEW.status, OLD.return_date, NEW.return_date);
        END IF;
        RETURN NEW;
    ELSE
        INSERT INTO loan_audit (loan_id, action, old_status, new_status, old_return_date, new_return_date)
        VALUES (OLD.loan_id, 'DELETE', OLD.status, NULL, OLD.return_date, NULL);
        RETURN OLD;
    END IF;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_loans_audit ON loans;
CREATE TRIGGER trg_loans_audit
    AFTER INSERT OR UPDATE OR DELETE ON loans
    FOR EACH ROW EXECUTE FUNCTION log_loan_change();

-- Data-quality constraints. Each block is safe to re-run.
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'publishers_name_not_blank'
          AND conrelid = 'publishers'::regclass
    ) THEN
        ALTER TABLE publishers
            ADD CONSTRAINT publishers_name_not_blank CHECK (btrim(name) <> '');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'categories_name_not_blank'
          AND conrelid = 'categories'::regclass
    ) THEN
        ALTER TABLE categories
            ADD CONSTRAINT categories_name_not_blank CHECK (btrim(name) <> '');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'authors_name_not_blank'
          AND conrelid = 'authors'::regclass
    ) THEN
        ALTER TABLE authors
            ADD CONSTRAINT authors_name_not_blank CHECK (btrim(name) <> '');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'books_title_not_blank'
          AND conrelid = 'books'::regclass
    ) THEN
        ALTER TABLE books
            ADD CONSTRAINT books_title_not_blank CHECK (btrim(title) <> '');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'book_copies_code_not_blank'
          AND conrelid = 'book_copies'::regclass
    ) THEN
        ALTER TABLE book_copies
            ADD CONSTRAINT book_copies_code_not_blank CHECK (btrim(copy_code) <> '');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'members_code_not_blank'
          AND conrelid = 'members'::regclass
    ) THEN
        ALTER TABLE members
            ADD CONSTRAINT members_code_not_blank CHECK (btrim(member_code) <> '');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'members_full_name_not_blank'
          AND conrelid = 'members'::regclass
    ) THEN
        ALTER TABLE members
            ADD CONSTRAINT members_full_name_not_blank CHECK (btrim(full_name) <> '');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'members_email_format'
          AND conrelid = 'members'::regclass
    ) THEN
        ALTER TABLE members
            ADD CONSTRAINT members_email_format CHECK (
                email IS NULL OR email ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'
            );
    END IF;
END;
$$;

-- Indexes used by case-insensitive search and author lookups.
CREATE INDEX IF NOT EXISTS idx_books_isbn_lower ON books(LOWER(isbn));
CREATE INDEX IF NOT EXISTS idx_members_code_lower ON members(LOWER(member_code));
CREATE INDEX IF NOT EXISTS idx_authors_name_lower ON authors(LOWER(name));
CREATE INDEX IF NOT EXISTS idx_book_authors_author_id ON book_authors(author_id);
CREATE INDEX IF NOT EXISTS idx_loan_audit_loan_id_changed_at
    ON loan_audit(loan_id, changed_at DESC);
CREATE INDEX IF NOT EXISTS idx_loan_audit_changed_at
    ON loan_audit(changed_at DESC);

COMMIT;
