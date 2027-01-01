package edu.sst.peertutoringexchange;

import edu.sst.peertutoringexchange.dto.ErrorResponse;
import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.exception.DuplicateTutorProfileEmailException;
import edu.sst.peertutoringexchange.exception.GlobalExceptionHandler;
import edu.sst.peertutoringexchange.exception.InvalidRequestException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import edu.sst.peertutoringexchange.service.TutorProfileService;
import edu.sst.peertutoringexchange.service.TutoringOfferService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GlobalExceptionHandlerIntegrationTests {

    private static final Set<String> EXPECTED_ERROR_FIELDS = Set.of("status", "message", "path", "errors");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TutorProfileRepository tutorProfileRepository;

    @Autowired
    private TutoringOfferRepository tutoringOfferRepository;

    @Autowired
    private TutorProfileService tutorProfileService;

    @Autowired
    private TutoringOfferService tutoringOfferService;

    @BeforeEach
    void setUp() {
        tutoringOfferRepository.deleteAll();
        tutorProfileRepository.deleteAll();
    }

    @Test
    void notFoundResponsesForMissingProfileOfferAndOwner() throws Exception {
        MvcResult missingProfile = mockMvc.perform(get("/api/profiles/{id}", 99999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("99999")))
                .andExpect(jsonPath("$.path", is("/api/profiles/99999")))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors.length()", is(0)))
                .andReturn();
        assertExactErrorFields(missingProfile);

        MvcResult missingOffer = mockMvc.perform(get("/api/listings/{id}", 88888))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("88888")))
                .andExpect(jsonPath("$.path", is("/api/listings/88888")))
                .andExpect(jsonPath("$.errors.length()", is(0)))
                .andReturn();
        assertExactErrorFields(missingOffer);

        MvcResult missingOwner = mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 77777))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("77777")))
                .andExpect(jsonPath("$.path", is("/api/listings/by-owner/77777")))
                .andExpect(jsonPath("$.errors.length()", is(0)))
                .andReturn();
        assertExactErrorFields(missingOwner);
    }

    @Test
    void duplicateEmailConflictAndDatabaseIntegrity() throws Exception {
        long firstId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long secondId = createProfile("Rohan Mehta", "rohan@example.test", "Teaches SQL and databases", "[\"sql\"]");

        // Case-insensitive duplicate on POST
        MvcResult dupCreate = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Another Tutor",
                                  "email": "ASHA@EXAMPLE.TEST",
                                  "bio": "Teaches core Java basics",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.message", containsString("asha@example.test")))
                .andExpect(jsonPath("$.path", is("/api/profiles")))
                .andExpect(jsonPath("$.errors.length()", is(0)))
                .andReturn();
        assertExactErrorFields(dupCreate);
        assertThat(tutorProfileRepository.count()).isEqualTo(2);

        // Duplicate on PUT leaves second profile unchanged
        mockMvc.perform(put("/api/profiles/{id}", secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Should Not Change",
                                  "email": "ASHA@example.test",
                                  "bio": "Should not overwrite",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.path", is("/api/profiles/" + secondId)));

        mockMvc.perform(get("/api/profiles/{id}", secondId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tutorName", is("Rohan Mehta")))
                .andExpect(jsonPath("$.email", is("rohan@example.test")));

        // Direct DB constraint enforcement (bypassing service pre-check)
        TutorProfile rawDuplicate = new TutorProfile("Raw Dup", "asha@example.test", "Raw duplicate bio", Set.of("java"));
        assertThatThrownBy(() -> tutorProfileRepository.saveAndFlush(rawDuplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(tutorProfileRepository.findById(firstId)).isPresent();

        // Duplicate on PATCH returns 409 and keeps original email
        mockMvc.perform(patch("/api/profiles/{id}", secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"asha@example.test\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        assertThat(tutorProfileRepository.findById(secondId).orElseThrow().getEmail())
                .isEqualTo("rohan@example.test");
    }

    @Test
    void serviceInvalidRequestAndGlobalHandlerMapping() {
        assertThatThrownBy(() -> tutorProfileService.findAll(-1, 10))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> tutorProfileService.searchByTag("   ", 0, 10))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> tutoringOfferService.findAll(0, 101))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> tutoringOfferService.searchByTag("a".repeat(41), 0, 10))
                .isInstanceOf(InvalidRequestException.class);

        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/profiles");
        ResponseEntity<ErrorResponse> response = handler.handleInvalidRequest(
                new InvalidRequestException("Query parameter 'page' must be at least 0"),
                request
        );
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getMessage()).isEqualTo("Query parameter 'page' must be at least 0");
        assertThat(response.getBody().getPath()).isEqualTo("/api/profiles");
        assertThat(response.getBody().getErrors()).isEmpty();
    }

    @Test
    void bodyAndParameterValidationReturnFieldLevelErrors() throws Exception {
        // Profile body validation
        MvcResult profileBodyError = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "A",
                                  "email": "invalid",
                                  "bio": "Hi",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.path", is("/api/profiles")))
                .andExpect(jsonPath("$.errors.tutorName").isString())
                .andExpect(jsonPath("$.errors.email").isString())
                .andExpect(jsonPath("$.errors.bio").isString())
                .andReturn();
        assertExactErrorFields(profileBodyError);

        // Offer body validation
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "X",
                                  "description": "No",
                                  "tags": ["java"],
                                  "ownerId": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.title").isString())
                .andExpect(jsonPath("$.errors.description").isString())
                .andExpect(jsonPath("$.errors.ownerId").isString());

        // Parameter validation via HandlerMethodValidationException
        mockMvc.perform(get("/api/profiles/{id}", -1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.id").isString());

        mockMvc.perform(get("/api/profiles").param("page", "-1").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.page").isString())
                .andExpect(jsonPath("$.errors.size").isString());

        mockMvc.perform(get("/api/listings/search").param("tag", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.tag").isString());

        mockMvc.perform(get("/api/listings/search").param("tag", "a".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.tag").isString());

        // Direct check of ConstraintViolationException overload
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("searchByTag.tag");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must not be blank");

        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ResponseEntity<ErrorResponse> cvResponse = handler.handleParameterValidation(
                new ConstraintViolationException(Set.of(violation)),
                new MockHttpServletRequest("GET", "/api/profiles/search")
        );
        assertThat(cvResponse.getStatusCode().value()).isEqualTo(400);
        assertThat(cvResponse.getBody()).isNotNull();
        assertThat(cvResponse.getBody().getErrors()).containsEntry("tag", "must not be blank");
    }

    @Test
    void malformedRequestsAndFrameworkStatusCodesArePreserved() throws Exception {
        // Malformed JSON
        MvcResult badJson = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorName\": \"Asha\", bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Malformed JSON request body")))
                .andExpect(jsonPath("$.path", is("/api/profiles")))
                .andExpect(jsonPath("$.errors.length()", is(0)))
                .andReturn();
        assertExactErrorFields(badJson);

        // Wrong parameter type (path variable & query param)
        mockMvc.perform(get("/api/profiles/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.id").isString());

        mockMvc.perform(get("/api/profiles").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.page").isString());

        // Missing required query parameter
        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.tag").isString());

        // 405 Method Not Allowed preserved
        MvcResult methodNotAllowed = mockMvc.perform(delete("/api/profiles"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status", is(405)))
                .andExpect(jsonPath("$.path", is("/api/profiles")))
                .andExpect(jsonPath("$.errors.length()", is(0)))
                .andReturn();
        assertExactErrorFields(methodNotAllowed);

        // 415 Unsupported Media Type preserved
        MvcResult unsupportedMediaType = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status", is(415)))
                .andExpect(jsonPath("$.path", is("/api/profiles")))
                .andExpect(jsonPath("$.errors.length()", is(0)))
                .andReturn();
        assertExactErrorFields(unsupportedMediaType);

        // 406 Not Acceptable preserved (not converted to 500)
        MvcResult notAcceptable = mockMvc.perform(get("/api/profiles")
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.status", is(406)))
                .andExpect(jsonPath("$.path", is("/api/profiles")))
                .andExpect(jsonPath("$.errors.length()", is(0)))
                .andReturn();
        assertExactErrorFields(notAcceptable);

        // Unknown route -> 404 (not 500)
        mockMvc.perform(get("/api/unknown-endpoint"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.path", is("/api/unknown-endpoint")));
    }

    @Test
    void catchAllReturnsSafeInternalServerErrorWithoutLeakingDetails() throws Exception {
        MockMvc standaloneMvc = MockMvcBuilders.standaloneSetup(new FailingTestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        MvcResult result = standaloneMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status", is(500)))
                .andExpect(jsonPath("$.message", is("Internal server error")))
                .andExpect(jsonPath("$.path", is("/test/boom")))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors.length()", is(0)))
                .andReturn();

        assertExactErrorFields(result);
        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("SECRET_DB_PASSWORD");
        assertThat(body).doesNotContain("SELECT * FROM");
    }

    @Test
    void databaseConstraintViolationTranslatesOnlyTutorProfileEmailUniqueness() throws Exception {
        // Real H2 unique constraint violation (simulating race where pre-check returned empty)
        createProfile("Existing Tutor", "real-h2@example.test", "Teaches Java to beginners", "[\"java\"]");
        TutorProfileRepository realH2RaceProxy = (TutorProfileRepository) Proxy.newProxyInstance(
                TutorProfileRepository.class.getClassLoader(),
                new Class<?>[]{TutorProfileRepository.class},
                (proxy, method, args) -> {
                    if ("findByEmailIgnoreCase".equals(method.getName())) {
                        return Optional.empty();
                    }
                    try {
                        return method.invoke(tutorProfileRepository, args);
                    } catch (InvocationTargetException ex) {
                        throw ex.getTargetException();
                    }
                }
        );
        TutorProfileService serviceWithRealH2 = new TutorProfileService(realH2RaceProxy);

        TutorProfileCreateRequest dupReq = new TutorProfileCreateRequest(
                "Race Tutor", "real-h2@example.test", "Teaches concurrency safely", List.of("java")
        );
        assertThatThrownBy(() -> serviceWithRealH2.create(dupReq))
                .isInstanceOf(DuplicateTutorProfileEmailException.class);

        // Real H2 unrelated NOT NULL violation (SQLState 23502) -> must NOT be translated to DuplicateTutorProfileEmailException
        TutorProfileCreateRequest nullBioReq = new TutorProfileCreateRequest(
                "Null Bio Tutor", "null-bio@example.test", "Valid placeholder bio", List.of("java")
        );
        TutorProfileRepository notNullProxy = (TutorProfileRepository) Proxy.newProxyInstance(
                TutorProfileRepository.class.getClassLoader(),
                new Class<?>[]{TutorProfileRepository.class},
                (proxy, method, args) -> {
                    if ("findByEmailIgnoreCase".equals(method.getName())) {
                        return Optional.empty();
                    }
                    if ("saveAndFlush".equals(method.getName()) && args != null && args.length == 1 && args[0] instanceof TutorProfile p) {
                        p.setBio(null);
                    }
                    try {
                        return method.invoke(tutorProfileRepository, args);
                    } catch (InvocationTargetException ex) {
                        throw ex.getTargetException();
                    }
                }
        );
        TutorProfileService notNullService = new TutorProfileService(notNullProxy);

        assertThatThrownBy(() -> notNullService.create(nullBioReq))
                .isInstanceOf(DataIntegrityViolationException.class)
                .isNotInstanceOf(DuplicateTutorProfileEmailException.class);

        // Unrelated table unique violation mentioning 'email' -> must NOT be translated to DuplicateTutorProfileEmailException
        TutorProfileRepository otherTableMock = mock(TutorProfileRepository.class);
        when(otherTableMock.findByEmailIgnoreCase("other@example.test")).thenReturn(Optional.empty());
        org.hibernate.exception.ConstraintViolationException otherTableCause =
                new org.hibernate.exception.ConstraintViolationException(
                        "Unique index violation on PUBLIC.OTHER_USERS(EMAIL)",
                        new SQLException("Unique index violation on PUBLIC.OTHER_USERS(EMAIL)", "23505", 23505),
                        "uk_other_users_email"
                );
        when(otherTableMock.saveAndFlush(any(TutorProfile.class)))
                .thenThrow(new DataIntegrityViolationException("other table duplicate", otherTableCause));
        TutorProfileService otherTableService = new TutorProfileService(otherTableMock);

        TutorProfileCreateRequest otherReq = new TutorProfileCreateRequest(
                "Other Tutor", "other@example.test", "Teaches databases safely", List.of("sql")
        );
        assertThatThrownBy(() -> otherTableService.create(otherReq))
                .isInstanceOf(DataIntegrityViolationException.class)
                .isNotInstanceOf(DuplicateTutorProfileEmailException.class);
    }

    private void assertExactErrorFields(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        Set<String> actualFields = new TreeSet<>();
        root.propertyNames().forEach(actualFields::add);
        assertThat(actualFields).isEqualTo(EXPECTED_ERROR_FIELDS);
    }

    private long createProfile(String name, String email, String bio, String tagsJson) throws Exception {
        String body = """
                {
                  "tutorName": "%s",
                  "email": "%s",
                  "bio": "%s",
                  "tags": %s
                }
                """.formatted(name, email, bio, tagsJson);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @RestController
    static class FailingTestController {
        @GetMapping("/test/boom")
        String boom() {
            throw new RuntimeException("SECRET_DB_PASSWORD leaked in SELECT * FROM tutor_profiles");
        }
    }
}
