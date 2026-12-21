package com.colectiva.api.integration;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.DockSynonym;
import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Company;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.models.geo.maps.ViaCategory;
import com.colectiva.api.models.tide.NetworkStation;
import com.colectiva.api.models.tide.Tide;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.geo.foundations.nodes.PointRepository;
import com.colectiva.api.repositories.security.UserRepository;
import com.colectiva.api.repositories.tide.TideRepository;
import com.colectiva.api.services.geo.foundations.nodes.PointService;
import com.colectiva.api.services.geo.foundations.nodes.impl.NetworkLoadRequest;
import com.colectiva.api.services.tide.TideService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.Neo4jContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("integration")
@Testcontainers
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://127.0.0.1:1/unreachable",
        "spring.datasource.username=unused",
        "spring.datasource.password=unused",
        "spring.neo4j.uri=bolt://127.0.0.1:1",
        "spring.neo4j.authentication.username=unused",
        "spring.neo4j.authentication.password=unused",
        "spring.jpa.hibernate.ddl-auto=create",
        "spring.sql.init.mode=never",
        "spring.session.jdbc.initialize-schema=never",
        "BACKUP_DIR=unused-test-directory",
        "DB_USER=unused",
        "DB_PASS=unused",
        "DB_DATABASE=unused"
})
@Import(IsolatedDatabaseIntegrationTest.ContainerDatabaseConfiguration.class)
class IsolatedDatabaseIntegrationTest {
    private static final String NEO4J_PASSWORD = "disposable-test-password";

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("colectiva_test")
            .withUsername("colectiva_test")
            .withPassword("disposable-test-password");

    @Container
    private static final Neo4jContainer<?> NEO4J = new Neo4jContainer<>("neo4j:5-community")
            .withAdminPassword(NEO4J_PASSWORD);

    @MockitoBean
    private TideService tideService;

    @Autowired
    private DataSource dataSource;
    @Autowired
    private PointRepository points;
    @Autowired
    private PointService pointService;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private DockRepository docks;
    @Autowired
    private TideRepository tides;
    @Autowired
    @Qualifier("transactionManager")
    private PlatformTransactionManager postgresTransactions;
    @Autowired
    private UserRepository users;
    @Autowired
    private WebApplicationContext webContext;

