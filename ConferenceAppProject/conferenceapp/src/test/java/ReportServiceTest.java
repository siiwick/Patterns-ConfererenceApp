
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import patterns.lia.dao.UserDao;
import patterns.lia.db.DatabaseManager;
import patterns.lia.exceptions.AccessDeniedException;
import patterns.lia.exceptions.ValidationException;
import patterns.lia.model.User;
import patterns.lia.model.enums.ReportInput;
import patterns.lia.model.enums.Role;
import patterns.lia.model.report.ReportOption;
import patterns.lia.model.report.ReportTable;
import patterns.lia.service.ReportService;
import patterns.lia.service.report.ReportStrategy;
import patterns.lia.utilities.LanguageManager;
import patterns.lia.utilities.UserSession;

class ReportServiceTest {

    private DatabaseManager db;
    private ReportService service;

    private User admin, alice, bob;
    private long meeting, awards;

    @BeforeEach
    void setUp() throws SQLException {
        db = TestDb.create();
        service = new ReportService(db);
        UserDao users = new UserDao(db);
        LanguageManager.get().setLocale(LanguageManager.ENGLISH);

        admin = users.create(new User("Admin", "admin@x.com", 40, Role.ADMIN), "h");
        bob = users.create(new User("bob", "bob@x.com", 31, Role.PARTICIPANT), "h");
        alice = users.create(new User("Alice", "alice@x.com", 30, Role.PARTICIPANT), "h");

        meeting = addConference("Meeting", 4, "2027-03-10T09:00:00", "2027-03-10T17:00:00");
        awards = addConference("Awards", 10, "2027-03-12T09:00:00", "2027-03-12T17:00:00");

        addRegistration(alice.getId(), meeting);
    }

    @AfterEach
    void tearDown() {
        UserSession.logout();
        LanguageManager.get().setLocale(LanguageManager.ENGLISH);
    }

    private long addConference(String title, int capacity, String start, String end) throws SQLException {
        String sql = "INSERT INTO conferences (title, capacity, start_datetime, end_datetime) VALUES (?, ?, ?, ?)";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setInt(2, capacity);
            ps.setString(3, start);
            ps.setString(4, end);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private void addRegistration(long userId, long conferenceId) throws SQLException {
        String sql = "INSERT INTO registrations (user_id, conference_id, status) VALUES (?, ?, 'CONFIRMED')";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, conferenceId);
            ps.executeUpdate();
        }
    }

    private ReportStrategy report(String nameKey) {
        return service.getReports().stream()
                .filter(r -> r.getNameKey().equals(nameKey))
                .findFirst()
                .orElseThrow();
    }

    //role-based access
    @Test
    void testAdminGetsAllReports() {
        UserSession.login(admin);
        assertEquals(6, service.getReports().size());
    }

    @Test
    void testReportsLoggedOut() {
        assertThrows(AccessDeniedException.class, () -> service.getReports());
    }

    @Test
    void testReportsAsParticipant() {
        UserSession.login(alice);
        assertThrows(AccessDeniedException.class, () -> service.getReports());
    }

    @Test
    void testOptionsAsParticipant() {
        UserSession.login(alice);
        assertThrows(AccessDeniedException.class, () -> service.getOptions(ReportInput.CONFERENCE));
    }

    @Test
    void testGenerateAsParticipant() {
        UserSession.login(admin);
        ReportStrategy occupancy = report("report.occupancy");

        UserSession.login(alice);
        assertThrows(AccessDeniedException.class, () -> service.generate(occupancy, null));
    }

    @Test
    void testGenerateAfterLogout() {
        UserSession.login(admin);
        ReportStrategy occupancy = report("report.occupancy");

        UserSession.logout();
        assertThrows(AccessDeniedException.class, () -> service.generate(occupancy, null));
    }

    //options
    @Test
    void testParticipantOptionsSorted() {
        UserSession.login(admin);
        List<ReportOption> options = service.getOptions(ReportInput.PARTICIPANT);

        assertEquals(List.of(alice.getId(), bob.getId()), options.stream().map(ReportOption::getId).toList());
        assertEquals("Alice (alice@x.com)", options.get(0).getLabel());
    }

    @Test
    void testParticipantOptionsExcludeAdmin() {
        UserSession.login(admin);
        assertTrue(service.getOptions(ReportInput.PARTICIPANT).stream().noneMatch(o -> o.getId() == admin.getId()));
    }

    @Test
    void testConferenceOptions() {
        UserSession.login(admin);
        List<ReportOption> options = service.getOptions(ReportInput.CONFERENCE);

        assertEquals(List.of(meeting, awards), options.stream().map(ReportOption::getId).toList());
    }

    @Test
    void testNoOptions() {
        UserSession.login(admin);
        assertTrue(service.getOptions(ReportInput.NONE).isEmpty());
    }

    //generating
    @Test
    void testGenerateWithoutSelection() {
        UserSession.login(admin);
        ReportStrategy participants = report("report.conferenceParticipants");

        ValidationException e = assertThrows(ValidationException.class, () -> service.generate(participants, null));
        assertEquals("reports.select.required", e.getMessage());
    }

    @Test
    void testOccupancyReport() {
        UserSession.login(admin);
        ReportTable table = service.generate(report("report.occupancy"), null);

        assertEquals(List.of("Title", "Capacity", "Confirmed", "Occupancy"), table.getColumns());
        assertEquals(List.of("Meeting", "4", "1", "25%"), table.getRows().get(0));
        assertEquals(List.of("Awards", "10", "0", "0%"), table.getRows().get(1));
    }

    @Test
    void testConferenceParticipantsReport() {
        UserSession.login(admin);
        ReportTable table = service.generate(report("report.conferenceParticipants"), meeting);

        assertEquals(1, table.getRows().size());
        assertEquals("Alice", table.getRows().get(0).get(0));
        assertEquals("alice@x.com", table.getRows().get(0).get(1));
    }

    @Test
    void testUnregisteredConferencesReport() {
        UserSession.login(admin);
        ReportTable table = service.generate(report("report.unregisteredConferences"), null);

        assertEquals(1, table.getRows().size());
        assertTrue(table.getRows().get(0).contains("Awards"));
    }

    @Test
    void testReportHeadingsInFrench() {
        UserSession.login(admin);
        LanguageManager.get().setLocale(LanguageManager.FRENCH);

        ReportTable table = service.generate(report("report.occupancy"), null);

        assertEquals("Titre", table.getColumns().get(0));
    }
}
