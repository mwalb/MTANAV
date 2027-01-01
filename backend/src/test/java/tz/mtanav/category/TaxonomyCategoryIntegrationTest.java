package tz.mtanav.category;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaxonomyCategoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private TaxonomySeeder taxonomySeeder;

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    @Test
    @DisplayName("SEED IDEMPOTENCY: 12 PRODUCT and 17 SERVICE roots seeded once; re-run does not duplicate")
    void testSeedIdempotencyAndCounts() {
        long initialCount = categoryRepository.count();
        assertThat(initialCount).isGreaterThan(200);

        List<Category> productRoots = categoryRepository.findByEntityTypeAndLevelOrderByIdAsc("PRODUCT", 1);
        List<Category> serviceRoots = categoryRepository.findByEntityTypeAndLevelOrderByIdAsc("SERVICE", 1);

        assertThat(productRoots).hasSize(12);
        assertThat(serviceRoots).hasSize(17);

        taxonomySeeder.run();
        assertThat(categoryRepository.count()).isEqualTo(initialCount);
    }

    @Test
    @DisplayName("ROOTS ENDPOINT: returns ONLY level 1 rows for PRODUCT and SERVICE")
    void testRootsEndpoint() throws Exception {
        JsonNode prodRoots = readData(mockMvc.perform(get("/api/categories/roots").param("entityType", "PRODUCT"))
                .andExpect(status().isOk()).andReturn());
        assertThat(prodRoots).hasSize(12);
        prodRoots.forEach(n -> {
            assertThat(n.path("level").asInt()).isEqualTo(1);
            assertThat(n.path("entityType").asText()).isEqualTo("PRODUCT");
        });

        JsonNode svcRoots = readData(mockMvc.perform(get("/api/categories/roots").param("entityType", "SERVICE"))
                .andExpect(status().isOk()).andReturn());
        assertThat(svcRoots).hasSize(17);
        svcRoots.forEach(n -> {
            assertThat(n.path("level").asInt()).isEqualTo(1);
            assertThat(n.path("entityType").asText()).isEqualTo("SERVICE");
        });
    }

    @Test
    @DisplayName("CHILDREN ENDPOINT: lazy loads only direct Level-2 and Level-3 children")
    void testChildrenEndpoint() throws Exception {
        JsonNode prodRoots = readData(mockMvc.perform(get("/api/categories/roots").param("entityType", "PRODUCT"))
                .andExpect(status().isOk()).andReturn());
        long firstRootId = prodRoots.get(0).path("id").asLong();

        JsonNode level2 = readData(mockMvc.perform(get("/api/categories/{parentId}/children", firstRootId))
                .andExpect(status().isOk()).andReturn());
        assertThat(level2.size()).isGreaterThan(0);
        level2.forEach(n -> {
            assertThat(n.path("parentId").asLong()).isEqualTo(firstRootId);
            assertThat(n.path("level").asInt()).isEqualTo(2);
        });

        long firstTypeId = level2.get(0).path("id").asLong();
        JsonNode level3 = readData(mockMvc.perform(get("/api/categories/{parentId}/children", firstTypeId))
                .andExpect(status().isOk()).andReturn());
        assertThat(level3.size()).isGreaterThan(0);
        level3.forEach(n -> {
            assertThat(n.path("parentId").asLong()).isEqualTo(firstTypeId);
            assertThat(n.path("level").asInt()).isEqualTo(3);
        });
    }

    @Test
    @DisplayName("SEARCH ENDPOINT: matches Tanzanian EN/SW terms case-insensitively and caps limit at 15")
    void testSearchEndpointAndLimitCap() throws Exception {
        List<String> tzTerms = List.of(
                "bomba", "mchele", "sembe", "vitenge", "mitumba", "fundi friji",
                "duka la dawa", "wakala", "bodaboda", "kinyozi", "dobi",
                "fukwe", "kanisa", "msikiti", "chuo kikuu", "nida", "tra", "stendi", "soko"
        );

        for (String term : tzTerms) {
            JsonNode results = readData(mockMvc.perform(get("/api/categories/search")
                            .param("q", term)
                            .param("limit", "15"))
                    .andExpect(status().isOk())
                    .andReturn());
            assertThat(results.size())
                    .as("Expected matches for term '%s'", term)
                    .isBetween(1, 15);
        }

        // Case-insensitivity and strict cap at 15 even when limit=50 is requested
        JsonNode capped = readData(mockMvc.perform(get("/api/categories/search")
                        .param("q", "FUNDI")
                        .param("limit", "50"))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(capped.size()).isBetween(1, 15);
    }

    @Test
    @DisplayName("LEGACY ENDPOINTS REMOVED & PAGINATED MAP ENDPOINT AVAILABLE")
    void testOnlyThreeEndpointsAndPaginatedMap() throws Exception {
        // Legacy /api/categories/products and /services must not be exposed
        int prodLegacyStatus = mockMvc.perform(get("/api/categories/products")).andReturn().getResponse().getStatus();
        int svcLegacyStatus = mockMvc.perform(get("/api/categories/services")).andReturn().getResponse().getStatus();
        assertThat(prodLegacyStatus).isGreaterThanOrEqualTo(400);
        assertThat(svcLegacyStatus).isGreaterThanOrEqualTo(400);

        // Paginated map endpoint accepts page, size=20, lat, lng, radiusKm=1
        JsonNode mapData = readData(mockMvc.perform(get("/api/businesses/map")
                        .param("page", "0")
                        .param("size", "20")
                        .param("lat", "-6.8180")
                        .param("lng", "39.2775")
                        .param("radiusKm", "1"))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(mapData.isArray()).isTrue();
        assertThat(mapData.size()).isLessThanOrEqualTo(20);
    }
}
