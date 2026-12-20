package com.bloodlink;
import com.bloodlink.model.*;
import com.bloodlink.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class WorkflowTest {
 @TempDir Path dir;
 BloodLinkService service;
 @BeforeEach void setup(){
  var files=new FileStorageService(new ObjectMapper().registerModule(new JavaTimeModule()),dir.toString());
  service=new BloodLinkService(files,new BCryptPasswordEncoder(4));service.init();
 }
 @Test void donorInitiatedWorkflowAndPersistence(){
  User donor=service.user("donor"),recipient=service.user("recipient"),hospital=service.user("hospital");
  String day=LocalDate.now().plusDays(3).toString();
  var r=service.createRequest(recipient,Map.of("patientRef","Demo case","hospitalId","facility-0","units","1","bloodGroup","O_POS","component","RED_CELLS","date",day,"urgency","URGENT"));
  var o=service.createOffer(donor,Map.of("facilityId","facility-0","date",day));
  service.requestOffer(recipient,o.id,r.id);
  assertThrows(IllegalArgumentException.class,()->service.transition(recipient,o.id,"schedule",Map.of("date",day,"time","10:00")));
  service.transition(donor,o.id,"accept",Map.of());
  service.transition(recipient,o.id,"schedule",Map.of("date",day,"time","10:00"));
  assertThrows(SecurityException.class,()->service.transition(recipient,o.id,"confirm",Map.of()));
  service.transition(hospital,o.id,"confirm",Map.of());
  assertEquals("FULFILLED",r.status);assertEquals(1,r.confirmed);
  var reloaded=new FileStorageService(new ObjectMapper(),dir.toString()).load();
  assertEquals("FULFILLED",reloaded.requests.stream().filter(x->x.id.equals(r.id)).findFirst().orElseThrow().status);
 }
 @Test void recipientInitiatedWorkflow(){
  User donor=service.user("donor"),recipient=service.user("recipient");
  var r=service.createRequest(recipient,Map.of("patientRef","Demo case","hospitalId","facility-0","units","2","bloodGroup","O_POS","component","RED_CELLS","date",LocalDate.now().plusDays(4).toString(),"urgency","ROUTINE"));
  service.respond(donor,r.id);
  var offer=service.data().offers.getFirst();assertEquals("RESPONDED",offer.status);
  service.transition(recipient,offer.id,"accept",Map.of());assertEquals("MATCHED",r.status);assertEquals(0,r.confirmed);
  assertFalse(new DonorMatchingService().find(service.data(),r).isEmpty());
  assertTrue(service.data().notifications.stream().anyMatch(n->recipient.id.equals(n.userId)));
 }
 @Test void registrationAndReference(){
  var u=service.register(Map.of("email","test@example.org","password","Password123","name","Test User","city","Pune","role","DONOR","bloodGroup","A_POS","age","25","dual","true"));
  assertTrue(u.hasRole("DONOR"));assertTrue(u.hasRole("RECIPIENT"));assertNotEquals("Password123",u.passwordHash);
  assertThrows(IllegalArgumentException.class,()->service.register(Map.of("email","test@example.org","password","Password123")));
  assertEquals(Set.of(BloodGroup.O_NEG),new BloodCompatibilityService().reference(BloodGroup.O_NEG));
 }
 @Test void conflictsAndCancellation(){
  User d=service.user("donor"),r=service.user("recipient");String day=LocalDate.now().plusDays(5).toString();
  var req=service.createRequest(r,Map.of("patientRef","Demo","hospitalId","facility-0","units","2","bloodGroup","O_POS","component","RED_CELLS","date",day,"urgency","ROUTINE"));
  var first=service.createOffer(d,Map.of("facilityId","facility-0","date",day));
  service.requestOffer(r,first.id,req.id);service.transition(d,first.id,"accept",Map.of());service.transition(r,first.id,"schedule",Map.of("date",day,"time","10:00"));
  var second=service.createOffer(d,Map.of("facilityId","facility-0","date",day));service.requestOffer(r,second.id,req.id);service.transition(d,second.id,"accept",Map.of());
  assertThrows(IllegalArgumentException.class,()->service.transition(r,second.id,"schedule",Map.of("date",day,"time","10:00")));
 }
}
