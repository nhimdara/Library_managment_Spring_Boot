package edu.ite.libraryapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.ite.libraryapi.entity.Admin;
import edu.ite.libraryapi.entity.Book;
import edu.ite.libraryapi.entity.Student;
import edu.ite.libraryapi.repository.AdminRepository;
import edu.ite.libraryapi.repository.BookRepository;
import edu.ite.libraryapi.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class LibraryApiApplicationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired StudentRepository studentRepository;
    @Autowired BookRepository bookRepository;
    @Autowired AdminRepository adminRepository;

    @Test
    void contextLoads() {
    }

    @Test
    void openApiDocumentationIsAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Library Management API"))
                .andExpect(jsonPath("$.paths['/api/books']").exists())
                .andExpect(jsonPath("$.paths['/api/borrows']").exists())
                .andExpect(jsonPath("$.paths['/api/auth/login']").exists());
    }

    @Test
    void malformedAndMissingJsonReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Request body is missing or contains invalid JSON"));

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void invalidRoutingInputsKeepTheirHttpStatus() throws Exception {
        mockMvc.perform(get("/api/books/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for id"));

        mockMvc.perform(get("/api/borrows").param("studentId", "not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for studentId"));

        mockMvc.perform(get("/api/auth/login"))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void studentCrudValidatesUpdatesAndDoesNotExposePasswords() throws Exception {
        String createRequest = objectMapper.writeValueAsString(Map.of(
                "name", "API Student",
                "email", "STUDENT@EXAMPLE.COM",
                "phone", "012345678",
                "password", "secret1"));

        String createResponse = mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value("student@example.com"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        int studentId = objectMapper.readTree(createResponse).path("data").path("id").asInt();

        mockMvc.perform(put("/api/students/{id}", studentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"not-an-email","phone":"012","password":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.name").exists())
                .andExpect(jsonPath("$.data.email").exists());

        mockMvc.perform(put("/api/students/{id}", studentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Updated Student","email":"updated@example.com","phone":"099"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Updated Student"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "role", "STUDENT",
                                "studentId", studentId,
                                "password", "secret1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("STUDENT"));
    }

    @Test
    @Transactional
    void adminCreationAndUpdatesValidateWithoutExposingPasswords() throws Exception {
        String response = mockMvc.perform(post("/api/admins")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"api-admin","password":"admin123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        int adminId = objectMapper.readTree(response).path("data").path("id").asInt();

        mockMvc.perform(put("/api/admins/{id}", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"","password":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.username").exists());

        mockMvc.perform(put("/api/admins/{id}", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"renamed-admin"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("renamed-admin"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"ADMIN","username":"renamed-admin","password":"admin123"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void createRequestsRequirePasswords() throws Exception {
        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"No Password","email":"no-password@example.com"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.password").exists());

        mockMvc.perform(post("/api/admins")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"no-password"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.password").exists());
    }

    @Test
    @Transactional
    void assignmentOnePlaintextAdminCanLogin() throws Exception {
        Admin admin = new Admin();
        admin.setUsername("legacy-admin");
        admin.setPassword("12345678");
        adminRepository.save(admin);

        String request = objectMapper.writeValueAsString(Map.of(
                "role", "ADMIN",
                "username", "legacy-admin",
                "password", "12345678"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ADMIN"))
                .andExpect(jsonPath("$.data.username").value("legacy-admin"));
    }

    @Test
    @Transactional
    void studentCanBorrowAndReturnAnAvailableBook() throws Exception {
        Student student = new Student();
        student.setName("Test Student");
        student.setEmail("student@test.local");
        student.setPassword("encoded-for-fixture");
        student = studentRepository.save(student);

        Book book = new Book();
        book.setTitle("Test Book");
        book.setAuthor("Test Author");
        book.setQuantity(1);
        book.setStatus(Book.Availability.AVAILABLE);
        book = bookRepository.save(book);

        String request = objectMapper.writeValueAsString(Map.of(
                "studentId", student.getId(),
                "bookId", book.getId(),
                "dueDate", LocalDate.now().plusDays(14).toString()));

        String response = mockMvc.perform(post("/api/borrows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("BORROWED"))
                .andReturn().getResponse().getContentAsString();

        int borrowId = objectMapper.readTree(response).path("data").path("id").asInt();
        assertThat(bookRepository.findById(book.getId()).orElseThrow().getQuantity()).isZero();

        mockMvc.perform(post("/api/borrows/{id}/return", borrowId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RETURNED"));

        assertThat(bookRepository.findById(book.getId()).orElseThrow().getQuantity()).isEqualTo(1);
    }

    @Test
    @Transactional
    void canCheckBooksBorrowedByStudent() throws Exception {
        Student student = new Student();
        student.setName("History Student");
        student.setEmail("history@example.com");
        student.setPassword("secret1");
        student = studentRepository.save(student);

        Book book = new Book();
        book.setTitle("Borrow History Book");
        book.setAuthor("Test Author");
        book.setQuantity(1);
        book.setStatus(Book.Availability.AVAILABLE);
        book = bookRepository.save(book);

        mockMvc.perform(post("/api/borrows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", student.getId(),
                                "bookId", book.getId(),
                                "dueDate", LocalDate.now().plusDays(14).toString()))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/students/{id}/borrows", student.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].studentId").value(student.getId()))
                .andExpect(jsonPath("$.data[0].bookId").value(book.getId()))
                .andExpect(jsonPath("$.data[0].status").value("BORROWED"));
    }
}
