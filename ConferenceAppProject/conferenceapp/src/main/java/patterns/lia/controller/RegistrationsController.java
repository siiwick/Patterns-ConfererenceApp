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

public class RegistrationsController {
    private ConferenceService service=new ConferenceService(DatabaseManager.getDefault());
    User user = UserSession.requireRole(Role.PARTICIPANT);
    @FXML 
    public TableView<Conference> registrationTable;
    @FXML 
    public Label feedbackLabel;
    @FXML
    private ResourceBundle resources;
    @FXML 
    private void initialize(){
        System.out.println(DatabaseManager.getDefault().getUrl());
        List<Conference> conferences=service.getConferencesRegistered(user);
        if(conferences!=null){
            ObservableList<Conference> tableItems=FXCollections.observableArrayList(conferences);
            registrationTable.setItems(tableItems);
            TableColumn<Conference,Integer> idColumn=new TableColumn<>(resources.getString("column.id"));
            idColumn.setMinWidth(50);
            idColumn.setCellValueFactory(new PropertyValueFactory<>("conferenceId"));
            TableColumn<Conference,String> titleColumn=new TableColumn<>(resources.getString("column.title"));
            titleColumn.setMinWidth(200);
            titleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
            registrationTable.getColumns().addAll(idColumn,titleColumn);
        }
        else feedbackLabel.setText("Error retrieving items from database");
    }
    @FXML 
    public void unregister(){
        Conference chosen=registrationTable.getSelectionModel().getSelectedItem();
        if(chosen!=null){
            if(service.removeParticipant(chosen, user))feedbackLabel.setText(resources.getString("participant.unregister.success"));
            else feedbackLabel.setText(resources.getString("participant.unregister.fail"));
        }
        else feedbackLabel.setText(resources.getString("participant.conferences.empty"));
    }
}
