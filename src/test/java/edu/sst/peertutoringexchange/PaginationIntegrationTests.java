package edu.sst.peertutoringexchange;

import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaginationIntegrationTests {

    private static final Set<String> EXPECTED_PAGE_FIELDS = Set.of(
            "content", "page", "size", "totalElements", "totalPages", "first", "last"
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TutorProfileRepository tutorProfileRepository;

    @Autowired
    private TutoringOfferRepository tutoringOfferRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        tutoringOfferRepository.deleteAll();
        tutorProfileRepository.deleteAll();
    }

    @Test
    void profileFindAllEmptyAndMultiPagePagination() throws Exception {
        // Empty database
        MvcResult emptyResult = mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(10)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)))
                .andReturn();
        assertExactPageFields(emptyResult);

        // Create 12 profiles
        List<Long> createdIds = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            String tags = i % 2 == 0 ? "[\"java\", \"JAVA\", \"spring\"]" : "[\"sql\", \"dbms\"]";
            createdIds.add(createProfile(
                    "Tutor %02d".formatted(i),
                    "tutor%02d@example.test".formatted(i),
                    "Teaches topic number %02d to students".formatted(i),
                    tags
            ));
        }

        // Default pagination (page=0, size=10)
        MvcResult defaultPage = mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(10)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(10)))
                .andExpect(jsonPath("$.totalElements", is(12)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)))
                .andReturn();
        assertExactPageFields(defaultPage);
        assertIdsEqual(defaultPage, createdIds.subList(0, 10));

        // page=0, size=2
        MvcResult page0 = mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.totalElements", is(12)))
                .andExpect(jsonPath("$.totalPages", is(6)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)))
                .andReturn();
        assertIdsEqual(page0, createdIds.subList(0, 2));

        // page=1, size=2
        MvcResult page1 = mockMvc.perform(get("/api/profiles").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page", is(1)))
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.totalElements", is(12)))
                .andExpect(jsonPath("$.totalPages", is(6)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(false)))
                .andReturn();
        assertIdsEqual(page1, createdIds.subList(2, 4));

        // Last page (page=5, size=2)
        MvcResult lastPage = mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page", is(5)))
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.totalElements", is(12)))
                .andExpect(jsonPath("$.totalPages", is(6)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)))
                .andReturn();
        assertIdsEqual(lastPage, createdIds.subList(10, 12));

        // Out-of-range page with matching records -> first=false, last=true
        mockMvc.perform(get("/api/profiles").param("page", "999").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(999)))
                .andExpect(jsonPath("$.size", is(5)))
                .andExpect(jsonPath("$.totalElements", is(12)))
                .andExpect(jsonPath("$.totalPages", is(3)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)));

        // Verify content item uses existing TutorProfileResponse DTO fields
        JsonNode firstItem = objectMapper.readTree(defaultPage.getResponse().getContentAsString()).get("content").get(0);
        assertThat(firstItem.has("id")).isTrue();
        assertThat(firstItem.has("tutorName")).isTrue();
        assertThat(firstItem.has("email")).isTrue();
        assertThat(firstItem.has("bio")).isTrue();
        assertThat(firstItem.has("tags")).isTrue();
        assertThat(firstItem.has("createdAt")).isTrue();
        assertThat(firstItem.has("updatedAt")).isTrue();
    }

    @Test
    void profileSearchPaginationDistinctCountsAndNoMatch() throws Exception {
        List<Long> javaIds = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            if (i <= 7) {
                javaIds.add(createProfile(
                        "Java Tutor %02d".formatted(i),
                        "java%02d@example.test".formatted(i),
                        "Teaches Java collections and OOP",
                        "[\"java\", \"JAVA\", \"spring\"]"
                ));
            } else {
                createProfile(
                        "SQL Tutor %02d".formatted(i),
                        "sql%02d@example.test".formatted(i),
                        "Teaches relational database queries",
                        "[\"sql\", \"postgres\"]"
                );
            }
        }

        // Tag search page 0 (size 3)
        MvcResult page0 = mockMvc.perform(get("/api/profiles/search")
                        .param("tag", "JaVa")
                        .param("page", "0")
                        .param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(3)))
                .andExpect(jsonPath("$.totalElements", is(7)))
                .andExpect(jsonPath("$.totalPages", is(3)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)))
                .andReturn();
        assertExactPageFields(page0);
        assertIdsEqual(page0, javaIds.subList(0, 3));

        // Tag search page 2 (final partial page)
        MvcResult page2 = mockMvc.perform(get("/api/profiles/search")
                        .param("tag", "java")
                        .param("page", "2")
                        .param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page", is(2)))
                .andExpect(jsonPath("$.size", is(3)))
                .andExpect(jsonPath("$.totalElements", is(7)))
                .andExpect(jsonPath("$.totalPages", is(3)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)))
                .andReturn();
        assertIdsEqual(page2, javaIds.subList(6, 7));

        // Out-of-range page for matching tag
        mockMvc.perform(get("/api/profiles/search")
                        .param("tag", "java")
                        .param("page", "10")
                        .param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(10)))
                .andExpect(jsonPath("$.size", is(3)))
                .andExpect(jsonPath("$.totalElements", is(7)))
                .andExpect(jsonPath("$.totalPages", is(3)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)));

        // No match -> both first and last true
        mockMvc.perform(get("/api/profiles/search")
                        .param("tag", "rust")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(5)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));
    }

    @Test
    void offerFindAllAndSearchPagination() throws Exception {
        long ownerA = createProfile("Owner A", "ownera@example.test", "Teaches Java and collections", "[\"java\"]");
        long ownerB = createProfile("Owner B", "ownerb@example.test", "Teaches SQL and databases", "[\"sql\"]");

        List<Long> allOfferIds = new ArrayList<>();
        List<Long> javaOfferIds = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            long owner = i <= 8 ? ownerA : ownerB;
            String tags = i <= 6 ? "[\"java\", \"JAVA\", \"collections\"]" : "[\"sql\", \"indexing\"]";
            long offerId = createOffer(
                    "Offer %02d".formatted(i),
                    "Practice session %02d for learners".formatted(i),
                    tags,
                    owner
            );
            allOfferIds.add(offerId);
            if (i <= 6) {
                javaOfferIds.add(offerId);
            }
        }

        // Default /api/listings pagination
        MvcResult defaultListings = mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(10)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(10)))
                .andExpect(jsonPath("$.totalElements", is(12)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)))
                .andReturn();
        assertExactPageFields(defaultListings);
        assertIdsEqual(defaultListings, allOfferIds.subList(0, 10));

        // Second page (page=1, size=10)
        MvcResult secondListings = mockMvc.perform(get("/api/listings").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page", is(1)))
                .andExpect(jsonPath("$.size", is(10)))
                .andExpect(jsonPath("$.totalElements", is(12)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)))
                .andReturn();
        assertIdsEqual(secondListings, allOfferIds.subList(10, 12));

        // Mixed-case distinct tag search across pages
        MvcResult tagPage0 = mockMvc.perform(get("/api/listings/search")
                        .param("tag", "JaVa")
                        .param("page", "0")
                        .param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(4)))
                .andExpect(jsonPath("$.totalElements", is(6)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)))
                .andReturn();
        assertIdsEqual(tagPage0, javaOfferIds.subList(0, 4));

        MvcResult tagPage1 = mockMvc.perform(get("/api/listings/search")
                        .param("tag", "java")
                        .param("page", "1")
                        .param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements", is(6)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)))
                .andReturn();
        assertIdsEqual(tagPage1, javaOfferIds.subList(4, 6));

        // Out-of-range page on offer search
        mockMvc.perform(get("/api/listings/search")
                        .param("tag", "java")
                        .param("page", "50")
                        .param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(50)))
                .andExpect(jsonPath("$.size", is(4)))
                .andExpect(jsonPath("$.totalElements", is(6)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)));

        // No match on offer search
        mockMvc.perform(get("/api/listings/search").param("tag", "haskell"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));
    }

    @Test
    void ownerPaginationCoversMultipleOffersEmptyOwnerAndUnknownOwner() throws Exception {
        long ownerWithOffers = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long ownerWithoutOffers = createProfile("Meera Nair", "meera@example.test", "Teaches DBMS fundamentals", "[\"sql\"]");

        List<Long> ownerOfferIds = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            ownerOfferIds.add(createOffer(
                    "Asha Offer %02d".formatted(i),
                    "Beginner exercises part %02d".formatted(i),
                    "[\"java\"]",
                    ownerWithOffers
            ));
        }

        // First page (size 2)
        MvcResult page0 = mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerWithOffers)
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.totalElements", is(5)))
                .andExpect(jsonPath("$.totalPages", is(3)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)))
                .andReturn();
        assertExactPageFields(page0);
        assertIdsEqual(page0, ownerOfferIds.subList(0, 2));

        // Second page (size 2)
        MvcResult page1 = mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerWithOffers)
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page", is(1)))
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.totalElements", is(5)))
                .andExpect(jsonPath("$.totalPages", is(3)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(false)))
                .andReturn();
        assertIdsEqual(page1, ownerOfferIds.subList(2, 4));

        // Out-of-range page for existing owner with offers
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerWithOffers)
                        .param("page", "99")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(99)))
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.totalElements", is(5)))
                .andExpect(jsonPath("$.totalPages", is(3)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)));

        // Existing owner with no offers
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerWithoutOffers))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(10)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));

        // Unknown owner -> 404
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidPaginationParametersReturnBadRequestOnAllFiveEndpoints() throws Exception {
        long ownerId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");

        List<String[]> endpoints = List.of(
                new String[]{"/api/profiles", null},
                new String[]{"/api/profiles/search", "java"},
                new String[]{"/api/listings", null},
                new String[]{"/api/listings/search", "java"},
                new String[]{"/api/listings/by-owner/" + ownerId, null}
        );

        String[][] invalidParams = {
                {"-1", "10"},
                {"0", "0"},
                {"0", "101"},
                {"abc", "10"},
                {"0", "abc"}
        };

        for (String[] endpoint : endpoints) {
            for (String[] params : invalidParams) {
                var request = get(endpoint[0])
                        .param("page", params[0])
                        .param("size", params[1]);
                if (endpoint[1] != null) {
                    request.param("tag", endpoint[1]);
                }
                mockMvc.perform(request).andExpect(status().isBadRequest());
            }
        }
    }

    @Test
    void validBoundarySizesOneAndHundredWorkAcrossEndpoints() throws Exception {
        long ownerId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        createProfile("Rohan Mehta", "rohan@example.test", "Teaches Java streams and OOP", "[\"java\"]");
        createOffer("Offer 1", "First Java practice session", "[\"java\"]", ownerId);
        createOffer("Offer 2", "Second Java practice session", "[\"java\"]", ownerId);

        // size=1 produces 2 total pages
        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.size", is(1)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)));

        // size=100 returns all records on a single page
        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.size", is(100)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(1)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId).param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(2)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId).param("page", "0").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.size", is(100)))
                .andExpect(jsonPath("$.totalPages", is(1)));
    }

    @Test
    void countDistinctTagQueriesHandleRawDuplicateCaseTagRows() throws Exception {
        long profileId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long offerId = createOffer("Java Practice", "Beginner Java practice session", "[\"java\"]", profileId);

        // Insert raw mixed-case duplicate tag rows directly into join tables, bypassing service deduplication
        jdbcTemplate.update("INSERT INTO tutor_profile_tags (tutor_profile_id, tag) VALUES (?, ?)", profileId, "JAVA");
        jdbcTemplate.update("INSERT INTO tutor_profile_tags (tutor_profile_id, tag) VALUES (?, ?)", profileId, "Java");
        jdbcTemplate.update("INSERT INTO tutoring_offer_tags (tutoring_offer_id, tag) VALUES (?, ?)", offerId, "JAVA");
        jdbcTemplate.update("INSERT INTO tutoring_offer_tags (tutoring_offer_id, tag) VALUES (?, ?)", offerId, "JaVa");

        // Verify COUNT(DISTINCT ...) and DISTINCT rows return 1, not 3
        mockMvc.perform(get("/api/profiles/search").param("tag", "java").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.totalPages", is(1)));

        mockMvc.perform(get("/api/listings/search").param("tag", "java").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.totalPages", is(1)));
    }

    private void assertExactPageFields(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        Set<String> actualFields = new TreeSet<>();
        root.propertyNames().forEach(actualFields::add);
        assertThat(actualFields).isEqualTo(EXPECTED_PAGE_FIELDS);
    }

    private void assertIdsEqual(MvcResult result, List<Long> expectedIds) throws Exception {
        JsonNode content = objectMapper.readTree(result.getResponse().getContentAsString()).get("content");
        List<Long> actualIds = new ArrayList<>();
        for (JsonNode node : content) {
            actualIds.add(node.get("id").asLong());
        }
        assertThat(actualIds).containsExactlyElementsOf(expectedIds);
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

    private long createOffer(String title, String description, String tagsJson, long ownerId) throws Exception {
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

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
