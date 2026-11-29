package patterns.lia.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

import patterns.lia.dao.UserDao;
import patterns.lia.exceptions.DataAccessException;
import patterns.lia.model.User;
import patterns.lia.model.enums.Role;
import patterns.lia.utilities.PasswordHasher;

/**
 * Creates the database.
 */
public final class DatabaseInitializer {

    private static final Logger LOG = Logger.getLogger(DatabaseInitializer.class.getName());

    private DatabaseInitializer() {
    }

    //predefined administrator account
    public static final String ADMIN_NAME = "Liam Smith";
    public static final String ADMIN_EMAIL = "liamsmith@conference.com";
    public static final int ADMIN_AGE = 56;
    public static final String ADMIN_PASSWORD = "1234";

    //every demo participant logs in with this password
    public static final String DEMO_PASSWORD = "1234";

    //Creates the database only if the schema does not exist yet, and fills a new one with demo data.
    public static void initializeIfMissing(DatabaseManager db) {
        if (!tableExists(db, "users")) {
            reset(db);
            seedDemoData(db);
        }
        ensureDefaultAdmin(db);
    }

    //demo participants, conferences and registrations
    public static void seedDemoData(DatabaseManager db) {
        UserDao users = new UserDao(db);
        long john = users.create(new User("John Doe", "johndoe@gmail.com", 22, Role.PARTICIPANT), PasswordHasher.hash(DEMO_PASSWORD)).getId();
        long jane = users.create(new User("Jane Doe", "jane@gmail.com", 34, Role.PARTICIPANT), PasswordHasher.hash(DEMO_PASSWORD)).getId();
        long mike = users.create(new User("Mike Tremblay", "miketremblay@icloud.com", 40, Role.PARTICIPANT), PasswordHasher.hash(DEMO_PASSWORD)).getId();
        long sara = users.create(new User("Sara Jackson", "sarajackson@gmail.com", 19, Role.PARTICIPANT), PasswordHasher.hash(DEMO_PASSWORD)).getId();

        try (Connection connection = db.getConnection()) {
            long generic = insertConference(connection, "Generic Conference", 1000, "2026-11-11T10:20:30", "2026-11-13T17:20:30", "Conference Venue");
            long tiny = insertConference(connection, "Tiny Conference", 2, "2027-01-08T08:20:30", "2027-01-10T17:00:00", "Tiny Conference Venue");

            insertConference(connection, "Empty Conference", 50, "2027-03-15T09:00:00", "2027-03-15T17:00:00", null);

            insertRegistration(connection, john, generic, null);
            insertRegistration(connection, mike, generic, null);
            insertRegistration(connection, john, tiny, null);
            insertRegistration(connection, sara, tiny, null);

            insertRegistration(connection, jane, tiny, 1);
            insertRegistration(connection, mike, tiny, 2);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Failed to add demo data", e);
            throw new DataAccessException(e);
        }
        LOG.info("Added demo data");
    }

    private static long insertConference(Connection connection, String title, int capacity, String start, String end, String venue) throws SQLException {
        String sql = "INSERT INTO conferences (title, capacity, start_datetime, end_datetime, venue) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setInt(2, capacity);
            ps.setString(3, start);
            ps.setString(4, end);
            ps.setString(5, venue);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private static void insertRegistration(Connection connection, long userId, long conferenceId, Integer waitlistPosition) throws SQLException {
        String sql = "INSERT INTO registrations (user_id, conference_id, status, waitlist_position) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, conferenceId);
            ps.setString(3, waitlistPosition == null ? "CONFIRMED" : "WAITLISTED");
            if (waitlistPosition == null) {
                ps.setNull(4, java.sql.Types.INTEGER);
            } else {
                ps.setInt(4, waitlistPosition);
            }
            ps.executeUpdate();
        }
    }

    //adds the predefined administrator if that account is not in the database yet
    public static void ensureDefaultAdmin(DatabaseManager db) {
        UserDao users = new UserDao(db);
        if (users.findByEmail(ADMIN_EMAIL) == null) {
            User admin = new User(ADMIN_NAME, ADMIN_EMAIL, ADMIN_AGE, Role.ADMIN);
            users.create(admin, PasswordHasher.hash(ADMIN_PASSWORD));
            LOG.info("Created the default administrator account");
        }
    }

    static boolean tableExists(DatabaseManager db, String table) {
        String sql = "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?";
        try (Connection connection = db.getConnection(); PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Failed to inspect the database", e);
            throw new DataAccessException(e);
        }
    }

