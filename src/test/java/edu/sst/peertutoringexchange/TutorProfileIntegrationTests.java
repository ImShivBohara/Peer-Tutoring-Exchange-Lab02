package edu.sst.peertutoringexchange;

import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TutorProfileIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TutorProfileRepository tutorProfileRepository;

    @Autowired
    private TutoringOfferRepository tutoringOfferRepository;

    @BeforeEach
    void setUp() {
        tutoringOfferRepository.deleteAll();
        tutorProfileRepository.deleteAll();
    }

    @Test
    void createRetrieveAndListProfiles() throws Exception {
        String payload = """
                {
                  "tutorName": "Asha Rao",
                  "email": "Asha@Example.Test",
                  "bio": "Teaches Java to beginners",
                  "tags": [" Java ", "java", "Spring"]
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.tutorName", is("Asha Rao")))
                .andExpect(jsonPath("$.email", is("asha@example.test")))
                .andExpect(jsonPath("$.bio", is("Teaches Java to beginners")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java", "spring")))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists())
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long id = created.get("id").asLong();

        mockMvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) id)))
                .andExpect(jsonPath("$.tutorName", is("Asha Rao")))
                .andExpect(jsonPath("$.email", is("asha@example.test")))
                .andExpect(jsonPath("$.tags", hasSize(2)));

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) id)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(10)))
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.totalPages", is(1)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));
    }

    @Test
    void replaceProfilePreservesIdAndCreatedAtAndUpdatesUpdatedAt() throws Exception {
        JsonNode created = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long id = created.get("id").asLong();
        LocalDateTime createdAt = LocalDateTime.parse(created.get("createdAt").asString());
        LocalDateTime initialUpdatedAt = LocalDateTime.parse(created.get("updatedAt").asString());

        Thread.sleep(25);

        String replacePayload = """
                {
                  "tutorName": "Asha K. Rao",
                  "email": "asha.rao@example.test",
                  "bio": "Teaches core Java and Spring Boot",
                  "tags": ["java", "springboot"]
                }
                """;

        MvcResult result = mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replacePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) id)))
                .andExpect(jsonPath("$.tutorName", is("Asha K. Rao")))
                .andExpect(jsonPath("$.email", is("asha.rao@example.test")))
                .andExpect(jsonPath("$.bio", is("Teaches core Java and Spring Boot")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java", "springboot")))
                .andReturn();

        JsonNode updated = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(LocalDateTime.parse(updated.get("createdAt").asString())).isEqualTo(createdAt);
        assertThat(LocalDateTime.parse(updated.get("updatedAt").asString())).isAfter(initialUpdatedAt);
    }

    @Test
    void patchProfilePreservesOmittedFieldsAndClearsEmptyTags() throws Exception {
        JsonNode created = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\", \"dsa\"]");
        long id = created.get("id").asLong();
        LocalDateTime createdAt = LocalDateTime.parse(created.get("createdAt").asString());
        LocalDateTime initialUpdatedAt = LocalDateTime.parse(created.get("updatedAt").asString());

        Thread.sleep(25);

        // Only bio supplied; email omitted (preserved)
        String patchBioPayload = """
                {
                  "bio": "Teaches Java collections and OOP"
                }
                """;

        MvcResult bioResult = mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBioPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) id)))
                .andExpect(jsonPath("$.tutorName", is("Asha Rao")))
                .andExpect(jsonPath("$.email", is("asha@example.test")))
                .andExpect(jsonPath("$.bio", is("Teaches Java collections and OOP")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java", "dsa")))
                .andReturn();

        JsonNode afterBioPatch = objectMapper.readTree(bioResult.getResponse().getContentAsString());
        LocalDateTime afterBioUpdatedAt = LocalDateTime.parse(afterBioPatch.get("updatedAt").asString());
        assertThat(LocalDateTime.parse(afterBioPatch.get("createdAt").asString())).isEqualTo(createdAt);
        assertThat(afterBioUpdatedAt).isAfter(initialUpdatedAt);

        Thread.sleep(25);

        // No-op patch should not change updatedAt
        MvcResult noopResult = mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode afterNoop = objectMapper.readTree(noopResult.getResponse().getContentAsString());
        assertThat(LocalDateTime.parse(afterNoop.get("updatedAt").asString())).isEqualTo(afterBioUpdatedAt);

        Thread.sleep(25);

        // Empty array clears existing tags
        MvcResult clearTagsResult = mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", hasSize(0)))
                .andExpect(jsonPath("$.tutorName", is("Asha Rao")))
                .andReturn();

        JsonNode afterClear = objectMapper.readTree(clearTagsResult.getResponse().getContentAsString());
        assertThat(LocalDateTime.parse(afterClear.get("updatedAt").asString())).isAfter(afterBioUpdatedAt);
    }

    @Test
    void searchProfilesByTagIsCaseInsensitiveExactAndDistinct() throws Exception {
        createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\", \"JAVA\"]");
        createProfile("Rohan Mehta", "rohan@example.test", "Teaches JavaScript", "[\"javascript\"]");

        mockMvc.perform(get("/api/profiles/search").param("tag", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].tutorName", is("Asha Rao")));

        mockMvc.perform(get("/api/profiles/search").param("tag", "JaVa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].tutorName", is("Asha Rao")));

        mockMvc.perform(get("/api/profiles/search").param("tag", "python"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateEmailsConflictCaseInsensitively() throws Exception {
        JsonNode first = createProfile("Asha Rao", "asha@example.test", "Teaches Java", "[\"java\"]");
        JsonNode second = createProfile("Rohan Mehta", "rohan@example.test", "Teaches SQL", "[\"sql\"]");

        // Exact duplicate on POST
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Duplicate Tutor",
                                  "email": "asha@example.test",
                                  "bio": "Teaches Java basics",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isConflict());

        // Case-insensitive duplicate on POST
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Duplicate Case Tutor",
                                  "email": "ASHA@EXAMPLE.TEST",
                                  "bio": "Teaches Java basics",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isConflict());

        // Conflicting email on PUT
        mockMvc.perform(put("/api/profiles/{id}", second.get("id").asLong())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Rohan Mehta",
                                  "email": "ASHA@example.test",
                                  "bio": "Teaches SQL",
                                  "tags": ["sql"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.path", is("/api/profiles/" + second.get("id").asLong())))
                .andExpect(jsonPath("$.errors.length()", is(0)));

        // Conflicting email on PATCH
        mockMvc.perform(patch("/api/profiles/{id}", second.get("id").asLong())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"Asha@Example.Test\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.path", is("/api/profiles/" + second.get("id").asLong())))
                .andExpect(jsonPath("$.errors.length()", is(0)));

        // Updating own email with different case succeeds
        mockMvc.perform(put("/api/profiles/{id}", first.get("id").asLong())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Asha Rao",
                                  "email": "ASHA@EXAMPLE.TEST",
                                  "bio": "Teaches Java",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("asha@example.test")));
    }

    @Test
    void unknownProfileAndInvalidPayloadsReturnExpectedStatuses() throws Exception {
        mockMvc.perform(get("/api/profiles/{id}", 99999))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "",
                                  "email": "not-an-email",
                                  "bio": "",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Missing Tags",
                                  "email": "missing@example.test",
                                  "bio": "Valid bio text"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    private JsonNode createProfile(String name, String email, String bio, String tagsJson) throws Exception {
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

        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
