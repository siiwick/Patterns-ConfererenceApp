
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import patterns.lia.dao.UserDao;
import patterns.lia.db.DatabaseManager;
import patterns.lia.exceptions.AccessDeniedException;
import patterns.lia.exceptions.DuplicateEmailException;
import patterns.lia.exceptions.ValidationException;
import patterns.lia.model.User;
import patterns.lia.model.enums.Role;
import patterns.lia.service.AuthService;
import patterns.lia.service.UserService;
import patterns.lia.utilities.UserSession;

class UserServiceTest {

    private AuthService auth;
    private UserService service;
    private UserDao users;
    private User alice;

    @BeforeEach
    void setUp() {
        DatabaseManager db = TestDb.create();
        auth = new AuthService(db);
        service = new UserService(db);
        users = new UserDao(db);

        alice = auth.register("Alice", "Smith", "alice@x.com", 30, "secret1", "secret1");
        UserSession.login(alice);
    }

    @AfterEach
    void tearDown() {
        UserSession.logout();
    }

    //profile update
    @Test
    void testUpdateProfile() {
        User updated = service.updateProfile("Alice Jones", "jones@x.com", 31);

        User reloaded = users.findById(alice.getId());
        assertEquals("Alice Jones", reloaded.getFullName());
        assertEquals("jones@x.com", reloaded.getEmail());
        assertEquals(31, reloaded.getAge());
        assertEquals(updated.getFullName(), reloaded.getFullName());
    }

    @Test
    void testUpdateProfileRefreshesSession() {
        service.updateProfile("Alice Jones", "jones@x.com", 31);

        assertEquals("Alice Jones", UserSession.getCurrentUser().getFullName());
        assertEquals(alice.getId(), UserSession.getCurrentUser().getId());
    }

    @Test
    void testUpdateProfileKeepsRole() {
        User updated = service.updateProfile("Alice Jones", "jones@x.com", 31);
        assertEquals(Role.PARTICIPANT, updated.getRole());
    }

    @Test
    void testUpdateProfileTrimsFields() {
        User updated = service.updateProfile("  Alice Jones ", " jones@x.com  ", 31);

        assertEquals("Alice Jones", updated.getFullName());
        assertEquals("jones@x.com", updated.getEmail());
    }

    @Test
    void testUpdateProfileNewEmailLogin() {
        service.updateProfile("Alice Smith", "jones@x.com", 30);

        assertEquals(alice.getId(), auth.login("jones@x.com", "secret1").getId());
        assertThrows(ValidationException.class, () -> auth.login("alice@x.com", "secret1"));
    }

    @Test
    void testUpdateProfileDuplicateEmail() {
        auth.register("Bob", "Brown", "bob@x.com", 40, "secret2", "secret2");

        assertThrows(DuplicateEmailException.class, () -> service.updateProfile("Alice Smith", "bob@x.com", 30));
        assertEquals("alice@x.com", users.findById(alice.getId()).getEmail());
    }

    @Test
    void testUpdateProfileInvalidAge() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.updateProfile("Alice Smith", "alice@x.com", 5));

        assertEquals("validation.age.range", e.getMessage());
        assertEquals(30, users.findById(alice.getId()).getAge());
    }

    @Test
    void testUpdateProfileBlankName() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.updateProfile("   ", "alice@x.com", 30));
        assertEquals("validation.required", e.getMessage());
    }

    @Test
    void testUpdateProfileInvalidEmail() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.updateProfile("Alice Smith", "not-an-email", 30));
        assertEquals("validation.email.invalid", e.getMessage());
    }

    @Test
    void testUpdateProfileLoggedOut() {
        UserSession.logout();
        assertThrows(AccessDeniedException.class, () -> service.updateProfile("Alice Smith", "alice@x.com", 30));
    }

    //password change
    @Test
    void testChangePassword() {
        service.changePassword("secret1", "newpass1", "newpass1");

        assertDoesNotThrow(() -> auth.login("alice@x.com", "newpass1"));
        assertThrows(ValidationException.class, () -> auth.login("alice@x.com", "secret1"));
    }

    @Test
    void testChangePasswordWrongCurrent() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.changePassword("wrong1", "newpass1", "newpass1"));

        assertEquals("validation.password.current", e.getMessage());
        assertDoesNotThrow(() -> auth.login("alice@x.com", "secret1"));
    }

    @Test
    void testChangePasswordMismatch() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.changePassword("secret1", "newpass1", "newpass2"));
        assertEquals("validation.password.mismatch", e.getMessage());
    }

    @Test
    void testChangePasswordTooShort() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.changePassword("secret1", "abc", "abc"));
        assertEquals("validation.password.short", e.getMessage());
    }

    @Test
    void testChangePasswordEmptyField() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.changePassword("secret1", "", ""));
        assertEquals("validation.required", e.getMessage());
    }

    @Test
    void testChangePasswordLoggedOut() {
        UserSession.logout();
        assertThrows(AccessDeniedException.class, () -> service.changePassword("secret1", "newpass1", "newpass1"));
    }
}