    public static void reset(DatabaseManager db) {

        try (Connection connection = db.getConnection(); Statement statement = connection.createStatement()) {

            //enable foreign keys
            statement.execute("PRAGMA foreign_keys = ON");

            //drop existing triggers
            statement.execute("DROP TRIGGER IF EXISTS trg_registration_capacity_insert");
            statement.execute("DROP TRIGGER IF EXISTS trg_registration_capacity_update");
            statement.execute("DROP TRIGGER IF EXISTS trg_capacity_reduction");

            //drop existing tables
            statement.execute("DROP TABLE IF EXISTS registrations");
            statement.execute("DROP TABLE IF EXISTS credentials");
            statement.execute("DROP TABLE IF EXISTS conferences");
            statement.execute("DROP TABLE IF EXISTS users");

            //create users
            statement.execute("""
                CREATE TABLE users (
                    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    full_name TEXT NOT NULL CHECK (length(trim(full_name)) > 0),
                    email TEXT NOT NULL COLLATE NOCASE UNIQUE,
                    age INTEGER NOT NULL CHECK (age BETWEEN 16 AND 120),
                    role TEXT NOT NULL DEFAULT 'PARTICIPANT' CHECK (role IN ('ADMIN', 'PARTICIPANT')),
                    created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now'))
                )
                """);

            //create credentials
            statement.execute("""
                CREATE TABLE credentials (
                    user_id INTEGER PRIMARY KEY,
                    password_hash TEXT NOT NULL,
                    updated_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now')),
                    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
                )
                """);

            //create conferences
            statement.execute("""
                CREATE TABLE conferences (
                    conference_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL CHECK (length(trim(title)) > 0),
                    capacity INTEGER NOT NULL CHECK (capacity > 0),
                    start_datetime TEXT NOT NULL,
                    end_datetime TEXT NOT NULL,
                    venue TEXT,
                    created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now')),
                    CHECK (datetime(start_datetime) IS NOT NULL AND datetime(end_datetime) IS NOT NULL AND datetime(end_datetime) > datetime(start_datetime))
                )
                """);

            //create registrations
            statement.execute("""
                CREATE TABLE registrations (
                    registration_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    conference_id INTEGER NOT NULL,
                    status TEXT NOT NULL CHECK (status IN ('CONFIRMED', 'WAITLISTED')),
                    waitlist_position INTEGER,
                    registered_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now')),
                    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE RESTRICT,
                    FOREIGN KEY (conference_id) REFERENCES conferences(conference_id) ON DELETE RESTRICT,
                    UNIQUE (user_id, conference_id),
                    UNIQUE (conference_id, waitlist_position),
                    CHECK ((status = 'CONFIRMED' AND waitlist_position IS NULL) OR (status = 'WAITLISTED' AND waitlist_position IS NOT NULL AND waitlist_position > 0))
                )
                """);

            //create indexes
            statement.execute("""
                CREATE INDEX idx_registrations_queue
                ON registrations (conference_id, status, waitlist_position)
                """);

            statement.execute("""
                CREATE INDEX idx_registrations_user
                ON registrations (user_id)
                """);

            //create registration capacity trigger
            statement.execute("""
                CREATE TRIGGER trg_registration_capacity_insert
                BEFORE INSERT ON registrations
                WHEN NEW.status = 'CONFIRMED'
                BEGIN
                    SELECT RAISE(ABORT, 'Conference capacity exceeded')
                    WHERE (
                        SELECT COUNT(*)
                        FROM registrations
                        WHERE conference_id = NEW.conference_id
                        AND status = 'CONFIRMED'
                    ) >= (
                        SELECT capacity
                        FROM conferences
                        WHERE conference_id = NEW.conference_id
                    );
                END
                """);

            //create registration update trigger
            statement.execute("""
                CREATE TRIGGER trg_registration_capacity_update
                BEFORE UPDATE OF status ON registrations
                WHEN NEW.status = 'CONFIRMED'
                    AND OLD.status != 'CONFIRMED'
                BEGIN
                    SELECT RAISE(ABORT, 'Conference capacity exceeded')
                    WHERE (
                        SELECT COUNT(*)
                        FROM registrations
                        WHERE conference_id = NEW.conference_id
                        AND status = 'CONFIRMED'
                    ) >= (
                        SELECT capacity
                        FROM conferences
                        WHERE conference_id = NEW.conference_id
                    );
                END
                """);

            //create capacity reduction trigger
            statement.execute("""
                CREATE TRIGGER trg_capacity_reduction
                BEFORE UPDATE OF capacity ON conferences
                WHEN NEW.capacity < (
                    SELECT COUNT(*)
                    FROM registrations
                    WHERE conference_id = NEW.conference_id
                    AND status = 'CONFIRMED'
                )
                BEGIN
                    SELECT RAISE(ABORT, 'Capacity cannot be lower than the number of confirmed participants');
                END
                """);

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Failed to initialize database", e);
            throw new DataAccessException(e);
        }
    }
}
