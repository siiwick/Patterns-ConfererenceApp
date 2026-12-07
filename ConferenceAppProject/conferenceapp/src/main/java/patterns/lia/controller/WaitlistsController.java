package patterns.lia.controller;

import java.util.List;
import java.util.ResourceBundle;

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
/**
 *Controls the waitlists tab of the participant view
 */
public class WaitlistsController {
    private ConferenceService service=new ConferenceService(DatabaseManager.getDefault());
    User user = UserSession.requireRole(Role.PARTICIPANT);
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
            TableColumn<Conference, Integer> positionColumn = new TableColumn<>(resources.getString("column.position"));
            positionColumn.setMinWidth(100);
            positionColumn.setCellValueFactory(new PropertyValueFactory<>("waitlistPosition"));
            waitlistsTable.getColumns().add(positionColumn);
        }
        else feedbackLabel.setText(resources.getString("error.database"));
    }
    @FXML 
    public void unregister(){
        Conference chosen=waitlistsTable.getSelectionModel().getSelectedItem();
        if(chosen!=null){
            if(service.removeParticipant(chosen, user))feedbackLabel.setText(resources.getString("participant.unregister.success"));
            else feedbackLabel.setText(resources.getString("participant.unregister.fail"));
        }
        else feedbackLabel.setText(resources.getString("participant.conferences.empty"));
    }
}
