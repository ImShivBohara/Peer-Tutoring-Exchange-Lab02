package edu.sst.peertutoringexchange;

import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

        // Explicit null for every field rejected with 400 and clean field key in ErrorResponse.errors
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorName\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.tutorName", is("Tutor name must not be null")))
                .andExpect(jsonPath("$.errors.tutorNameNotExplicitNull").doesNotExist());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.email", is("Email must not be null")))
                .andExpect(jsonPath("$.errors.emailNotExplicitNull").doesNotExist());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.bio", is("Bio must not be null")))
                .andExpect(jsonPath("$.errors.bioNotExplicitNull").doesNotExist());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.tags").isString())
                .andExpect(jsonPath("$.errors.tagsNotExplicitNull").doesNotExist());

        // Mixed invalid + explicit null reports both clean field keys and leaves DB untouched
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorName\": \"a\", \"email\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tutorName").isString())
                .andExpect(jsonPath("$.errors.email", is("Email must not be null")));

        // Mixed valid + explicit null rejected and leaves DB untouched
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorName\": \"Should Not Persist\", \"email\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email", is("Email must not be null")));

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
        LocalDateTime initialOfferUpdatedAt = LocalDateTime.parse(
                objectMapper.readTree(createdOfferResult.getResponse().getContentAsString()).get("updatedAt").asString()
        );

        // Explicit null for every offer PATCH field rejected with 400 and clean field keys
        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title", is("Title must not be null")))
                .andExpect(jsonPath("$.errors.titleNotExplicitNull").doesNotExist());

        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description", is("Description must not be null")))
                .andExpect(jsonPath("$.errors.descriptionNotExplicitNull").doesNotExist());

        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").isString())
                .andExpect(jsonPath("$.errors.tagsNotExplicitNull").doesNotExist());

        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId", is("Owner ID must not be null")))
                .andExpect(jsonPath("$.errors.ownerIdNotExplicitNull").doesNotExist());

        // Mixed valid + explicit null rejected and leaves DB untouched
        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Should Not Persist\", \"ownerId\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId", is("Owner ID must not be null")));

        mockMvc.perform(get("/api/listings/{id}", offerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Go")))
                .andExpect(jsonPath("$.ownerId", is((int) ashaId)));

        // Empty PATCH no-op preserves updatedAt & empty tags array clears tags
        Thread.sleep(25);
        MvcResult offerNoop = mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", containsInAnyOrder("go")))
                .andReturn();
        assertThat(LocalDateTime.parse(
                objectMapper.readTree(offerNoop.getResponse().getContentAsString()).get("updatedAt").asString()
        )).isEqualTo(initialOfferUpdatedAt);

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
        mockMvc.perform(get("/api/profiles/search").param("tag", "  " + "a".repeat(41) + "  ")).andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "a".repeat(41))).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "  c  ")).andExpect(status().isOk());
        mockMvc.perform(get("/api/listings/search").param("tag", "  " + "a".repeat(40) + "  ")).andExpect(status().isOk());
        mockMvc.perform(get("/api/listings/search").param("tag", "  " + "a".repeat(41) + "  ")).andExpect(status().isBadRequest());
    }

    @Test
    void emailExactLengthBoundariesAndUpdateFormatValidation() throws Exception {
        // Exact 254-character valid email (local part <= 64 chars per RFC/Hibernate Validator)
        String domain200 = "d".repeat(50) + "." + "e".repeat(50) + "." + "f".repeat(50) + "." + "g".repeat(41) + ".com";
        String email254 = "a".repeat(254 - 1 - domain200.length()) + "@" + domain200;
        assertThat(email254).hasSize(254);

        MvcResult created = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Email Edge Tutor",
                                  "email": "  %s  ",
                                  "bio": "Valid bio for email boundary test",
                                  "tags": []
                                }
                                """.formatted(email254)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is(email254)))
                .andExpect(jsonPath("$.tags", hasSize(0)))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // 255-character email rejected on POST, PUT, PATCH
        String email255 = "a" + email254;
        assertThat(email255).hasSize(255);

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Email Edge Tutor",
                                  "email": "%s",
                                  "bio": "Valid bio for email boundary test",
                                  "tags": ["java"]
                                }
                                """.formatted(email255)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").isString());

        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Email Edge Tutor",
                                  "email": "%s",
                                  "bio": "Valid bio for email boundary test",
                                  "tags": ["java"]
                                }
                                """.formatted(email255)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").isString());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"%s\"}".formatted(email255)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").isString());

        // Invalid email format on PUT and PATCH
        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Email Edge Tutor",
                                  "email": "not-an-email",
                                  "bio": "Valid bio for email boundary test",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").isString());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"still-not-valid\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").isString());

        // Profile bio 1001 rejected on POST and PUT; invalid tutorName/bio rejected on PATCH
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Valid Name",
                                  "email": "bio1001@example.test",
                                  "bio": "%s",
                                  "tags": ["c"]
                                }
                                """.formatted("b".repeat(1001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.bio").isString());

        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Email Edge Tutor",
                                  "email": "%s",
                                  "bio": "%s",
                                  "tags": ["c"]
                                }
                                """.formatted(email254, "b".repeat(1001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.bio").isString());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorName\": \"x\", \"bio\": \"hi\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tutorName").isString())
                .andExpect(jsonPath("$.errors.bio").isString());

        // Profile explicit null tags rejected on POST; 1-char trimmed tag accepted on PUT
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Null Tags",
                                  "email": "nulltags@example.test",
                                  "bio": "Valid bio text",
                                  "tags": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").isString());

        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tutorName": "Email Edge Tutor",
                                  "email": "%s",
                                  "bio": "Valid bio for email boundary test",
                                  "tags": ["  c  "]
                                }
                                """.formatted(email254)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", containsInAnyOrder("c")));
    }

    @Test
    void offerUpperBoundariesTagsAndOwnerIdOnWriteOperations() throws Exception {
        long ownerId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]").get("id").asLong();

        // Offer exact upper bounds (title=100, description=1000, 10 tags, 1-char trimmed tag, 40-char tag)
        String title100 = "  " + "t".repeat(100) + "  ";
        String desc1000 = "  " + "d".repeat(1000) + "  ";
        MvcResult created = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "description": "%s",
                                  "tags": ["  c  ","t2","t3","t4","t5","t6","t7","t8","t9","%s"],
                                  "ownerId": %d
                                }
                                """.formatted(title100, desc1000, "z".repeat(40), ownerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("t".repeat(100))))
                .andExpect(jsonPath("$.description", is("d".repeat(1000))))
                .andExpect(jsonPath("$.tags", hasSize(10)))
                .andReturn();

        long offerId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Empty tags array accepted on POST
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "No Tags Offer",
                                  "description": "Valid description here",
                                  "tags": [],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tags", hasSize(0)));

        // Overlong title (101) and description (1001) rejected on POST, PUT (isolated), and PATCH
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "description": "%s",
                                  "tags": ["java"],
                                  "ownerId": %d
                                }
                                """.formatted("t".repeat(101), "d".repeat(1001), ownerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").isString())
                .andExpect(jsonPath("$.errors.description").isString());

        mockMvc.perform(put("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "description": "Valid description text",
                                  "tags": ["java"],
                                  "ownerId": %d
                                }
                                """.formatted("t".repeat(101), ownerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").isString())
                .andExpect(jsonPath("$.errors.description").doesNotExist());

        mockMvc.perform(put("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Valid Offer Title",
                                  "description": "%s",
                                  "tags": ["java"],
                                  "ownerId": %d
                                }
                                """.formatted("d".repeat(1001), ownerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").isString())
                .andExpect(jsonPath("$.errors.title").doesNotExist());

        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"%s\", \"description\": \"%s\"}".formatted("t".repeat(101), "d".repeat(1001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").isString())
                .andExpect(jsonPath("$.errors.description").isString());

        // Missing tags (POST), null tags (PUT), 11 tags with duplicate (POST), and blank/null/41-char tags (POST) rejected
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Missing Tags",
                                  "description": "Valid description text",
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").isString());

        mockMvc.perform(put("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Null Tags",
                                  "description": "Valid description text",
                                  "tags": null,
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").isString());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Too Many Tags",
                                  "description": "Valid description text",
                                  "tags": ["java","java","t2","t3","t4","t5","t6","t7","t8","t9","t10"],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").isString());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Bad Tag Elements",
                                  "description": "Valid description text",
                                  "tags": ["   ", null, "%s"],
                                  "ownerId": %d
                                }
                                """.formatted("k".repeat(41), ownerId)))
                .andExpect(status().isBadRequest());

        // Invalid ownerId: null on POST, 0 on PUT (0 and -1 on PATCH tested separately)
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Null Owner",
                                  "description": "Valid description text",
                                  "tags": ["java"],
                                  "ownerId": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").isString());

        mockMvc.perform(put("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Bad Owner",
                                  "description": "Valid description text",
                                  "tags": ["java"],
                                  "ownerId": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").isString());
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void patchRejectsNonPositiveOwnerId(long invalidOwnerId) throws Exception {
        long ownerId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]").get("id").asLong();
        MvcResult created = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Valid Offer",
                                  "description": "Valid offer description",
                                  "tags": ["java"],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isCreated())
                .andReturn();
        long offerId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": %d}".formatted(invalidOwnerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").isString());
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
