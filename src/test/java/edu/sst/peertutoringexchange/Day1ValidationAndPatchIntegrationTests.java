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
class Day1ValidationAndPatchIntegrationTests {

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
    void profileTrimmedLengthAndTagConstraintsOnCreateAndReplace() throws Exception {
        // tutorName trimmed length 1 rejected; bio trimmed length 4 rejected
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "   a   ",
                                  "email": "a@example.test",
                                  "bio": "Valid bio text",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Asha",
                                  "email": "a@example.test",
                                  "bio": "  abcd  ",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Email > 254 characters rejected
        String longEmail = "a".repeat(245) + "@example.com";
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Asha",
                                  "email": "%s",
                                  "bio": "Valid bio text",
                                  "tags": ["java"]
                                }
                                """.formatted(longEmail)))
                .andExpect(status().isBadRequest());

        // 11 tags (even with a duplicate) rejected
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Asha",
                                  "email": "a@example.test",
                                  "bio": "Valid bio text",
                                  "tags": ["java","java","t2","t3","t4","t5","t6","t7","t8","t9","t10"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Tag > 40 chars after trimming, blank tag, and null tag rejected
        String tag41 = "t".repeat(41);
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Asha",
                                  "email": "a@example.test",
                                  "bio": "Valid bio text",
                                  "tags": ["%s"]
                                }
                                """.formatted(tag41)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Asha",
                                  "email": "a@example.test",
                                  "bio": "Valid bio text",
                                  "tags": ["   "]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Asha",
                                  "email": "a@example.test",
                                  "bio": "Valid bio text",
                                  "tags": ["java", null]
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertThat(tutorProfileRepository.count()).isZero();

