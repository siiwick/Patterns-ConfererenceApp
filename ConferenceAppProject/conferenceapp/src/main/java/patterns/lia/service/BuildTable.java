package patterns.lia.service;

import java.util.List;
import java.util.ResourceBundle;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import patterns.lia.model.Conference;
/**
 * General tool to populate a table with conference objects, as this process is repeted on multiple pages with different data in different tables
 */
public class BuildTable {
    public static void buildTable(List<Conference> conferences,TableView<Conference> table,ResourceBundle resources){
            ObservableList<Conference> tableItems=FXCollections.observableArrayList(conferences);
            table.setItems(tableItems);
            TableColumn<Conference,Integer> idColumn=new TableColumn<>(resources.getString("column.id"));
            idColumn.setMinWidth(50);
            idColumn.setCellValueFactory(new PropertyValueFactory<>("conferenceId"));
            TableColumn<Conference,String> titleColumn=new TableColumn<>(resources.getString("column.title"));
            titleColumn.setMinWidth(200);
            titleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
            TableColumn<Conference,String> venueColumn=new TableColumn<>(resources.getString("column.venue"));
            venueColumn.setMinWidth(200);
            venueColumn.setCellValueFactory(new PropertyValueFactory<>("venue"));
            TableColumn<Conference,Integer> capacityColumn=new TableColumn<>(resources.getString("column.capacity"));
            capacityColumn.setMinWidth(200);
            capacityColumn.setCellValueFactory(new PropertyValueFactory<>("capacity"));
            TableColumn<Conference,String> startColumn=new TableColumn<>(resources.getString("column.start"));
            startColumn.setMinWidth(200);
            startColumn.setCellValueFactory(new PropertyValueFactory<>("startProperty"));
            TableColumn<Conference,String> endColumn=new TableColumn<>(resources.getString("column.end"));
            endColumn.setMinWidth(200);
            endColumn.setCellValueFactory(new PropertyValueFactory<>("endProperty"));
            table.getColumns().addAll(idColumn,titleColumn,venueColumn,capacityColumn,startColumn,endColumn);
    }
}
