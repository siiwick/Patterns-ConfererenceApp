package patterns.lia.controller;

import java.util.List;
import java.util.ResourceBundle;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import patterns.lia.db.DatabaseManager;
import patterns.lia.model.Conference;
import patterns.lia.model.User;
import patterns.lia.model.enums.Role;
import patterns.lia.service.BuildTable;
import patterns.lia.service.ConferenceService;
import patterns.lia.utilities.UserSession;

public class WaitlistsController {
    private ConferenceService service=new ConferenceService(DatabaseManager.getDefault());
    @FXML 
    public TableView<Conference> waitlistsTable;
    @FXML 
    public Label feedbackLabel;
    @FXML
    private ResourceBundle resources;
    @FXML 
    private void initialize(){
        User user = UserSession.requireRole(Role.PARTICIPANT);
        List<Conference> conferences=service.getConferencesWaitlisted(user);
        if(conferences!=null){
            BuildTable.buildTable(conferences, waitlistsTable, resources);
        }
        else feedbackLabel.setText("Error retrieving items from database");
    }
}
