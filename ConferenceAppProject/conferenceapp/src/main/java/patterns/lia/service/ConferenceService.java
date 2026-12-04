package patterns.lia.service;

import java.util.List;

import patterns.lia.dao.ConferenceDAO;
import patterns.lia.dao.RegistrationDAO;
import patterns.lia.db.DatabaseManager;
import patterns.lia.model.Conference;
import patterns.lia.model.User;

public class ConferenceService {
    private ConferenceDAO confDao;
    private RegistrationDAO regDao;
    public ConferenceService(DatabaseManager db){
        confDao=new ConferenceDAO(db);
        regDao=new RegistrationDAO(db);
    }
    public List<Conference> getConferences(){
        return confDao.getConferences();
    }
    //get participants
    public List<User> getParticipants(Conference conf){
        return regDao.getRegisteredUsers(conf);
    }
    //get waitlist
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
    //delete conference
    public boolean deleteConference(Conference conf){
        if(getParticipants(conf).isEmpty()){
            confDao.delete(conf.getConferenceId());
            return true;
        }
        return false;
    }
    public boolean register(Conference conf,User user){
        boolean present=false;
        for(User participant:getParticipants(conf)) if(participant.getId()==user.getId()) present=true;
        if(!present){
            regDao.register(user, conf);
            return true;
        }
        return false;
    }
    public void updateConference(Conference conf){
        confDao.update(conf);
    }
    public void addConference(Conference conf){
        confDao.insertConference(conf);
    }
    //remove participant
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
