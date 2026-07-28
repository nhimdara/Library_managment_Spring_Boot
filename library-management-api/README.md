# Assignment 2 — Library Management REST API

This Spring Boot REST API continues the Library Management System from Assignment 1. It connects to MySQL and can be managed with MySQL Workbench.

## Assignment 1 database mapping

| Existing table | Existing primary key | Spring entity |
|---|---|---|
| `admin` | `admin_id` | `Admin` |
| `students` | `student_id` | `Student` |
| `books` | `book_id` | `Book` |
| `borrow` | `borrow_id` | `Borrow` |

The schema uses explicit foreign keys from `borrow` to `students` and `books`.
Historical loans are protected with `ON DELETE RESTRICT`. Book availability is
synchronized from `quantity`, and loan status is derived from `due_date` and
`return_date`.

## Requirements

- Java 17 or newer
- MySQL 8+ and, optionally, MySQL Workbench
- A MySQL user with permission to create or access `librarymanagementsystem`
- Internet access on the first Maven-wrapper run

## Database setup

Start MySQL and make sure your user can create databases. By default, the JDBC connection creates the `librarymanagementsystem` database when it does not exist. The application then uses Hibernate to create or update its tables.

The default local connection is:

```text
Host: localhost
Port: 3306
Database: librarymanagementsystem
Username: root
Password: Set with the `DB_PASSWORD` environment variable
```

Override those values when necessary:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-password"
$env:DB_URL="jdbc:mysql://localhost:3306/librarymanagementsystem?createDatabaseIfNotExist=true&serverTimezone=UTC"
```

Run `librarymanagementsystem_fixed.sql` in MySQL Workbench before the first
start. Hibernate uses `ddl-auto=validate`, so startup fails clearly if Java
mappings and the database schema drift apart instead of silently changing
production tables.

## Run and test

```powershell
.\mvnw.cmd spring-boot:run
```

The API starts at `http://localhost:8082` by default. Set the `SERVER_PORT`
environment variable to use a different port.

### Test with Swagger UI

After starting the API, open:

**http://localhost:8082/swagger-ui.html**

Swagger lists every endpoint and fills request bodies with example values. To test one:

1. Expand an endpoint such as `POST /api/books`.
2. Click **Try it out**.
3. Edit the example JSON if needed.
4. Click **Execute** to send the request and view the response.

The raw OpenAPI JSON is available at `http://localhost:8081/v3/api-docs`.

```powershell
.\mvnw.cmd test
```

Tests use an isolated H2 database and do not modify Assignment 1 data.

## REST endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/login` | Admin or student login |
| GET/POST | `/api/admins` | List or create admins |
| GET/PUT/DELETE | `/api/admins/{id}` | Read, update, or delete an admin |
| GET/POST | `/api/students` | List or create students |
| GET/PUT/DELETE | `/api/students/{id}` | Read, update, or delete a student |
| GET | `/api/students/{id}/borrows` | View books borrowed by a student |
| GET/POST | `/api/books` | Search/list or create books |
| GET/PUT/DELETE | `/api/books/{id}` | Read, update, or delete a book |
| GET/POST | `/api/borrows` | List loans or borrow a book |
| GET | `/api/borrows?studentId=1` | View one student's borrowing history |
| POST | `/api/borrows/{id}/return` | Return a borrowed book |

## Request examples

Admin login request:

```json
{
  "role": "ADMIN",
  "username": "admin",
  "password": "your-password"
}
```

Student login using the numeric Assignment 1 student ID:

```json
{
  "role": "STUDENT",
  "studentId": 1,
  "password": "123456"
}
```

Create a student:

```json
{
  "name": "Sok Dara",
  "email": "dara2@example.com",
  "phone": "012345678",
  "password": "student123"
}
```

Create a book:

```json
{
  "title": "Clean Code",
  "author": "Robert C. Martin",
  "category": "Software Engineering",
  "quantity": 3
}
```

Borrow a book:

```json
{
  "studentId": 1,
  "bookId": 1,
  "dueDate": "2026-08-15"
}
```

Passwords created or changed through this API are stored as BCrypt hashes and
are never returned in responses. The SQL file intentionally does not seed
plaintext credentials. For compatibility, existing Assignment 1 plaintext
passwords can still be used once and should then be changed through the API.
Credential checking is implemented, but token-based endpoint authorization is
outside the current project scope.
