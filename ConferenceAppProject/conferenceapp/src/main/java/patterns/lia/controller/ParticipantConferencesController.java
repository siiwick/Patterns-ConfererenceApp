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
import patterns.lia.service.ConferenceService;
import patterns.lia.utilities.UserSession;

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
            ObservableList<Conference> tableItems=FXCollections.observableArrayList(conferences);
            conferencesTable.setItems(tableItems);
            TableColumn<Conference,Integer> idColumn=new TableColumn<>(resources.getString("column.id"));
            idColumn.setMinWidth(50);
            idColumn.setCellValueFactory(new PropertyValueFactory<>("conferenceId"));
            TableColumn<Conference,String> titleColumn=new TableColumn<>(resources.getString("column.title"));
            titleColumn.setMinWidth(200);
            titleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
            conferencesTable.getColumns().addAll(idColumn,titleColumn);
        }
        else feedbackLabel.setText("");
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
