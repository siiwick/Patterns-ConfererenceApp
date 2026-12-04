package patterns.lia.service;

import java.util.List;

import patterns.lia.dao.ConferenceDAO;
import patterns.lia.dao.RegistrationDAO;
import patterns.lia.db.DatabaseManager;
import patterns.lia.model.Conference;
import patterns.lia.model.User;
/**
 * Wrapper for the Conference and registration DAOs that aggregates the methods for simplicity and enforces rules
 */
public class ConferenceService {
    private ConferenceDAO confDao;
    private RegistrationDAO regDao;
    public ConferenceService(DatabaseManager db){
        confDao=new ConferenceDAO(db);
        regDao=new RegistrationDAO(db);
    }
    //the next eight methods call the corresponding method in the DAO
    public List<Conference> getConferences(){
        return confDao.getConferences();
    }
    public List<User> getParticipants(Conference conf){
        return regDao.getRegisteredUsers(conf);
    }
    public List<User> getWaitlist(Conference conf){
        return regDao.getWaitlist(conf);
    }
    public List<Conference> getConferenecesUnregistered(User user){
        return regDao.getConferencesNotRegistered(user);
    }
    public List<Conference> getConferencesRegistered(User user){
        return regDao.getConferencesRegistered(user);
    }
    public  List<Conference> getConferencesWaitlisted(User user){
        return regDao.getConferencesWaitlisted(user);
    }
    public void updateConference(Conference conf){
        confDao.update(conf);
    }
    public void addConference(Conference conf){
        confDao.insertConference(conf);
    }
    //returns whether delete conference is susccessful, returns false if it does not exist
    public boolean deleteConference(Conference conf){
        if(getParticipants(conf).isEmpty()){
            confDao.delete(conf.getConferenceId());
            return true;
        }
        return false;
    }
    //returns whether registration is successful, returns false if there is a scheduling conflict or the user is already registered
    public boolean register(Conference conf,User user){
        boolean overlap=false;
        boolean present=false;
        for(Conference preexisting:getConferencesRegistered(user)){
            if((preexisting.getStartTime().isBefore(conf.getEndTime())&&preexisting.getStartTime().isAfter(conf.getStartTime()))||(preexisting.getEndTime().isBefore(conf.getEndTime())&&preexisting.getEndTime().isAfter(conf.getStartTime()))||(preexisting.getEndTime().isAfter(conf.getEndTime())&&preexisting.getStartTime().isBefore(conf.getStartTime())))overlap=true;
        }
        for(User participant:getParticipants(conf)) if(participant.getId()==user.getId()) present=true;
        if(!present&&!overlap){
            regDao.register(user, conf);
            return true;
        }
        return false;
    }
    
    //returns whether the removal of a participant from a conference was successful, returns false if they were not registered or waitlisted
    public boolean removeParticipant(Conference conf,User user){
        boolean present=false;
        for(User participant:getParticipants(conf)) if(participant.getId()==user.getId()) present=true;
        for(User participant:getWaitlist(conf)) if(participant.getId()==user.getId()) present=true;
        if(present){
            regDao.unregister(user, conf);
            return true;
        }
        return false;
    }
}
