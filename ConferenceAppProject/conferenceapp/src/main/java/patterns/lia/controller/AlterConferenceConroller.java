package patterns.lia.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ResourceBundle;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import patterns.lia.db.DatabaseManager;
import patterns.lia.model.Conference;
import patterns.lia.service.ConferenceService;

public class AlterConferenceConroller {
    @FXML 
    private Label titleLabel;

    @FXML
    private TextField titleField;

    @FXML
    private TextField capacityField;

    @FXML
    private TextField venueField;

    @FXML
    private TextField startField;

    @FXML
    private TextField endField;

    @FXML
    private Button confirmButton;

    @FXML
    private Label feedback;
    @FXML
    private ResourceBundle resources;
    ConferenceService service=new ConferenceService(DatabaseManager.getDefault());

    static private Conference openConference;
    public static void setOpenConference(Conference conference){
        openConference=conference;
    }
    @FXML
    private void initialize() {
        if(openConference==null){
            titleLabel.setText(resources.getString("admin.alter.addTitle"));
            confirmButton.setText(resources.getString("admin.alter.add"));
        }
        else{
            titleLabel.setText(resources.getString("admin.alter.updateTitle"));
            confirmButton.setText(resources.getString("admin.alter.update"));
            titleField.setText(openConference.getTitle());
            capacityField.setText(""+openConference.getCapacity());
            venueField.setText(openConference.getVenue());
            startField.setText(openConference.getStartTime().toString());
            endField.setText(openConference.getEndTime().toString());
        }
    }
    @FXML 
    public void confirm(){
        int id=openConference==null? -1:openConference.getConferenceId();
        try{
            Conference conf=new Conference(id,titleField.getText(),Integer.parseInt(capacityField.getText()),LocalDateTime.parse(startField.getText()),LocalDateTime.parse(endField.getText()),venueField.getText());
            if(openConference==null) service.addConference(conf);
            else service.updateConference(conf);

        }catch(NumberFormatException e){
            feedback.setText(resources.getString("error.capacityInteger"));
        }catch(DateTimeParseException e){
            feedback.setText(resources.getString("error.dateTimeFormat"));
        }
    }
}
