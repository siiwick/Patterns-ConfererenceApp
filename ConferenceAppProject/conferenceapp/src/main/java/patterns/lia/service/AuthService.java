package patterns.lia.service;

import patterns.lia.dao.CredentialsDao;
import patterns.lia.dao.UserDao;
import patterns.lia.db.DatabaseManager;
import patterns.lia.exceptions.ValidationException;
import patterns.lia.model.User;
import patterns.lia.model.enums.Role;
import patterns.lia.utilities.PasswordHasher;

/**
 * Checks login credentials against the database.
 */
public class AuthService {

    private final UserDao users;
    private final CredentialsDao credentials;

    public AuthService(DatabaseManager db) {
        this(new UserDao(db), new CredentialsDao(db));
    }

    public AuthService(UserDao users, CredentialsDao credentials) {
        this.users = users;
        this.credentials = credentials;
    }

    //returns the user if the email and password match
    //throws ValidationException if a field is empty or the email/password is wrong
    public User login(String email, String password) {
        if (UserService.isBlank(email) || UserService.isEmpty(password)) {
            throw new ValidationException("validation.login.empty");
        }
        User user = users.findByEmail(email.trim());
        if (user == null || !PasswordHasher.verify(password, credentials.findPasswordHash(user.getId()))) {
            throw new ValidationException("validation.login.invalid");
        }
        return user;
    }

    //creates a participant account after checking the same rules as the profile tab
    //throws ValidationException, DuplicateEmailException or DataAccessException
    public User register(String firstName, String lastName, String email, Integer age, String password, String confirmPassword) {
        if (UserService.isBlank(firstName) || UserService.isBlank(lastName) || UserService.isBlank(email) || UserService.isEmpty(password)) {
            throw new ValidationException("validation.required");
        }
        String fullName = firstName.trim() + " " + lastName.trim();
        UserService.validateDetails(fullName, email, age);
        UserService.validateNewPassword(password, confirmPassword);

        User user = new User(fullName, email.trim(), age, Role.PARTICIPANT);
        return users.create(user, PasswordHasher.hash(password));
    }
}
