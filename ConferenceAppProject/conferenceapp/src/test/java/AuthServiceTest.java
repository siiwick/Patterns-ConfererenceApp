
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import patterns.lia.dao.CredentialsDao;
import patterns.lia.dao.UserDao;
import patterns.lia.db.DatabaseManager;
import patterns.lia.exceptions.DuplicateEmailException;
import patterns.lia.exceptions.ValidationException;
import patterns.lia.model.User;
import patterns.lia.model.enums.Role;
import patterns.lia.service.AuthService;
import patterns.lia.utilities.PasswordHasher;

class AuthServiceTest {

    private DatabaseManager db;
    private AuthService auth;
    private UserDao users;
    private CredentialsDao credentials;

    @BeforeEach
    void setUp() {
        db = TestDb.create();
        auth = new AuthService(db);
        users = new UserDao(db);
        credentials = new CredentialsDao(db);
    }

    private User registerAlice() {
        return auth.register("Alice", "Smith", "alice@x.com", 30, "secret1", "secret1");
    }

    private int count(String sql) throws SQLException {
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    //account creation
    @Test
    void testRegister() {
        User saved = registerAlice();

        assertTrue(saved.getId() > 0);
        assertEquals("Alice Smith", saved.getFullName());
        assertEquals("alice@x.com", saved.getEmail());
        assertEquals(30, saved.getAge());
        assertEquals(Role.PARTICIPANT, saved.getRole());
    }

    @Test
    void testRegisterTrimsFields() {
        User saved = auth.register("  Alice ", " Smith  ", "  alice@x.com ", 30, "secret1", "secret1");

        assertEquals("Alice Smith", saved.getFullName());
        assertEquals("alice@x.com", saved.getEmail());
    }

    @Test
    void testPasswordIsHashed() {
        User saved = registerAlice();
        String stored = credentials.findPasswordHash(saved.getId());

        assertNotEquals("secret1", stored);
        assertTrue(PasswordHasher.verify("secret1", stored));
    }

    @Test
    void testRegisterDuplicateEmail() throws SQLException {
        registerAlice();

        assertThrows(DuplicateEmailException.class, () -> auth.register("Other", "Person", "alice@x.com", 40, "secret2", "secret2"));
        assertEquals(1, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void testRegisterDuplicateUppercaseEmail() {
        registerAlice();

        assertThrows(DuplicateEmailException.class, () -> auth.register("Other", "Person", "ALICE@X.COM", 40, "secret2", "secret2"));
    }

    @Test
    void testRegisterMissingField() {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.register("Alice", "  ", "alice@x.com", 30, "secret1", "secret1"));
        assertEquals("validation.required", e.getMessage());
    }

    @Test
    void testRegisterEmptyPassword() {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.register("Alice", "Smith", "alice@x.com", 30, "", ""));
        assertEquals("validation.required", e.getMessage());
    }

    @Test
    void testRegisterBelowMinAge() throws SQLException {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.register("Kid", "Smith", "kid@x.com", 10, "secret1", "secret1"));

        assertEquals("validation.age.range", e.getMessage());
        assertArrayEquals(new Object[]{16, 120}, e.getArgs());
        assertEquals(0, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void testRegisterAboveMaxAge() {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.register("Old", "Smith", "old@x.com", 121, "secret1", "secret1"));
        assertEquals("validation.age.range", e.getMessage());
    }

    @Test
    void testRegisterNullAge() {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.register("Alice", "Smith", "alice@x.com", null, "secret1", "secret1"));
        assertEquals("validation.age.range", e.getMessage());
    }

    @Test
    void testRegisterInvalidEmail() {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.register("Alice", "Smith", "alice.x.com", 30, "secret1", "secret1"));
        assertEquals("validation.email.invalid", e.getMessage());
    }

    @Test
    void testRegisterShortPassword() {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.register("Alice", "Smith", "alice@x.com", 30, "abc", "abc"));

        assertEquals("validation.password.short", e.getMessage());
        assertArrayEquals(new Object[]{6}, e.getArgs());
    }

    @Test
    void testRegisterPasswordMismatch() throws SQLException {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.register("Alice", "Smith", "alice@x.com", 30, "secret1", "secret2"));

        assertEquals("validation.password.mismatch", e.getMessage());
        assertNull(users.findByEmail("alice@x.com"));
        assertEquals(0, count("SELECT COUNT(*) FROM credentials"));
    }

    //login
    @Test
    void testLogin() {
        User saved = registerAlice();
        User loggedIn = auth.login("alice@x.com", "secret1");

        assertEquals(saved.getId(), loggedIn.getId());
        assertEquals(Role.PARTICIPANT, loggedIn.getRole());
    }

    @Test
    void testLoginUppercaseEmail() {
        User saved = registerAlice();
        assertEquals(saved.getId(), auth.login("ALICE@x.com", "secret1").getId());
    }

    @Test
    void testLoginTrimsEmail() {
        User saved = registerAlice();
        assertEquals(saved.getId(), auth.login("  alice@x.com  ", "secret1").getId());
    }

    @Test
    void testAdminLogin() {
        users.create(new User("Admin", "admin@x.com", 40, Role.ADMIN), PasswordHasher.hash("adminpw"));

        User admin = auth.login("admin@x.com", "adminpw");
        assertTrue(admin.isAdmin());
    }

    @Test
    void testLoginWrongPassword() {
        registerAlice();

        ValidationException e = assertThrows(ValidationException.class, () -> auth.login("alice@x.com", "wrong1"));
        assertEquals("validation.login.invalid", e.getMessage());
    }

    @Test
    void testLoginPasswordIsCaseSensitive() {
        registerAlice();

        assertThrows(ValidationException.class, () -> auth.login("alice@x.com", "SECRET1"));
    }

    @Test
    void testLoginUnkownEmail() {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.login("nobody@x.com", "secret1"));
        assertEquals("validation.login.invalid", e.getMessage());
    }

    @Test
    void testLoginEmptyFields() {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.login("", ""));
        assertEquals("validation.login.empty", e.getMessage());
    }

    @Test
    void testLoginNullPassword() {
        ValidationException e = assertThrows(ValidationException.class, () -> auth.login("alice@x.com", null));
        assertEquals("validation.login.empty", e.getMessage());
    }
}
