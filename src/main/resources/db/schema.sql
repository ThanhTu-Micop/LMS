-- Library Management System schema
-- Person 1: database / SQL
-- PostgreSQL 16
-- Borrowing period: exactly 14 calendar days
-- The script is applied atomically: a failure rolls back every statement.

BEGIN;

-- Case-insensitive search uses LOWER(column) LIKE LOWER(?).

DROP TABLE IF EXISTS book_authors;
DROP TABLE IF EXISTS loans;
DROP FUNCTION IF EXISTS log_loan_change();
DROP TABLE IF EXISTS loan_audit;
DROP TABLE IF EXISTS book_copies;
DROP TABLE IF EXISTS books;
DROP TABLE IF EXISTS authors;
DROP TABLE IF EXISTS publishers;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS members;

CREATE TABLE publishers (
    publisher_id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT publishers_name_not_blank CHECK (btrim(name) <> '')
);

CREATE TABLE categories (
    category_id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT categories_name_not_blank CHECK (btrim(name) <> '')
);

CREATE TABLE authors (
    author_id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT authors_name_not_blank CHECK (btrim(name) <> '')
);

CREATE TABLE books (
    book_id SERIAL PRIMARY KEY,
    isbn VARCHAR(20) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    publisher_id INTEGER NOT NULL REFERENCES publishers(publisher_id) ON DELETE RESTRICT,
    category_id INTEGER NOT NULL REFERENCES categories(category_id) ON DELETE RESTRICT,
    publication_year INTEGER CHECK (publication_year >= 1000 AND publication_year <= 2100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- Human-readable fields must contain more than whitespace.
    CONSTRAINT books_title_not_blank CHECK (btrim(title) <> ''),
    -- ISBN is stored as entered but must remain 13-20 characters after trimming.
    CONSTRAINT books_isbn_length CHECK (char_length(btrim(isbn)) BETWEEN 13 AND 20)
);

CREATE TABLE book_copies (
    copy_id SERIAL PRIMARY KEY,
    book_id INTEGER NOT NULL REFERENCES books(book_id) ON DELETE RESTRICT,
    copy_code VARCHAR(50) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'BORROWED', 'MAINTENANCE')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT book_copies_code_not_blank CHECK (btrim(copy_code) <> '')
);

CREATE TABLE members (
    member_id SERIAL PRIMARY KEY,
    member_code VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- Blank email must be normalized to NULL by the DAO instead of stored as spaces.
    CONSTRAINT members_code_not_blank CHECK (btrim(member_code) <> ''),
    CONSTRAINT members_full_name_not_blank CHECK (btrim(full_name) <> ''),
    CONSTRAINT members_email_not_blank CHECK (email IS NULL OR btrim(email) <> ''),
    -- Mirrors MemberServiceImpl.EMAIL_PATTERN so the database never rejects an
    -- address that the service has already accepted.
    CONSTRAINT members_email_format CHECK (
        email IS NULL OR email ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'
    )
);

CREATE TABLE loans (
    loan_id SERIAL PRIMARY KEY,
    copy_id INTEGER NOT NULL REFERENCES book_copies(copy_id) ON DELETE RESTRICT,
    member_id INTEGER NOT NULL REFERENCES members(member_id) ON DELETE RESTRICT,
    loan_date DATE NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'RETURNED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- Borrowing period is exactly 14 calendar days.
    CONSTRAINT loans_due_date_14_days CHECK (due_date = loan_date + 14),
    CONSTRAINT loans_return_date_check CHECK (return_date IS NULL OR return_date >= loan_date),
    CONSTRAINT loans_status_return_date_consistency CHECK (
        (status = 'ACTIVE' AND return_date IS NULL) OR
        (status = 'RETURNED' AND return_date IS NOT NULL)
    )
);

CREATE TABLE book_authors (
    book_id INTEGER NOT NULL REFERENCES books(book_id) ON DELETE CASCADE,
    author_id INTEGER NOT NULL REFERENCES authors(author_id) ON DELETE RESTRICT,
    PRIMARY KEY (book_id, author_id)
);

-- Append-only audit trail for loan status and return-date changes.
CREATE TABLE loan_audit (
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

CREATE TRIGGER trg_loans_audit
    AFTER INSERT OR UPDATE OR DELETE ON loans
    FOR EACH ROW EXECUTE FUNCTION log_loan_change();

-- Indexes for search, pagination, constraints, and audit review.
CREATE INDEX idx_books_title_lower ON books(LOWER(title));
CREATE INDEX idx_books_isbn_lower ON books(LOWER(isbn));
CREATE INDEX idx_books_publisher_id ON books(publisher_id);
CREATE INDEX idx_books_category_id ON books(category_id);

CREATE INDEX idx_book_copies_book_id_status ON book_copies(book_id, status);

CREATE INDEX idx_members_full_name_lower ON members(LOWER(full_name));
CREATE INDEX idx_members_code_lower ON members(LOWER(member_code));
CREATE UNIQUE INDEX ux_members_email_lower
    ON members (LOWER(email))
    WHERE email IS NOT NULL;

CREATE UNIQUE INDEX ux_categories_name_lower ON categories (LOWER(name));

CREATE INDEX idx_loans_copy_id ON loans(copy_id);
CREATE INDEX idx_loans_member_id_loan_date ON loans(member_id, loan_date DESC);
CREATE UNIQUE INDEX idx_loans_active_partial_unique ON loans(copy_id) WHERE return_date IS NULL;
CREATE INDEX idx_loans_active_due_partial ON loans(due_date) WHERE return_date IS NULL;

CREATE INDEX idx_book_authors_author_id ON book_authors(author_id);
CREATE INDEX idx_authors_name_lower ON authors(LOWER(name));
CREATE INDEX idx_loan_audit_loan_id_changed_at ON loan_audit(loan_id, changed_at DESC);
CREATE INDEX idx_loan_audit_changed_at ON loan_audit(changed_at DESC);

COMMIT;
