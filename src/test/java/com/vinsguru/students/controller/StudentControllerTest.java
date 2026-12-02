package com.vinsguru.students.controller;

import com.vinsguru.students.dto.StudentRequest;
import com.vinsguru.students.dto.StudentResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
class StudentControllerTest {

    @LocalServerPort
    private int port;

    private RestClient client;

    @BeforeEach
    void setUp() {
        client = RestClient.builder()
                           .baseUrl("http://localhost:" + port + "/api/students")
                           .defaultStatusHandler(status -> true, (req, res) -> { })
                           .build();
    }

    private StudentResponse createStudent(String name, int age, String className) {
        return client.post()
                     .body(new StudentRequest(name, age, className))
                     .retrieve()
                     .body(StudentResponse.class);
    }

    @Test
    @DisplayName("Should create a student and return 201 with Location header")
    void shouldCreateStudent() {
        // Arrange
        var request = new StudentRequest("Alice", 20, "A1");

        // Act
        ResponseEntity<StudentResponse> response = client.post()
                                                         .body(request)
                                                         .retrieve()
                                                         .toEntity(StudentResponse.class);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).isNotNull();
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.id()).isNotNull();
        assertThat(body.name()).isEqualTo("Alice");
        assertThat(body.age()).isEqualTo(20);
        assertThat(body.className()).isEqualTo("A1");
        assertThat(response.getHeaders().getLocation().getPath()).endsWith("/api/students/" + body.id());
    }

    @Test
    @DisplayName("Should return all students")
    void shouldReturnAllStudents() {
        // Arrange
        var bob = createStudent("Bob", 21, "B1");
        var carol = createStudent("Carol", 22, "B2");

        // Act
        ResponseEntity<List<StudentResponse>> response = client.get()
                                                               .retrieve()
                                                               .toEntity(new ParameterizedTypeReference<>() { });

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains(bob, carol);
    }

    @Test
    @DisplayName("Should return a student by ID")
    void shouldReturnStudentById() {
        // Arrange
        var created = createStudent("Dave", 19, "C1");

        // Act
        ResponseEntity<StudentResponse> response = client.get()
                                                         .uri("/{id}", created.id())
                                                         .retrieve()
                                                         .toEntity(StudentResponse.class);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(created);
    }

    @Test
    @DisplayName("Should update an existing student")
    void shouldUpdateStudent() {
        // Arrange
        var created = createStudent("Eve", 18, "D1");
        var update = new StudentRequest("Eve Updated", 19, "D2");

        // Act
        ResponseEntity<StudentResponse> response = client.put()
                                                         .uri("/{id}", created.id())
                                                         .body(update)
                                                         .retrieve()
                                                         .toEntity(StudentResponse.class);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new StudentResponse(created.id(), "Eve Updated", 19, "D2"));
        var fetched = client.get().uri("/{id}", created.id()).retrieve().body(StudentResponse.class);
        assertThat(fetched).isEqualTo(response.getBody());
    }

    @Test
    @DisplayName("Should delete a student and return 204")
    void shouldDeleteStudent() {
        // Arrange
        var created = createStudent("Frank", 23, "E1");

        // Act
        ResponseEntity<Void> response = client.delete()
                                              .uri("/{id}", created.id())
                                              .retrieve()
                                              .toBodilessEntity();

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        var lookup = client.get().uri("/{id}", created.id()).retrieve().toEntity(ProblemDetail.class);
        assertThat(lookup.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Should return 404 ProblemDetail when student ID does not exist")
    void shouldReturn404WhenNotFound() {
        // Act
        ResponseEntity<ProblemDetail> response = client.get()
                                                       .uri("/{id}", 999_999)
                                                       .retrieve()
                                                       .toEntity(ProblemDetail.class);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        var problem = response.getBody();
        assertThat(problem).isNotNull();
        assertThat(problem.getStatus()).isEqualTo(404);
        assertThat(problem.getDetail()).contains("999999");
    }

    @Test
    @DisplayName("Should return 404 ProblemDetail when updating a missing student")
    void shouldReturn404WhenUpdatingMissing() {
        // Act
        ResponseEntity<ProblemDetail> response = client.put()
                                                       .uri("/{id}", 999_999)
                                                       .body(new StudentRequest("Ghost", 30, "X"))
                                                       .retrieve()
                                                       .toEntity(ProblemDetail.class);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(404);
    }

    @Test
    @DisplayName("Should return 404 ProblemDetail when deleting a missing student")
    void shouldReturn404WhenDeletingMissing() {
        // Act
        ResponseEntity<ProblemDetail> response = client.delete()
                                                       .uri("/{id}", 999_999)
                                                       .retrieve()
                                                       .toEntity(ProblemDetail.class);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(404);
    }

    @Test
    @DisplayName("Should return 400 ProblemDetail with field errors when request is invalid")
    @SuppressWarnings("unchecked")
    void shouldReturn400WhenInvalid() {
        // Arrange
        var invalid = new StudentRequest("", 0, " ");

        // Act
        ResponseEntity<ProblemDetail> response = client.post()
                                                       .body(invalid)
                                                       .retrieve()
                                                       .toEntity(ProblemDetail.class);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        var problem = response.getBody();
        assertThat(problem).isNotNull();
        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getProperties()).containsKey("errors");
        var errors = (Map<String, String>) problem.getProperties().get("errors");
        assertThat(errors).containsKeys("name", "age", "className");
    }

}