        // Exact lower/upper trimmed boundaries accepted (name=2, bio=5, tag=40, padded with spaces)
        String name2 = "  Ab  ";
        String bio5 = "  Hello  ";
        String tag40 = "   " + "x".repeat(40) + "   ";
        MvcResult createdResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "%s",
                                  "email": "  edge@example.test  ",
                                  "bio": "%s",
                                  "tags": ["%s"]
                                }
                                """.formatted(name2, bio5, tag40)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tutorName", is("Ab")))
                .andExpect(jsonPath("$.email", is("edge@example.test")))
                .andExpect(jsonPath("$.bio", is("Hello")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("x".repeat(40))))
                .andReturn();

        long id = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("id").asLong();

        // Exact upper boundaries on PUT (name=100, bio=1000, 10 tags) + reject name=101 without modifying DB
        String name100 = "  " + "n".repeat(100) + "  ";
        String bio1000 = "  " + "b".repeat(1000) + "  ";
        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "%s",
                                  "email": "edge@example.test",
                                  "bio": "%s",
                                  "tags": ["t1","t2","t3","t4","t5","t6","t7","t8","t9","t10"]
                                }
                                """.formatted(name100, bio1000)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tutorName", is("n".repeat(100))))
                .andExpect(jsonPath("$.bio", is("b".repeat(1000))))
                .andExpect(jsonPath("$.tags", hasSize(10)));

        // Invalid PUT (name=101) leaves DB record unchanged
        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "%s",
                                  "email": "changed@example.test",
                                  "bio": "Valid replacement bio",
                                  "tags": ["java"]
                                }
                                """.formatted("n".repeat(101))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tutorName", is("n".repeat(100))))
                .andExpect(jsonPath("$.email", is("edge@example.test")));
    }

    @Test
    void profilePatchRejectsExplicitNullSupportsEmptyNoOpAndEmptyTagsAndPreservesData() throws Exception {
        JsonNode created = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\", \"oop\"]");
        long id = created.get("id").asLong();
        LocalDateTime initialUpdatedAt = LocalDateTime.parse(created.get("updatedAt").asString());

        // Explicit null for every field rejected with 400
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorName\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": null}"))
                .andExpect(status().isBadRequest());

        // Mixed valid + explicit null rejected and leaves DB untouched
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorName\": \"Should Not Persist\", \"email\": null}"))
                .andExpect(status().isBadRequest());

        // Empty PATCH is valid no-op
        Thread.sleep(20);
        MvcResult noopResult = mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tutorName", is("Asha Rao")))
                .andExpect(jsonPath("$.email", is("asha@example.test")))
                .andExpect(jsonPath("$.bio", is("Teaches Java to beginners")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java", "oop")))
                .andReturn();
        assertThat(LocalDateTime.parse(
                objectMapper.readTree(noopResult.getResponse().getContentAsString()).get("updatedAt").asString()
        )).isEqualTo(initialUpdatedAt);

        // Multi-line bio accepted and tags cleared via []
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\": \"Line one\\nLine two\", \"tags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio", is("Line one\nLine two")))
                .andExpect(jsonPath("$.tags", hasSize(0)));
    }

    @Test
    void offerValidationAndPatchExplicitNullRejection() throws Exception {
        JsonNode asha = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long ashaId = asha.get("id").asLong();

        // title trimmed len 1 rejected; description trimmed len 4 rejected; ownerId missing/0/-1 rejected
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "  x  ",
                                  "description": "Valid description",
                                  "tags": ["java"],
                                  "ownerId": %d
                                }
                                """.formatted(ashaId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Valid Title",
                                  "description": "  1234  ",
                                  "tags": ["java"],
                                  "ownerId": %d
                                }
                                """.formatted(ashaId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Valid Title",
                                  "description": "Valid description",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Valid Title",
                                  "description": "Valid description",
                                  "tags": ["java"],
                                  "ownerId": 0
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertThat(tutoringOfferRepository.count()).isZero();

        // Valid create with padded trimmed boundaries (title=2, description=5)
        MvcResult createdOfferResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "  Go  ",
                                  "description": "  Learn  ",
                                  "tags": ["go"],
                                  "ownerId": %d
                                }
                                """.formatted(ashaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("Go")))
                .andExpect(jsonPath("$.description", is("Learn")))
                .andReturn();

        long offerId = objectMapper.readTree(createdOfferResult.getResponse().getContentAsString()).get("id").asLong();

        // Explicit null for every offer PATCH field rejected with 400
        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": null}"))
                .andExpect(status().isBadRequest());

        // Mixed valid + explicit null rejected and leaves DB untouched
        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Should Not Persist\", \"ownerId\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/{id}", offerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Go")))
                .andExpect(jsonPath("$.ownerId", is((int) ashaId)));

        // Empty PATCH no-op & empty tags array clears tags
        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", containsInAnyOrder("go")));

        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", hasSize(0)));
    }

    @Test
    void pathIdsAndSearchTagParametersAreValidated() throws Exception {
        // Non-positive path IDs on profile endpoints
        mockMvc.perform(get("/api/profiles/{id}", 0)).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/{id}", -5)).andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/profiles/{id}", 0)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Asha Rao",
                                  "email": "asha@example.test",
                                  "bio": "Teaches Java to beginners",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/profiles/{id}", -1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        // Non-positive path IDs on listing endpoints
        mockMvc.perform(get("/api/listings/{id}", 0)).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/{id}", -3)).andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/listings/{id}", -1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java practice",
                                  "description": "Beginner exercises",
                                  "tags": ["java"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/listings/{id}", 0)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 0)).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", -2)).andExpect(status().isBadRequest());

        // Search tag parameter validation (missing, blank, >40 chars rejected; 1 and 40 trimmed accepted)
        mockMvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/search").param("tag", "   ")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/search").param("tag", "a".repeat(41))).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/search").param("tag", "  c  ")).andExpect(status().isOk());
        mockMvc.perform(get("/api/profiles/search").param("tag", "  " + "a".repeat(40) + "  ")).andExpect(status().isOk());

        mockMvc.perform(get("/api/listings/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "a".repeat(41))).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "  c  ")).andExpect(status().isOk());
        mockMvc.perform(get("/api/listings/search").param("tag", "  " + "a".repeat(40) + "  ")).andExpect(status().isOk());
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
