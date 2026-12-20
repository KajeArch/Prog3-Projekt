PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS book (
    isbn TEXT PRIMARY KEY NOT NULL UNIQUE, 
    title TEXT NOT NULL,
    author TEXT NOT NULL,
    publication_year INTEGER NOT NULL,

    CHECK (length(isbn) > 0),
    CHECK (
        (length(replace(isbn, '-', '')) = 13 AND replace(isbn, '-', '') GLOB '97[89][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]')
        OR
        (length(replace(isbn, '-', '')) = 10 AND replace(isbn, '-', '') GLOB '[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9X]')
    ),
    CHECK (length(title) > 0),
    CHECK (length(author) > 0),
    CHECK (publication_year > 0 AND publication_year <= 2026)

);

CREATE TABLE IF NOT EXISTS customer (
    customerID INTEGER PRIMARY KEY  AUTOINCREMENT,
    firstname TEXT NOT NULL,
    familyname TEXT NOT NULL, 
    email TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS staff (
    staffID INTEGER PRIMARY KEY AUTOINCREMENT,
    firstname TEXT NOT NULL,
    familyname TEXT NOT NULL,
    staffrole TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS loan (
    loanID INTEGER PRIMARY KEY AUTOINCREMENT,
    customerID INTEGER NOT NULL,
    staffID INTEGER NOT NULL,
    copysampleID INTEGER NOT NULL,
    loandate DATE NOT NULL,
    relapsedate DATE NOT NULL,
    duedate DATE NOT NULL,
    extension INT NOT NULL,
    statusloan TEXT NOT NULL,
    FOREIGN KEY (customerID) REFERENCES customer(customerID),
    FOREIGN KEY (staffID) REFERENCES staff(staffID),
    FOREIGN KEY (copysampleID) REFERENCES copysample(copysampleID)
);

CREATE TABLE IF NOT EXISTS copysample (
    copysampleID INTEGER PRIMARY KEY AUTOINCREMENT,
    isbn TEXT NOT NULL,
    availability BOOLEAN NOT NULL DEFAULT 1,
    FOREIGN KEY (isbn) REFERENCES book(isbn) ON DELETE CASCADE 
);

CREATE TABLE IF NOT EXISTS latefee (
    latefeeID INTEGER PRIMARY KEY AUTOINCREMENT,
    loanID INTEGER NOT NULL UNIQUE,
    amount INTEGER NOT NULL CHECK(amount >= 0),
    paid BOOLEAN NOT NULL DEFAULT 0,
    FOREIGN KEY (latefeeID) REFERENCES loan(loanID) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS reminder (
    reminderID INTEGER PRIMARY KEY AUTOINCREMENT,
    customerID INTEGER NOT NULL,
    loanID INTEGER NOT NULL,
    reminderdate DATE NOT NULL,
    notified BOOLEAN NOT NULL DEFAULT 0,
    FOREIGN KEY (customerID) REFERENCES customer(customerID) ON DELETE CASCADE, 
    FOREIGN KEY (loanID) REFERENCES loan(loanID) ON DELETE CASCADE
);

CREATE TRIGGER IF NOT EXISTS prevent_isbn_update
BEFORE UPDATE OF isbn ON book
BEGIN
    SELECT RAISE(ABORT, 'Die ISBN eines bestehenden Buches darf nicht geändert werden.');
END;