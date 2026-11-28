package patterns.lia.controller;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

public class AdminConferencesController {
    @FXML 
    private TableView conferencesTable;

    @FXML
    private ComboBox sortBox;

    @FXML
    private TableView participantsTable;

    @FXML
    private Label feedbackLabel;

    
    @FXML
    private void initialize() {
        // Hint: initialize() will be called when the associated FXML has been completely loaded.
    }
}
