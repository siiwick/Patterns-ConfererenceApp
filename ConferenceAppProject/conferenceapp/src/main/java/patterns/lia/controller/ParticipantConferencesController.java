package patterns.lia.controller;

import java.util.List;
import java.util.ResourceBundle;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import patterns.lia.db.DatabaseManager;
import patterns.lia.model.Conference;
import patterns.lia.model.User;
import patterns.lia.model.enums.Role;
import patterns.lia.service.BuildTable;
import patterns.lia.service.ConferenceService;
import patterns.lia.utilities.UserSession;
/**
 *Controls the conference tab of the participant view
 */
public class ParticipantConferencesController{
    private ConferenceService service=new ConferenceService(DatabaseManager.getDefault());
    User user = UserSession.requireRole(Role.PARTICIPANT);
    @FXML 
    public TableView<Conference> conferencesTable;
    @FXML 
    public Label feedbackLabel;
    @FXML
    private ResourceBundle resources;
    @FXML 
    private void initialize(){
        List<Conference> conferences=service.getConferenecesUnregistered(user);
        if(conferences!=null){
            BuildTable.buildTable(conferences, conferencesTable, resources);
        }
        else feedbackLabel.setText(resources.getString("error.database"));
    }
    @FXML 
    public void register(){
        Conference chosen=conferencesTable.getSelectionModel().getSelectedItem();
        if(chosen!=null){
            if(service.register(chosen, user))feedbackLabel.setText(resources.getString("participant.conferences.success"));
            else feedbackLabel.setText(resources.getString("participant.conferences.fail"));
        }
        else feedbackLabel.setText(resources.getString("participant.conferences.empty"));
    }
}
