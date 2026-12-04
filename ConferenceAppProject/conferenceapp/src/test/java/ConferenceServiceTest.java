import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import patterns.lia.dao.UserDao;
import patterns.lia.db.DatabaseInitializer;
import patterns.lia.db.DatabaseManager;
import patterns.lia.model.Conference;
import patterns.lia.model.User;
import patterns.lia.model.enums.Role;
import patterns.lia.service.AuthService;
import patterns.lia.service.ConferenceService;
import patterns.lia.service.UserService;

public class ConferenceServiceTest {
    ConferenceService service;
    UserDao userDao;
    AuthService auth;
    private User registerAlice() {
        return auth.register("Alice", "Smith", "alice@x.com", 30, "secret1", "secret1");
    }
    @BeforeEach
    void setup() {
        DatabaseManager dbm = TestDb.create();
        DatabaseInitializer.reset(dbm);
        service=new ConferenceService(dbm);
        auth = new AuthService(dbm);
        userDao=new UserDao(dbm);
    }
    @Test 
    void deleteConferencePass(){
        Conference conf=new Conference(0,"Conference", 12,LocalDateTime.now().plusWeeks(1), LocalDateTime.now().plusWeeks(1).plusDays(3),"Conference Hall");
        service.addConference(conf);
        assertTrue(service.deleteConference(conf));
    }
    @Test 
    void deleteConferenceFail(){
        Conference conf=new Conference(1,"Conference", 12,LocalDateTime.now().plusWeeks(1), LocalDateTime.now().plusWeeks(1).plusDays(3),"Conference Hall");
        service.addConference(conf);
        registerAlice();
        User user=userDao.findById(1);
        service.register(conf, user);
        assertFalse(service.deleteConference(conf));
    }
    @Test 
    void registerFail(){
        Conference conf=new Conference(1,"Conference", 12,LocalDateTime.now().plusWeeks(1), LocalDateTime.now().plusWeeks(1).plusDays(3),"Conference Hall");
        Conference conf2=new Conference(2,"Conference2", 12,LocalDateTime.now().plusWeeks(1).plusDays(1), LocalDateTime.now().plusWeeks(1).plusDays(2),"Conference Hall2");
        service.addConference(conf);
        service.addConference(conf2);
        registerAlice();
        User user=userDao.findById(1);
        service.register(conf, user);
        assertFalse(service.register(conf2, user));
    }
    @Test 
    void removeParticipantPass(){
        Conference conf=new Conference(1,"Conference", 12,LocalDateTime.now().plusWeeks(1), LocalDateTime.now().plusWeeks(1).plusDays(3),"Conference Hall");
        service.addConference(conf);
        registerAlice();
        User user=userDao.findById(1);
        service.register(conf, user);
        assertTrue(service.removeParticipant(conf,user));
    }
    @Test 
    void removeParticipantFail(){
        Conference conf=new Conference(1,"Conference", 12,LocalDateTime.now().plusWeeks(1), LocalDateTime.now().plusWeeks(1).plusDays(3),"Conference Hall");
        service.addConference(conf);
        registerAlice();
        User user=userDao.findById(1);
        assertFalse(service.removeParticipant(conf,user));
    }
}
