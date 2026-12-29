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
class TutoringOfferIntegrationTests {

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
    void sampleAshaRaoWorkflowEndToEnd() throws Exception {
        // Step 1: Create Asha Rao
        JsonNode asha = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long ashaId = asha.get("id").asLong();

        // Step 2: Create tutoring offer under Asha
        String offerPayload = """
                {
                  "title": "Java collections practice",
                  "description": "Beginner exercises on lists and maps",
                  "tags": ["collections"],
                  "ownerId": %d
                }
                """.formatted(ashaId);

        MvcResult createOfferResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(offerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title", is("Java collections practice")))
                .andExpect(jsonPath("$.description", is("Beginner exercises on lists and maps")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("collections")))
                .andExpect(jsonPath("$.ownerId", is((int) ashaId)))
                .andExpect(jsonPath("$.ownerName", is("Asha Rao")))
                .andExpect(jsonPath("$.owner").doesNotExist())
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists())
                .andReturn();

        long offerId = objectMapper.readTree(createOfferResult.getResponse().getContentAsString()).get("id").asLong();

        // Step 3: Find tutor by tag
        mockMvc.perform(get("/api/profiles/search").param("tag", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].tutorName", is("Asha Rao")));

        // Step 4: Find offer by tag
        mockMvc.perform(get("/api/listings/search").param("tag", "collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) offerId)))
                .andExpect(jsonPath("$.content[0].title", is("Java collections practice")));

        // Step 5: Retrieve offer through its owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ashaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) offerId)))
                .andExpect(jsonPath("$.content[0].ownerId", is((int) ashaId)))
                .andExpect(jsonPath("$.content[0].ownerName", is("Asha Rao")));
    }

    @Test
    void retrieveListAndReplaceOffer() throws Exception {
        JsonNode asha = createProfile("Asha Rao", "asha@example.test", "Teaches Java", "[\"java\"]");
        JsonNode vikram = createProfile("Vikram Sen", "vikram@example.test", "Teaches DSA", "[\"dsa\"]");

        JsonNode created = createOffer(
                "Java collections practice",
                "Beginner exercises on lists and maps",
                "[\"collections\"]",
                asha.get("id").asLong()
        );
        long offerId = created.get("id").asLong();
        LocalDateTime createdAt = LocalDateTime.parse(created.get("createdAt").asString());
        LocalDateTime initialUpdatedAt = LocalDateTime.parse(created.get("updatedAt").asString());

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements", is(1)));

        mockMvc.perform(get("/api/listings/{id}", offerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) offerId)))
                .andExpect(jsonPath("$.ownerId", is((int) asha.get("id").asLong())));

        Thread.sleep(25);

        String replacePayload = """
                {
                  "title": "Intermediate Collections and Streams",
                  "description": "Hands-on session covering maps, sets, and streams",
                  "tags": ["collections", "streams"],
                  "ownerId": %d
                }
                """.formatted(vikram.get("id").asLong());

        MvcResult result = mockMvc.perform(put("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replacePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) offerId)))
                .andExpect(jsonPath("$.title", is("Intermediate Collections and Streams")))
                .andExpect(jsonPath("$.description", is("Hands-on session covering maps, sets, and streams")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("collections", "streams")))
                .andExpect(jsonPath("$.ownerId", is((int) vikram.get("id").asLong())))
                .andExpect(jsonPath("$.ownerName", is("Vikram Sen")))
                .andReturn();

        JsonNode updated = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(LocalDateTime.parse(updated.get("createdAt").asString())).isEqualTo(createdAt);
        assertThat(LocalDateTime.parse(updated.get("updatedAt").asString())).isAfter(initialUpdatedAt);
    }

    @Test
    void patchOfferPreservesUntouchedFieldsSupportsEmptyTagsAndOwnerChange() throws Exception {
        JsonNode asha = createProfile("Asha Rao", "asha@example.test", "Teaches Java", "[\"java\"]");
        JsonNode vikram = createProfile("Vikram Sen", "vikram@example.test", "Teaches DSA", "[\"dsa\"]");

        JsonNode created = createOffer(
                "Java collections practice",
                "Beginner exercises on lists and maps",
                "[\"collections\", \"java\"]",
                asha.get("id").asLong()
        );
        long offerId = created.get("id").asLong();
        LocalDateTime createdAt = LocalDateTime.parse(created.get("createdAt").asString());
        LocalDateTime initialUpdatedAt = LocalDateTime.parse(created.get("updatedAt").asString());

        Thread.sleep(25);

        MvcResult patchResult = mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Java Maps Deep Dive\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Java Maps Deep Dive")))
                .andExpect(jsonPath("$.description", is("Beginner exercises on lists and maps")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("collections", "java")))
                .andExpect(jsonPath("$.ownerId", is((int) asha.get("id").asLong())))
                .andReturn();

        JsonNode afterTitlePatch = objectMapper.readTree(patchResult.getResponse().getContentAsString());
        LocalDateTime afterTitleUpdatedAt = LocalDateTime.parse(afterTitlePatch.get("updatedAt").asString());
        assertThat(LocalDateTime.parse(afterTitlePatch.get("createdAt").asString())).isEqualTo(createdAt);
        assertThat(afterTitleUpdatedAt).isAfter(initialUpdatedAt);

        Thread.sleep(25);

        // No-op patch preserves updatedAt
        MvcResult noopResult = mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": %d}".formatted(asha.get("id").asLong())))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(LocalDateTime.parse(
                objectMapper.readTree(noopResult.getResponse().getContentAsString()).get("updatedAt").asString()
        )).isEqualTo(afterTitleUpdatedAt);

        Thread.sleep(25);

        // Clear tags and transfer owner
        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tags": [],
                                  "ownerId": %d
                                }
                                """.formatted(vikram.get("id").asLong())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", hasSize(0)))
                .andExpect(jsonPath("$.ownerId", is((int) vikram.get("id").asLong())))
                .andExpect(jsonPath("$.ownerName", is("Vikram Sen")))
                .andExpect(jsonPath("$.title", is("Java Maps Deep Dive")));
    }

    @Test
    void searchOffersByTagIsCaseInsensitiveExactAndDistinct() throws Exception {
        JsonNode asha = createProfile("Asha Rao", "asha@example.test", "Teaches Java", "[\"java\"]");
        createOffer("Java collections practice", "Beginner lists and maps", "[\"collections\", \"COLLECTIONS\"]", asha.get("id").asLong());
        createOffer("Collection Framework Internals", "HashMap internals", "[\"collections-advanced\"]", asha.get("id").asLong());

        mockMvc.perform(get("/api/listings/search").param("tag", "collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title", is("Java collections practice")));

        mockMvc.perform(get("/api/listings/search").param("tag", "CoLLeCtIoNs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title", is("Java collections practice")));

        mockMvc.perform(get("/api/listings/search").param("tag", "docker"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));

        mockMvc.perform(get("/api/listings/search").param("tag", ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownerLookupsAndErrorCases() throws Exception {
        JsonNode ownerWithoutOffers = createProfile("Meera Nair", "meera@example.test", "Teaches DBMS", "[\"sql\"]");
        long meeraId = ownerWithoutOffers.get("id").asLong();

        // Existing owner with no offers -> 200 empty page
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", meeraId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));

        // Unknown owner -> 404
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999))
                .andExpect(status().isNotFound());

        // Unknown offer -> 404
        mockMvc.perform(get("/api/listings/{id}", 99999))
                .andExpect(status().isNotFound());

        // Create offer with nonexistent owner -> 404
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Orphan Offer",
                                  "description": "Should fail",
                                  "tags": ["java"],
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());

        // Invalid offer payload -> 400
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "   ",
                                  "description": "",
                                  "tags": ["java"],
                                  "ownerId": -1
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Updating offer to nonexistent owner -> 404
        JsonNode offer = createOffer("SQL Joins", "Inner and outer joins", "[\"sql\"]", meeraId);
        mockMvc.perform(patch("/api/listings/{id}", offer.get("id").asLong())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": 99999}"))
                .andExpect(status().isNotFound());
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

    private JsonNode createOffer(String title, String description, String tagsJson, long ownerId) throws Exception {
        String body = """
                {
                  "title": "%s",
                  "description": "%s",
                  "tags": %s,
                  "ownerId": %d
                }
                """.formatted(title, description, tagsJson, ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
