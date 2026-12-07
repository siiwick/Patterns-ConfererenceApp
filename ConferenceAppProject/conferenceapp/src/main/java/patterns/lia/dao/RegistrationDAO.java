package patterns.lia.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import patterns.lia.db.DatabaseManager;
import patterns.lia.model.Conference;
import patterns.lia.model.Registration;
import patterns.lia.model.User;
import patterns.lia.model.enums.RegistrationStatus;
import patterns.lia.model.enums.Role;
import patterns.lia.utilities.DateTimeUtil;
/**
 * Class to access registration information from the database, including user and conference information
 */
public class RegistrationDAO {
    private final DatabaseManager dbm;
    public RegistrationDAO(DatabaseManager dbm){
        this.dbm=dbm;
    }
    //returns a list of all registrations
    public List<Registration> getRegistrations(){
        String selectAll = "Select * From registrations";
        try (Connection connection = dbm.getConnection(); Statement statement = connection.createStatement()) {
            ResultSet results = statement.executeQuery(selectAll);
            List<Registration> registrations = new ArrayList<>();
            while (results.next()) {
                registrations.add(new Registration(results.getInt("registration_id"), results.getInt("conference_id"),results.getInt("user_id"),RegistrationStatus.valueOf(results.getString("status")),results.getInt("waitlist_position")));
            }
            return registrations;
        } catch (SQLException e) {
            DBLogger.log("Failed to get all registrations: " + e);
            return null;
        }
    }
    //registers a user for a conference
    public void register(User user,Conference conference){
        String insertConf = "INSERT INTO registrations(user_id,conference_id,status,waitlist_position) VALUES(?,?,?,?)";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(insertConf)) {
            statement.setLong(1,user.getId());
            statement.setLong(2,conference.getConferenceId());
            if(registrationFull(conference)){
                statement.setString(3,"WAITLISTED");
                statement.setInt(4,countRegistrations(conference));
            }
            else{
                System.out.println("fine");
                statement.setString(3,"CONFIRMED");
                statement.setNull(4,Types.INTEGER);
            }
            statement.executeUpdate();
        } catch (SQLException e) {
            DBLogger.log("Failed to insert registration: " + e);
        }
    }
    //unregisters a user from a conference
    public void unregister(User user,Conference conf) {
        String delete = "DELETE FROM registrations WHERE user_id=? AND conference_id=?";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(delete)) {
            statement.setLong(1, user.getId());
            statement.setLong(2, conf.getConferenceId());
            statement.executeUpdate();
        } catch (SQLException e) {
            DBLogger.log("Failed to delete registration: " + e);
        }
        List<User> waitlist=getWaitlist(conf);
        if(waitlist.size()>0){
            unregister(waitlist.get(0), conf);
            register(waitlist.get(0), conf);
        }
    }
    //returns a registration from the database by id
    public Registration getRegistrationById(long id){
        String selectConf = "SELECT * FROM registrations WHERE registration_id=?;";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(selectConf)) {
            statement.setLong(1, id);
            ResultSet results=statement.executeQuery();
            Registration registration;
            if(results.next()) {
                registration=new Registration(results.getInt("registration_id"), results.getInt("conference_id"),results.getInt("user_id"),RegistrationStatus.valueOf(results.getString("status")),results.getInt("waitlist_position"));
                return registration;
            }
            else return null;
        }catch(SQLException e){
            DBLogger.log("Failed to get registration by ID: "+e);
            return null;
        }
    }
    //returns a list of all users registered for a conference
    public List<User> getRegisteredUsers(Conference conference){
        String getRegistered="""
                                SELECT * FROM users
                                WHERE user_id IN (
                                        SELECT user_id FROM registrations WHERE conference_id=? AND status='CONFIRMED')""";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(getRegistered)) {
            List<User> registeredUsers=new ArrayList<>();
            statement.setInt(1,conference.getConferenceId());
            ResultSet results=statement.executeQuery();
            while(results.next()){
                registeredUsers.add(new User(results.getLong("user_id"),results.getString("full_name"),results.getString("email"),results.getInt("age"), Role.valueOf(results.getString("role")), DateTimeUtil.parse(results.getString("created_at"))));
            }
            return registeredUsers;
        }catch (SQLException e) {
            DBLogger.log("Failed to get registered users: " + e);
            return null;
        }
    }
    //returns a list of all users waitlisted for a conference
    public List<User> getWaitlist(Conference conference){
        String getRegistered="""
                                SELECT * FROM users
                                WHERE user_id IN (
                                        SELECT user_id FROM registrations WHERE conference_id=? AND status='WAITLISTED')""";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(getRegistered)) {
            List<User> registeredUsers=new ArrayList<>();
            statement.setInt(1,conference.getConferenceId());
            ResultSet results=statement.executeQuery();
            while(results.next()){
                registeredUsers.add(new User(results.getLong("user_id"),results.getString("full_name"),results.getString("email"),results.getInt("age"), Role.valueOf(results.getString("role")), DateTimeUtil.parse(results.getString("created_at"))));
            }
            return registeredUsers;
        }catch (SQLException e) {
            DBLogger.log("Failed to get registered users: " + e);
            return null;
        }
    }
    //returns a list of all conferences registered for by a user
    public List<Conference> getConferencesRegistered(User user){
        String getRegistered="""
                                SELECT * FROM conferences
                                WHERE conference_id IN (
                                        SELECT conference_id FROM registrations WHERE user_id=? AND status='CONFIRMED')""";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(getRegistered)) {
            List<Conference> conferencesRegistered=new ArrayList<>();
            statement.setLong(1,user.getId());
            ResultSet results=statement.executeQuery();
            while(results.next()){
                conferencesRegistered.add(new Conference(results.getInt("conference_id"),results.getString("title"),results.getInt("capacity"),DateTimeUtil.parse(results.getString("start_datetime")),DateTimeUtil.parse(results.getString("end_datetime")),results.getString("venue")));
            }
            return conferencesRegistered;
        }catch (SQLException e) {
            DBLogger.log("Failed to get registered users: " + e);
            return null;
        }
    }
    //returns a list of all conferences a user has been waitlisted for
    public List<Conference> getConferencesWaitlisted(User user){
        String getWaitlisted="""
                                SELECT c.*, r.waitlist_position
                                FROM conferences c
                                JOIN registrations r ON r.conference_id = c.conference_id
                                WHERE r.user_id=? AND r.status='WAITLISTED'
                                ORDER BY r.waitlist_position""";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(getWaitlisted)) {
            List<Conference> conferencesRegistered=new ArrayList<>();
            statement.setLong(1,user.getId());
            ResultSet results=statement.executeQuery();
            while(results.next()){
                Conference conference = new Conference(results.getInt("conference_id"),results.getString("title"),results.getInt("capacity"),DateTimeUtil.parse(results.getString("start_datetime")),DateTimeUtil.parse(results.getString("end_datetime")),results.getString("venue"));
                conference.setWaitlistPosition(results.getInt("waitlist_position"));
                conferencesRegistered.add(conference);
            }
            return conferencesRegistered;
        }catch (SQLException e) {
            DBLogger.log("Failed to get registered users: " + e);
            return null;
        }
    }
    //returns a list of all conferences a user has not registered for
    public List<Conference> getConferencesNotRegistered(User user){
        String getUnRegistered="""
                                SELECT * FROM conferences
                                WHERE conference_id NOT IN (
                                        SELECT conference_id FROM registrations WHERE user_id=?)""";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(getUnRegistered)) {
            List<Conference> conferencesRegistered=new ArrayList<>();
            statement.setLong(1,user.getId());
            ResultSet results=statement.executeQuery();
            while(results.next()){
                conferencesRegistered.add(new Conference(results.getInt("conference_id"),results.getString("title"),results.getInt("capacity"),DateTimeUtil.parse(results.getString("start_datetime")),DateTimeUtil.parse(results.getString("end_datetime")),results.getString("venue")));
            }
            return conferencesRegistered;
        }catch (SQLException e) {
            DBLogger.log("Failed to get registered users: " + e);
            return null;
        }
    }
    //updates a registration
    public void update(Registration registration){
        String delete = "UPDATE registrations SET waitlist_position=?,status=? WHERE registration_id=?";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(delete)) {
            if(registration.getRegistrationStatus()==RegistrationStatus.CONFIRMED) statement.setNull(1,Types.INTEGER);
            else statement.setInt(1,registration.getWaitlistPosition());
            statement.setString(2,registration.getRegistrationStatus().name());
            statement.setLong(3,registration.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            DBLogger.log("Failed to update registration: " + e);
        }
    }
    //deletes a registration
    public void delete(int id) {
        String delete = "DELETE FROM registrations WHERE registration_id=?";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(delete)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            DBLogger.log("Failed to delete registration: " + e);
        }
    }
    //returns wether the registration is full for a conference
    private boolean registrationFull(Conference conference){
        String selectCapacity = "SELECT capacity FROM conferences WHERE conference_id=?;";
        String selectAttendance="SELECT COUNT(*) FROM registrations WHERE conference_id=? AND status='CONFIRMED'";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(selectCapacity);PreparedStatement attendenceStatement=connection.prepareStatement(selectAttendance);){
            statement.setInt(1,conference.getConferenceId());
            ResultSet results=statement.executeQuery();
            if(results.next()) {
                int capacity=results.getInt("capacity");
                attendenceStatement.setInt(1,conference.getConferenceId());
                ResultSet count=attendenceStatement.executeQuery();
                int attendence=count.getInt(1);
                if(attendence<capacity) return false;
                return true;
            }
            else return false;
        }catch(SQLException e){
            DBLogger.log("Failed to get conference by ID: "+e);
            return true;
        }
    }
    //returns the number of registrations for a conference
    private int countRegistrations(Conference conference){
        String selectAttendance="SELECT COUNT(*) FROM registrations WHERE conference_id=? AND status='CONFIRMED'";
        try (Connection connection = dbm.getConnection(); PreparedStatement statement = connection.prepareStatement(selectAttendance)){
            statement.setInt(1,conference.getConferenceId());
            ResultSet count=statement.executeQuery();
            return count.getInt(1);
        }catch(SQLException e){
            DBLogger.log("Failed to get conference by ID: "+e);
            return 0;
        }
    }
    private class DBLogger {

        private static final Logger logger = Logger.getLogger(DBLogger.class.getName());

        private static void log(String line) {
            logger.log(Level.SEVERE, line);
        }
    }
}