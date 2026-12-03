package patterns.lia.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import patterns.lia.db.DatabaseManager;
import patterns.lia.model.Conference;
import patterns.lia.model.User;
import patterns.lia.service.ConferenceService;

public class AdminConferencesController {
    private ConferenceService service=new ConferenceService(DatabaseManager.getDefault());
    private List<User> participantsListContents;
    private List<User> waitlistContents;
    @FXML
    private ResourceBundle resources;
    @FXML 
    private TableView<Conference> conferencesTable;
    @FXML
    private ComboBox<String> sortBox;
    @FXML
    private ListView<String> participantsList;
    @FXML
    private ListView<String> waitlist;
    @FXML
    private Label feedbackLabel;
    @FXML
    private void initialize() {
        List<Conference> conferences=service.getConferences();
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
    public void selectConference(){
        Conference selected=conferencesTable.getSelectionModel().getSelectedItem();
        if(selected!=null){
            List<User> participants=service.getParticipants(selected);
            participantsListContents=participants;
            List<String> pNames=new ArrayList<>();
            for(User part:participants)pNames.add(part.getFullName());
            ObservableList<String> participantNames=FXCollections.observableList(pNames);
            participantsList.setItems(participantNames);
            List<User> waitlisted=service.getWaitlist(selected);
            waitlistContents=waitlisted;
            List<String> wNames=new ArrayList<>();
            for(User part:waitlisted)wNames.add(part.getFullName());
            ObservableList<String> waitlistNames=FXCollections.observableList(wNames);
            waitlist.setItems(waitlistNames);
        }
    }
    @FXML 
    public void deleteConference(){
        Conference selected=conferencesTable.getSelectionModel().getSelectedItem();
        if(selected!=null){
            if(service.deleteConference(selected)) feedbackLabel.setText(resources.getString("admin.deleteconf.success"));
            else feedbackLabel.setText(resources.getString("admin.deleteconf.fail"));
        }
    }
    @FXML 
    public void deleteRegistered(){
        int index=participantsList.getSelectionModel().getSelectedIndex();
        User selected=participantsListContents.get(index);
        if(selected!=null){
            Conference conference=conferencesTable.getSelectionModel().getSelectedItem();
            if(service.removeParticipant(conference,selected)) feedbackLabel.setText(resources.getString("admin.deleteconf.success"));
            else feedbackLabel.setText(resources.getString("admin.deleteconf.fail"));
        }
    }
    @FXML 
    public void deleteWaitlisted(){
        int index=waitlist.getSelectionModel().getSelectedIndex();
        User selected=waitlistContents.get(index);
        if(selected!=null){
            Conference conference=conferencesTable.getSelectionModel().getSelectedItem();
            if(service.removeParticipant(conference,selected)) feedbackLabel.setText(resources.getString("admin.deleteconf.success"));
            else feedbackLabel.setText(resources.getString("admin.deleteconf.fail"));
        }
    }
}
