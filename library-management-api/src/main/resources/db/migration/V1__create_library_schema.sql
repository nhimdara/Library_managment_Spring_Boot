CREATE TABLE IF NOT EXISTS admin (
    admin_id INT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(255) NOT NULL,
    PRIMARY KEY (admin_id),
    CONSTRAINT uk_admin_username UNIQUE (username)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS students (
    student_id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NULL,
    password VARCHAR(255) NOT NULL,
    PRIMARY KEY (student_id),
    CONSTRAINT uk_students_email UNIQUE (email)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS books (
    book_id INT NOT NULL AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    author VARCHAR(100) NOT NULL,
    category VARCHAR(100) NULL,
    quantity INT NOT NULL DEFAULT 0,
    status ENUM('AVAILABLE', 'UNAVAILABLE') NOT NULL DEFAULT 'UNAVAILABLE',
    PRIMARY KEY (book_id),
    INDEX idx_books_title (title),
    INDEX idx_books_author (author),
    INDEX idx_books_category (category),
    CONSTRAINT chk_books_quantity CHECK (quantity >= 0),
    CONSTRAINT chk_books_status CHECK (
        (quantity > 0 AND status = 'AVAILABLE')
        OR (quantity = 0 AND status = 'UNAVAILABLE')
    )
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS borrow (
    borrow_id INT NOT NULL AUTO_INCREMENT,
    student_id INT NOT NULL,
    book_id INT NOT NULL,
    borrow_date DATE NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE NULL,
    PRIMARY KEY (borrow_id),
    INDEX idx_borrow_student_date (student_id, borrow_date),
    INDEX idx_borrow_book (book_id),
    INDEX idx_borrow_active_due (return_date, due_date),
    CONSTRAINT fk_borrow_student FOREIGN KEY (student_id)
        REFERENCES students (student_id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_borrow_book FOREIGN KEY (book_id)
        REFERENCES books (book_id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT chk_borrow_due_date CHECK (due_date >= borrow_date),
    CONSTRAINT chk_borrow_return_date CHECK (
        return_date IS NULL OR return_date >= borrow_date
    )
) ENGINE = InnoDB;