    @Test
    void applicationConnectsOnlyToDisposableDatabases() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertEquals(POSTGRES.getJdbcUrl(), connection.getMetaData().getURL());
        }
        assertEquals(1, new JdbcTemplate(dataSource).queryForObject("SELECT 1", Integer.class));
        Point point = new Point();
        point.setLatitude(-34.0);
        point.setLongitude(-58.0);
        Point saved = points.save(point);
        assertTrue(points.findById(saved.getId()).isPresent());
    }

    @Test
    void branchPageSerializesNestedDataAfterTransactionEnds() throws Exception {
        Long branchId = new TransactionTemplate(postgresTransactions).execute(status -> {
            Via via = new Via();
            via.setName("Branch page test");
            entityManager.persist(via);
            Dock dock = dock("Branch page dock", -34.0, via);
            entityManager.persist(dock);
            Company company = new Company();
            company.setName("Branch page company");
            entityManager.persist(company);
            Branch branch = new Branch();
            branch.setName("Branch page");
            branch.setAvailability("L");
            branch.setDepartureTime(LocalTime.of(10, 0));
            branch.setDepartureDock(dock);
            branch.setCompany(company);
            entityManager.persist(branch);
            Route route = new Route();
            route.setName("Branch page route");
            route.setDescription("Description");
            route.setOriginal(true);
            route.setBranch(branch);
            entityManager.persist(route);
            NetworkStation station = new NetworkStation();
            station.setId(90003L);
            station.setName("Branch page station");
            entityManager.persist(station);
            RouteCondition condition = new RouteCondition();
            condition.setRoute(route);
            condition.setStation(station);
            condition.setMinLevel(1.5);
            condition.setMaxLevel(3.0);
            entityManager.persist(condition);
            entityManager.flush();
            return branch.getId();
        });

        MockMvc mvc = MockMvcBuilders.webAppContextSetup(webContext).apply(springSecurity()).build();
        mvc.perform(get("/branches/page").param("page", "0").param("size", "1").param("sort", "id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(branchId))
                .andExpect(jsonPath("$.content[0].routes[0].name").value("Branch page route"))
                .andExpect(jsonPath("$.content[0].routes[0].conditions[0].station.id").value(90003))
                .andExpect(jsonPath("$.content[0].routes[0].conditions[0].station.name").value("Branch page station"))
                .andExpect(jsonPath("$.content[0].routes[0].conditions[0].minLevel").value(1.5));
    }

    @Test
    @Transactional("transactionManager")
    void nearbyDocksQueryFiltersByRiverAndExcludesDeletedDocks() {
        Via via = new Via();
        via.setName("Test River");
        via.setCategory(ViaCategory.RIVER);
        entityManager.persist(via);
        Dock first = dock("Delta first", -34.00, via);
        Dock second = dock("Delta second", -34.02, via);
        Dock deleted = dock("Delta deleted", -34.03, via);
        entityManager.persist(first);
        entityManager.persist(second);
        entityManager.persist(deleted);
        entityManager.flush();
        entityManager.remove(deleted);
        entityManager.flush();
        entityManager.clear();

        var page = docks.findNearby("río delta", -34.001, -58.0, PageRequest.of(0, 1));
        assertEquals(2, page.getTotalElements());
        assertEquals("Delta first", page.getContent().getFirst().getName());
        assertEquals("Delta second", docks.findNearby("río delta", -34.001, -58.0,
                PageRequest.of(1, 1)).getContent().getFirst().getName());
    }

    @Test
    @Transactional("transactionManager")
    void nearbySearchMatchesAccentsAndSynonymsWithCorrectPaginationAndHal() throws Exception {
        Via via = new Via();
        via.setName("Río Capitán");
        via.setCategory(ViaCategory.RIVER);
        entityManager.persist(via);
        Dock first = dock("CAFyS Río Capitán", -34.00, via);
        Dock second = dock("Hospital del Delta", -34.02, via);
        entityManager.persist(first);
        entityManager.persist(second);
        DockSynonym synonym = new DockSynonym();
        synonym.setDock(first);
        synonym.setSynonym("Salíta Capitán");
        entityManager.persist(synonym);
        entityManager.flush();
        entityManager.clear();

        assertEquals(1, docks.findNearby("SALITA capitan", -34.001, -58.0,
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, docks.findNearby("cafys rio capitán", -34.001, -58.0,
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(2, docks.findNearby("rio capitan", -34.001, -58.0,
                PageRequest.of(0, 1)).getTotalElements());
        assertEquals(0, docks.findNearby("inexistente", -34.001, -58.0,
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(2, docks.findNearby(null, -34.001, -58.0,
                PageRequest.of(0, 10)).getTotalElements());

        MockMvc mvc = MockMvcBuilders.webAppContextSetup(webContext).apply(springSecurity()).build();
        mvc.perform(get("/api/docks/search/findNearby").param("q", "salita")
                        .param("lat", "-34.001").param("lng", "-58.0")
                        .accept("application/hal+json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.docks[0].id").value(first.getId()))
                .andExpect(jsonPath("$._embedded.docks[0].synonyms[0].synonym").value("Salíta Capitán"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(get("/api/docks/search/findNearby").param("q", "hospital")
                        .param("lat", "-34.001").param("lng", "-58.0")
                        .accept("application/hal+json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.docks[0].synonyms").isEmpty());
        mvc.perform(get("/api/docks/" + first.getId()).accept("application/hal+json"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.synonyms").doesNotExist());
    }

    @Test
    @Transactional("transactionManager")
    void synonymEndpointsEnforcePermissionsAndDeletePermanently() throws Exception {
        Via via = new Via();
        via.setName("Test");
        entityManager.persist(via);
        Dock dock = dock("Dock", -34.0, via);
        entityManager.persist(dock);
        Dock other = dock("Other", -34.1, via);
        entityManager.persist(other);
        DockSynonym synonym = new DockSynonym();
        synonym.setDock(dock);
        synonym.setSynonym("hospital");
        entityManager.persist(synonym);
        entityManager.flush();

        MockMvc mvc = MockMvcBuilders.webAppContextSetup(webContext).apply(springSecurity()).build();
        var editor = user("editor").authorities(new SimpleGrantedAuthority("Dock.Manage"));
        var otherPermission = user("other").authorities(new SimpleGrantedAuthority("Dock.Delete"));
        String base = "/api/docks/" + dock.getId() + "/synonyms";
        mvc.perform(get(base)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(synonym.getId()));
        mvc.perform(post(base).with(otherPermission).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"synonym\":\"salita\"}")).andExpect(status().isForbidden());
        mvc.perform(delete(base + "/" + synonym.getId()).with(otherPermission)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/docks/" + other.getId() + "/synonyms/" + synonym.getId()).with(editor))
                .andExpect(status().isNotFound());
        mvc.perform(post(base).with(editor).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"synonym\":\"  salita  \"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.synonym").value("salita"));
        mvc.perform(delete(base + "/" + synonym.getId()).with(editor)).andExpect(status().isNoContent());
        entityManager.flush();
        assertEquals(0, new JdbcTemplate(dataSource).queryForObject(
                "SELECT count(*) FROM dock_synonyms WHERE id = ?", Integer.class, synonym.getId()));
    }

    @Test
    @Transactional("transactionManager")
    void tideQueryUsesLatestReadingAndPrefersObservedAtSameTime() {
        NetworkStation station = new NetworkStation();
        station.setId(90001L);
        entityManager.persist(station);
        Timestamp start = Timestamp.valueOf("2026-11-06 08:00:00");
        Timestamp end = Timestamp.valueOf("2026-11-06 11:00:00");
        entityManager.persist(tide("old", station, "2026-11-06 09:00:00", false));
        entityManager.persist(tide("forecast", station, "2026-11-06 10:00:00", true));
        entityManager.persist(tide("observed", station, "2026-11-06 10:00:00", false));
        entityManager.persist(tide("after", station, "2026-11-06 11:00:01", false));
        entityManager.flush();

        assertEquals("observed", tides
                .findFirstByStationIdAndStartBetweenOrderByStartDescForecastAsc(90001L, start, end)
                .orElseThrow().getId());
    }

    @Test
    void postgresRollbackRemovesOnlyTheUncommittedTestData() {
        new TransactionTemplate(postgresTransactions).executeWithoutResult(status -> {
            NetworkStation station = new NetworkStation();
            station.setId(90002L);
            entityManager.persist(station);
            entityManager.flush();
            status.setRollbackOnly();
        });
        assertEquals(0, new JdbcTemplate(dataSource).queryForObject(
                "SELECT count(*) FROM network_station WHERE id = ?", Integer.class, 90002L));
    }

    @Test
    @Transactional("neo4jTransactionManager")
    void serviceableSegmentsAreFilteredByRouteAndOrderedBySequence() {
        Point first = point(-34.0);
        Point second = point(-34.1);
        Point third = point(-34.2);
        points.createServiceable(second.getId(), third.getId(), 1.0, null, "route-a", 2);
        points.createServiceable(first.getId(), second.getId(), 1.0, null, "route-a", 1);
        points.createServiceable(first.getId(), third.getId(), 1.0, null, "route-b", 3);

        var segments = points.findServiceableSegmentsByRoute("route-a");
        assertEquals(List.of(1, 2), segments.stream().map(segment -> segment.sequence()).toList());
        assertEquals(first.getId(), segments.getFirst().originId());
        assertEquals(third.getId(), segments.getLast().targetId());
    }

    @Test
    void failedGraphLoadRollsBackItsPriorDeletion() {
        Point existing = new Point();
        existing.setLatitude(-34.0);
        existing.setLongitude(-58.0);
        existing.setSignature("rollback-test");
        Long existingId = points.save(existing).getId();
        NetworkLoadRequest request = new NetworkLoadRequest("test", "test", "rollback-test",
                "route-rollback", List.of(), List.of(
                new NetworkLoadRequest.EdgeDto(-1L, 123456L, 123457L, "serviceable", null, 1.0, null, null, 1),
                new NetworkLoadRequest.EdgeDto(-2L, 123457L, 123458L, "serviceable", null, 1.0, null, null, 1)));

        assertThrows(IllegalArgumentException.class, () -> pointService.bulkLoad(request));
        assertTrue(points.findById(existingId).isPresent());
    }

    @Test
    @Transactional("transactionManager")
    void signupRequiresUserManageThroughActualSecurityChain() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(webContext).apply(springSecurity()).build();
        String email = "integration-signup@example.test";
        String body = "{\"username\":\"" + email + "\",\"password\":\"test-password\"}";

        mvc.perform(post("/api/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is4xxClientError());
        mvc.perform(post("/api/signup").with(user("other").authorities(new SimpleGrantedAuthority("Role.Manage")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        assertTrue(users.findByEmail(email).isEmpty());

        mvc.perform(post("/api/signup").with(user("admin").authorities(new SimpleGrantedAuthority("User.Manage")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        assertTrue(users.findByEmail(email).isPresent());

        mvc.perform(post("/api/users").with(user("admin").authorities(new SimpleGrantedAuthority("User.Manage")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void invalidJwtIsAnonymousForPublicReadsAndUnauthorizedForProtectedEndpoints() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(webContext).apply(springSecurity()).build();
        mvc.perform(get("/api/next-trips").header("Authorization", "Bearer invalid")
                        .param("origin", "-1").param("destination", "-2")
                        .param("time", "08:00").param("date", "2026-11-06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        mvc.perform(get("/api/users").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
        mvc.perform(post("/api/signup").header("Authorization", "Bearer invalid")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void dataRestWritesRequireTheirPermissionThroughActualSecurityChain() throws Exception {
        Long[] ids = new TransactionTemplate(postgresTransactions).execute(status -> {
            Via via = new Via();
            via.setName("Write guard via");
            entityManager.persist(via);
            Dock dock = dock("Write guard dock", -34.0, via);
            entityManager.persist(dock);
            Company company = new Company();
            company.setName("Write guard company");
            entityManager.persist(company);
            Company deletable = new Company();
            deletable.setName("Write guard deletable");
            entityManager.persist(deletable);
            Branch branch = new Branch();
            branch.setName("Write guard branch");
            branch.setAvailability("L");
            branch.setDepartureTime(LocalTime.of(10, 0));
            branch.setDepartureDock(dock);
            branch.setCompany(company);
            entityManager.persist(branch);
            Route route = new Route();
            route.setName("Write guard route");
            route.setDescription("Description");
            route.setOriginal(true);
            route.setBranch(branch);
            entityManager.persist(route);
            NetworkStation station = new NetworkStation();
            station.setId(90004L);
            station.setName("Write guard station");
            entityManager.persist(station);
            RouteCondition condition = new RouteCondition();
            condition.setRoute(route);
            condition.setStation(station);
            condition.setMinLevel(1.0);
            entityManager.persist(condition);
            entityManager.flush();
            return new Long[]{condition.getId(), deletable.getId()};
        });
        Long conditionId = ids[0];
        Long companyId = ids[1];
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(webContext).apply(springSecurity()).build();
        String patch = "{\"minLevel\":2.0}";

        mvc.perform(patch("/api/routeConditions/" + conditionId).contentType(MediaType.APPLICATION_JSON).content(patch))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/routeConditions/" + conditionId).with(user("viewer").authorities(new SimpleGrantedAuthority("Map.Viewer")))
                        .contentType(MediaType.APPLICATION_JSON).content(patch))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/routeConditions").with(user("viewer").authorities(new SimpleGrantedAuthority("Map.Viewer")))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/routeConditions/" + conditionId).with(user("viewer").authorities(new SimpleGrantedAuthority("Map.Viewer"))))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/routeConditions/" + conditionId).with(user("editor").authorities(new SimpleGrantedAuthority("Route.Manage")))
                        .contentType(MediaType.APPLICATION_JSON).content(patch))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(get("/api/routeConditions/" + conditionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minLevel").value(2.0));

        mvc.perform(delete("/api/companies/" + companyId))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/companies/" + companyId).with(user("manager").authorities(new SimpleGrantedAuthority("Company.Manage"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/companies/" + companyId)).andExpect(status().isOk());
        mvc.perform(delete("/api/companies/" + companyId).with(user("admin").authorities(new SimpleGrantedAuthority("Company.Delete"))))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(get("/api/companies/" + companyId)).andExpect(status().isNotFound());

        mvc.perform(get("/api/roles")).andExpect(status().isNotFound());
    }

    @Test
    void viaSearchIsCaseInsensitiveContainsAndEmptyQueryListsAll() throws Exception {
        new TransactionTemplate(postgresTransactions).executeWithoutResult(status -> {
            Via first = new Via();
            first.setName("Arroyo Search_Test Uno");
            entityManager.persist(first);
            Via second = new Via();
            second.setName("Canal 100% SearchTest");
            entityManager.persist(second);
        });
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(webContext).apply(springSecurity()).build();
        mvc.perform(get("/vias").param("q", "search_test").param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Arroyo Search_Test Uno"));
        mvc.perform(get("/vias").param("q", "100%").param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(get("/vias").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    private Dock dock(String name, double latitude, Via via) {
        Dock dock = new Dock();
        dock.setName(name);
        dock.setLatitude(latitude);
        dock.setLongitude(-58.0);
        dock.setVia(via);
        return dock;
    }

    private Tide tide(String id, NetworkStation station, String time, boolean forecast) {
        Tide tide = new Tide();
        tide.setId(id);
        tide.setStation(station);
        tide.setStart(Timestamp.valueOf(time));
        tide.setForecast(forecast);
        tide.setValue(1.0);
        return tide;
    }

    private Point point(double latitude) {
        Point point = new Point();
        point.setLatitude(latitude);
        point.setLongitude(-58.0);
        return points.save(point);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ContainerDatabaseConfiguration {
        @Bean
        @Primary
        DataSource testDataSource() {
            DriverManagerDataSource dataSource = new DriverManagerDataSource();
            dataSource.setDriverClassName("org.postgresql.Driver");
            dataSource.setUrl(POSTGRES.getJdbcUrl());
            dataSource.setUsername(POSTGRES.getUsername());
            dataSource.setPassword(POSTGRES.getPassword());
            return dataSource;
        }

        @Bean(destroyMethod = "close")
        @Primary
        Driver testNeo4jDriver() {
            return GraphDatabase.driver(NEO4J.getBoltUrl(),
                    AuthTokens.basic("neo4j", NEO4J_PASSWORD));
        }
    }
}
