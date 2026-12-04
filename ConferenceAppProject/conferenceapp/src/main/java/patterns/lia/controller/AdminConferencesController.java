package patterns.lia.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import patterns.lia.App;
import patterns.lia.db.DatabaseManager;
import patterns.lia.model.Conference;
import patterns.lia.model.User;
import patterns.lia.service.BuildTable;
import patterns.lia.service.ConferenceService;

/**
 * Controller that  manages the conferences tab of the admin view
 */
public class AdminConferencesController {
    private ConferenceService service=new ConferenceService(DatabaseManager.getDefault());
    private List<User> participantsListContents;
    private List<User> waitlistContents;
    @FXML
    private ResourceBundle resources;
    @FXML 
    private TableView<Conference> conferencesTable;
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
            BuildTable.buildTable(conferences,conferencesTable,resources);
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
            if(service.removeParticipant(conference,selected)) feedbackLabel.setText(resources.getString("admin.deletePart.success"));
            else feedbackLabel.setText(resources.getString("admin.deletePart.fail"));
        }
    }
    @FXML 
    public void deleteWaitlisted(){
        int index=waitlist.getSelectionModel().getSelectedIndex();
        User selected=waitlistContents.get(index);
        if(selected!=null){
            Conference conference=conferencesTable.getSelectionModel().getSelectedItem();
            if(service.removeParticipant(conference,selected)) feedbackLabel.setText(resources.getString("admin.deletePart.success"));
            else feedbackLabel.setText(resources.getString("admin.deletePart.fail"));
        }
    }
    //the next two methods load a basic conference form as either a way to create a conference or edit an existing one
    @FXML 
    public void addConference(){
        try{
            System.out.println("loading");
            AlterConferenceConroller.setOpenConference(null);
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/admin UI/alterConference.fxml"),resources);
            Scene scene = new Scene(loader.load(), 450, 520);
            Stage stage=new Stage();
            stage.setScene(scene);
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
        }
        catch(IOException e){
            System.out.println(e);
        }
    }
    @FXML 
    public void updateConference(){
        if(conferencesTable.getSelectionModel().getSelectedItem()!=null){
            try{
            AlterConferenceConroller.setOpenConference(conferencesTable.getSelectionModel().getSelectedItem());
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/admin UI/alterConference.fxml"),resources);
            Scene scene = new Scene(loader.load(), 450, 520);
            Stage stage=new Stage();
            stage.setScene(scene);
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
            }
            catch(IOException e){
                e.printStackTrace();
            }
        }
        else feedbackLabel.setText(resources.getString("participant.conferences.empty"));
    }
}
