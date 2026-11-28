package patterns.lia.controller;

import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import patterns.lia.db.DatabaseManager;
import patterns.lia.exceptions.AccessDeniedException;
import patterns.lia.exceptions.DataAccessException;
import patterns.lia.exceptions.DuplicateEmailException;
import patterns.lia.exceptions.ValidationException;
import patterns.lia.model.User;
import patterns.lia.service.UserService;
import patterns.lia.utilities.LanguageManager;
import patterns.lia.utilities.UserSession;

public class ProfileController {

    private static final String SUCCESS_STYLE = "-fx-text-fill: #2e7d32;";
    private static final String ERROR_STYLE = "-fx-text-fill: #c62828;";

    @FXML
    private TextField fullNameField;

    @FXML
    private TextField emailField;

    @FXML
    private Spinner<Integer> ageSpinner;

    @FXML
    private Label profileFeedbackLabel;

    @FXML
    private PasswordField currentPasswordField;

    @FXML
    private PasswordField newPasswordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label passwordFeedbackLabel;

    private final LanguageManager lang = LanguageManager.get();
    private final UserService userService = new UserService(DatabaseManager.getDefault());

    //lets the dashboard update its name label after a save, implemented in the classes that use this fxml
    private Consumer<User> onProfileSaved = user -> {
    };

    @FXML
    private void initialize() {
        User user = UserSession.getCurrentUser();
        if (user == null) {
            return;
        }
        ageSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(UserService.MIN_AGE, UserService.MAX_AGE, user.getAge()));
        fullNameField.setText(user.getFullName());
        emailField.setText(user.getEmail());
    }

    public void setOnProfileSaved(Consumer<User> onProfileSaved) {
        this.onProfileSaved = onProfileSaved;
    }

    //copies unsaved edits from the old screen when the dashboard reloads for a language change
    public void copyFrom(ProfileController other) {
        fullNameField.setText(other.fullNameField.getText());
        emailField.setText(other.emailField.getText());
        ageSpinner.getEditor().setText(other.ageSpinner.getEditor().getText());
        currentPasswordField.setText(other.currentPasswordField.getText());
        newPasswordField.setText(other.newPasswordField.getText());
        confirmPasswordField.setText(other.confirmPasswordField.getText());
    }

    @FXML
    public void saveProfile() {
        try {
            User updated = userService.updateProfile(fullNameField.getText(), emailField.getText(), readAge());
            fullNameField.setText(updated.getFullName());
            emailField.setText(updated.getEmail());
            showFeedback(profileFeedbackLabel, lang.get("profile.saved"), false);
            onProfileSaved.accept(updated);
        } catch (ValidationException e) {
            showFeedback(profileFeedbackLabel, message(e), true);
        } catch (DuplicateEmailException | DataAccessException | AccessDeniedException e) {
            showFeedback(profileFeedbackLabel, lang.get(e.getMessage()), true);
        }
    }

    @FXML
    public void changePassword() {
        try {
            userService.changePassword(currentPasswordField.getText(), newPasswordField.getText(), confirmPasswordField.getText());
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            showFeedback(passwordFeedbackLabel, lang.get("profile.password.changed"), false);
        } catch (ValidationException e) {
            showFeedback(passwordFeedbackLabel, message(e), true);
        } catch (DataAccessException | AccessDeniedException e) {
            showFeedback(passwordFeedbackLabel, lang.get(e.getMessage()), true);
        }
    }

    private Integer readAge() {
        try {
            return Integer.parseInt(ageSpinner.getEditor().getText().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String message(ValidationException e) {
        return e.getArgs().length == 0 ? lang.get(e.getMessage()) : lang.format(e.getMessage(), e.getArgs());
    }

    private void showFeedback(Label label, String text, boolean error) {
        label.setStyle(error ? ERROR_STYLE : SUCCESS_STYLE);
        label.setText(text);
    }
}
