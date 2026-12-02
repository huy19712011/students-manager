# students-manager

A Student Management System built with Spring Boot 4.1, Java 25 and an H2 in-memory database,
with a vanilla JavaScript single-page UI.

A student has a `name`, an `age` and a `className` (the student's class).

## Running

```bash
mvn spring-boot:run
```

Then open <http://localhost:8080> to manage students in the browser.

## REST API

| Method | Path                 | Description         | Success status |
|--------|----------------------|---------------------|----------------|
| GET    | `/api/students`      | List all students   | 200            |
| GET    | `/api/students/{id}` | Get a student       | 200            |
| POST   | `/api/students`      | Create a student    | 201            |
| PUT    | `/api/students/{id}` | Update a student    | 200            |
| DELETE | `/api/students/{id}` | Delete a student    | 204            |

Request body for `POST`/`PUT`:

```json
{ "name": "Alice", "age": 20, "className": "A1" }
```

Errors are returned as RFC 7807 `ProblemDetail` (`404` for an unknown ID, `400` with an
`errors` map of field messages when validation fails).

## Testing

```bash
mvn clean test
```
