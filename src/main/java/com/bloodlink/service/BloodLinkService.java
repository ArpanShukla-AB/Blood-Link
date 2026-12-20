package com.bloodlink.service;
import com.bloodlink.model.*;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.annotation.PostConstruct;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;

@Service
public class BloodLinkService {
 private final FileStorageService files;
 private final PasswordEncoder encoder;
 private Store store;
 public BloodLinkService(FileStorageService files,PasswordEncoder encoder){this.files=files;this.encoder=encoder;}
 @PostConstruct public synchronized void init(){store=files.load(); if(store==null){store=seed();files.save(store);}}
 public static String id(){return UUID.randomUUID().toString();}
 public synchronized User byEmail(String email){return store.users.stream().filter(u->u.email.equalsIgnoreCase(email)).findFirst().orElse(null);}
 public synchronized User user(String id){return store.users.stream().filter(u->u.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("User not found"));}
 public synchronized User current(String email){User u=byEmail(email); if(u==null||u.suspended)throw new SecurityException("Account unavailable");return u;}
 public synchronized <T>T change(String actor,String action,Supplier<T> work){
  try {T result=work.get(); ActivityLog log=new ActivityLog();log.id=id();log.actorId=actor;log.action=action;log.created=Instant.now().toString();store.activity.add(0,log);files.save(store);return result;}
  catch(RuntimeException e){store=files.load();throw e;}
 }
 public synchronized Store data(){return store;}
 public void require(User u,String role){if(u.suspended||!u.hasRole(role))throw new SecurityException("Permission required: "+role);}
 public void notifyUser(String uid,String type,String text){Notification n=new Notification();n.id=id();n.userId=uid;n.type=type;n.text=text;n.created=Instant.now().toString();store.notifications.add(0,n);}
 public BloodRequest request(String id){return store.requests.stream().filter(r->r.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Request not found"));}
 public DonationOffer offer(String id){return store.offers.stream().filter(r->r.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Offer not found"));}
 public Hospital facility(String id){return store.facilities.stream().filter(h->h.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Facility not found"));}
 public static String required(String s,String label){if(s==null||s.isBlank()||s.length()>500)throw new IllegalArgumentException("Invalid "+label);return s.trim();}
 public static String date(String s){LocalDate.parse(required(s,"date"));return s;}
 public synchronized User register(Map<String,String> f){
  String email=required(f.get("email"),"email").toLowerCase(Locale.ROOT);
  if(!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")||byEmail(email)!=null)throw new IllegalArgumentException("Email invalid or already registered");
  String password=required(f.get("password"),"password");if(password.length()<8||password.length()>72)throw new IllegalArgumentException("Password must contain 8–72 characters");
  String role=f.getOrDefault("role","RECIPIENT");if(!Set.of("DONOR","RECIPIENT").contains(role))throw new IllegalArgumentException("Invalid role");
  User u=new User();u.id=id();u.email=email;u.name=required(f.get("name"),"name");u.city=required(f.get("city"),"city");u.passwordHash=encoder.encode(password);u.roles.add(role);
  if("true".equals(f.get("dual"))){u.roles.add("DONOR");u.roles.add("RECIPIENT");}
  if(u.hasRole("DONOR")){u.bloodGroup=BloodGroup.valueOf(required(f.get("bloodGroup"),"blood group"));u.age=Integer.parseInt(f.getOrDefault("age","0"));if(u.age<18||u.age>120)throw new IllegalArgumentException("Enter a valid adult age");}
  return change(u.id,"Account registered",()->{store.users.add(u);return u;});
 }
 public synchronized BloodRequest createRequest(User u,Map<String,String> f){
  if(!u.hasRole("RECIPIENT")&&!u.hasRole("HOSPITAL"))throw new SecurityException("Recipient or hospital required");
  Hospital h=facility(f.get("hospitalId")); int units=Integer.parseInt(required(f.get("units"),"units"));
  if(units<1||units>100)throw new IllegalArgumentException("Units must be 1–100");
  BloodRequest r=new BloodRequest();r.id=id();r.ownerId=u.id;r.patientRef=required(f.get("patientRef"),"reference");r.hospitalId=h.id;r.city=h.city;r.units=units;r.bloodGroup=BloodGroup.valueOf(f.get("bloodGroup"));r.component=BloodComponent.valueOf(f.get("component"));r.date=date(f.get("date"));r.urgency=required(f.get("urgency"),"urgency");
  if(!Set.of("ROUTINE","URGENT","CRITICAL").contains(r.urgency))throw new IllegalArgumentException("Invalid urgency");
  r.description=f.getOrDefault("description","");return change(u.id,"Blood request created",()->{store.requests.add(0,r);return r;});
 }
 public synchronized DonationOffer createOffer(User u,Map<String,String> f){
  require(u,"DONOR");if(!"AVAILABLE".equals(u.availability))throw new IllegalArgumentException("Donor unavailable");
  DonationOffer o=new DonationOffer();o.id=id();o.donorId=u.id;o.facilityId=facility(f.get("facilityId")).id;o.city=u.city;o.date=date(f.get("date"));o.period=f.getOrDefault("period","Morning");o.time=f.getOrDefault("time","10:00");o.notes=f.getOrDefault("notes","");
  return change(u.id,"Donation offer published",()->{store.offers.add(0,o);return o;});
 }
 public synchronized void requestOffer(User u,String offerId,String requestId){
  require(u,"RECIPIENT");DonationOffer o=offer(offerId);BloodRequest r=request(requestId);
  if(!r.ownerId.equals(u.id)||!r.status.equals("OPEN")&&!r.status.equals("MATCHED")&&!r.status.equals("SCHEDULED")&&!r.status.equals("PARTIAL"))throw new SecurityException("Request unavailable");
  if(!o.status.equals("AVAILABLE")||!Objects.equals(user(o.donorId).bloodGroup,r.bloodGroup))throw new IllegalArgumentException("Offer unavailable or group differs");
  change(u.id,"Donation requested",()->{o.status="REQUESTED";o.recipientId=u.id;o.requestId=r.id;notifyUser(o.donorId,"REQUEST","A recipient requested your donation offer.");return null;});
 }
 public synchronized void respond(User u,String requestId){
  require(u,"DONOR");BloodRequest r=request(requestId);
  if(!Set.of("OPEN","MATCHED","SCHEDULED","PARTIAL").contains(r.status)||u.bloodGroup!=r.bloodGroup||!"AVAILABLE".equals(u.availability))throw new IllegalArgumentException("Request unavailable");
  if(store.offers.stream().anyMatch(o->u.id.equals(o.donorId)&&r.id.equals(o.requestId)&&!Set.of("DECLINED","CANCELLED").contains(o.status)))throw new IllegalArgumentException("Already responded");
  DonationOffer o=new DonationOffer();o.id=id();o.donorId=u.id;o.requestId=r.id;o.recipientId=r.ownerId;o.facilityId=r.hospitalId;o.city=u.city;o.date=r.date;o.status="RESPONDED";
  change(u.id,"Donor responded",()->{store.offers.add(0,o);notifyUser(r.ownerId,"OFFER","A donor responded to your request.");return null;});
 }
 public synchronized void transition(User u,String oid,String action,Map<String,String> f){
  DonationOffer o=offer(oid);
  switch(action){
   case "accept" -> {
    boolean allowed=o.status.equals("REQUESTED")&&u.id.equals(o.donorId)||o.status.equals("RESPONDED")&&u.id.equals(o.recipientId);
    if(!allowed)throw new SecurityException("Cannot accept this offer");
    change(u.id,"Offer accepted",()->{o.status="ACCEPTED";BloodRequest r=request(o.requestId);if(r.status.equals("OPEN"))r.status="MATCHED";notifyUser(u.id.equals(o.donorId)?o.recipientId:o.donorId,"OFFER","Donation coordination accepted.");return null;});
   }
   case "decline","cancel" -> {
    if(!u.id.equals(o.donorId)&&!u.id.equals(o.recipientId)&&!u.hasRole("ADMIN"))throw new SecurityException("Access denied");
    if(Set.of("CONFIRMED","CANCELLED","DECLINED").contains(o.status))throw new IllegalArgumentException("Offer is closed");
    change(u.id,"Offer "+action,()->{o.status=action.equals("decline")?"DECLINED":"CANCELLED";store.appointments.stream().filter(a->a.offerId.equals(o.id)&&a.status.equals("SCHEDULED")).forEach(a->a.status="CANCELLED");return null;});
   }
   case "schedule" -> {
    if(!u.hasRole("HOSPITAL")&&!u.id.equals(o.recipientId))throw new SecurityException("Access denied");
    if(!o.status.equals("ACCEPTED"))throw new IllegalArgumentException("Donor and recipient acceptance required");
    String day=date(f.get("date")),time=required(f.get("time"),"time");LocalTime.parse(time);
    if(store.appointments.stream().anyMatch(a->a.donorId.equals(o.donorId)&&a.date.equals(day)&&a.time.equals(time)&&a.status.equals("SCHEDULED")))throw new IllegalArgumentException("Donor appointment conflict");
    Appointment a=new Appointment();a.id=id();a.offerId=o.id;a.donorId=o.donorId;a.facilityId=o.facilityId;a.requestId=o.requestId;a.date=day;a.time=time;
    change(u.id,"Appointment scheduled",()->{store.appointments.add(a);o.status="SCHEDULED";BloodRequest r=request(o.requestId);if(r.status.equals("MATCHED")||r.status.equals("OPEN"))r.status="SCHEDULED";notifyUser(o.donorId,"APPOINTMENT","Appointment scheduled for "+day);return null;});
   }
   case "confirm" -> {
    require(u,"HOSPITAL");if(!Objects.equals(u.facility,o.facilityId))throw new SecurityException("Participating facility required");
    if(!o.status.equals("SCHEDULED"))throw new IllegalArgumentException("Appointment required");
    change(u.id,"Donation confirmed",()->{
     o.status="CONFIRMED";store.appointments.stream().filter(a->a.offerId.equals(o.id)&&a.status.equals("SCHEDULED")).forEach(a->a.status="CONFIRMED");
     DonationRecord d=new DonationRecord();d.id=id();d.donorId=o.donorId;d.facilityId=o.facilityId;d.requestId=o.requestId;d.date=LocalDate.now().toString();d.reference="BL-"+d.id.substring(0,8);store.donations.add(d);
     BloodRequest r=request(o.requestId);r.confirmed++;r.status=r.confirmed>=r.units?"FULFILLED":"PARTIAL";
     user(o.donorId).availability="RECENTLY_DONATED";user(o.donorId).lastDonation=d.date;
     notifyUser(o.donorId,"DONATION","Donation confirmed by facility.");notifyUser(r.ownerId,"REQUEST","Request progress updated.");return null;});
   }
   default -> throw new IllegalArgumentException("Unknown action");
  }
 }
 private Store seed(){
  Store s=new Store();Random random=new Random(42);String[] cities={"Bengaluru","Mumbai","Delhi","Hyderabad","Chennai","Pune","Kanpur","Lucknow","Kolkata"};
  String[] first={"Aarav","Meera","Riya","Kabir","Ananya","Vihaan","Diya","Arjun","Ishaan","Nisha","Aditi","Neel"};
  String[] last={"Sharma","Patel","Rao","Das","Kapoor","Mehta","Reddy","Sen","Iyer","Joshi"};
  BloodGroup[] groups=BloodGroup.values();
  for(int i=0;i<35;i++){Hospital h=new Hospital();h.id="facility-"+i;h.city=cities[i%cities.length];h.type=i<20?"HOSPITAL":"BLOOD_BANK";h.name=h.city+(i<20?" Care Hospital ":" Blood Centre ")+(i+1);h.address="Demo campus, "+h.city;s.facilities.add(h);}
  String[][] accounts={{"admin","Admin@123","Administrator","ADMIN"},{"donor","Donor@123","Aarav Sharma","DONOR"},{"recipient","Recipient@123","Meera Patel","RECIPIENT"},{"hospital","Hospital@123","Care Hospital","HOSPITAL"}};
  for(String[] a:accounts){User u=new User();u.id=a[0];u.email=a[0]+"@bloodlink.demo";u.passwordHash=encoder.encode(a[1]);u.name=a[2];u.roles.add(a[3]);u.city=cities[0];u.bloodGroup=BloodGroup.O_POS;u.facility="facility-0";u.age=28;u.availableDate=LocalDate.now().plusDays(2).toString();s.users.add(u);}
  String donorHash=encoder.encode("Donor@123"),recipientHash=encoder.encode("Recipient@123");
  for(int i=0;i<300;i++){User u=new User();u.id="user-"+i;u.name=first[i%first.length]+" "+last[(i/first.length+i)%last.length];u.email="demo"+i+"@bloodlink.demo";u.roles.add(i<200?"DONOR":"RECIPIENT");u.passwordHash=i<200?donorHash:recipientHash;u.city=cities[i%cities.length];u.state="Demo region";u.age=20+random.nextInt(35);u.bloodGroup=groups[random.nextInt(8)];u.availability=i%7==0?"TEMPORARILY_UNAVAILABLE":"AVAILABLE";u.facility="facility-"+(i%35);u.availableDate=LocalDate.now().plusDays(1+i%14).toString();s.users.add(u);}
  for(int i=0;i<80;i++){BloodRequest r=new BloodRequest();r.id="request-"+i;r.ownerId="user-"+(200+i%100);r.patientRef="Demo case "+(1000+i);r.hospitalId="facility-"+(i%20);r.city=s.facilities.get(i%20).city;r.bloodGroup=groups[i%8];r.component=BloodComponent.RED_CELLS;r.units=1+i%3;r.date=LocalDate.now().plusDays(1+i%21).toString();r.urgency=i%9==0?"CRITICAL":i%3==0?"URGENT":"ROUTINE";s.requests.add(r);}
  for(int i=0;i<100;i++){DonationOffer o=new DonationOffer();o.id="offer-"+i;o.donorId="user-"+(i+1);o.facilityId="facility-"+((i+1)%35);o.city=s.users.stream().filter(u->u.id.equals(o.donorId)).findFirst().orElseThrow().city;o.date=LocalDate.now().plusDays(1+i%14).toString();o.time="10:00";o.period="Morning";if(i%7==6)o.status="CANCELLED";s.offers.add(o);}
  for(int i=0;i<150;i++){DonationRecord d=new DonationRecord();d.id="donation-"+i;d.donorId="user-"+(i%200);d.facilityId="facility-"+(i%35);d.date=LocalDate.now().minusDays(1+i*2).toString();d.reference="DEMO-"+i;s.donations.add(d);}
  for(int i=0;i<50;i++){Appointment a=new Appointment();a.id="appointment-"+i;a.donorId="user-"+(100+i);a.facilityId="facility-"+(i%35);a.date=LocalDate.now().plusDays(1+i%14).toString();a.time="11:00";a.status="SCHEDULED";a.offerId="";s.appointments.add(a);}
  for(int i=0;i<100;i++){Notification n=new Notification();n.id="notification-"+i;n.userId=i==0?"donor":"user-"+i;n.type="WELCOME";n.text="Welcome to the BloodLink demonstration community.";n.created=Instant.now().minusSeconds(i*300L).toString();s.notifications.add(n);}
  for(int i=0;i<50;i++){Conversation c=new Conversation();c.id="conversation-"+i;c.firstId="user-"+i;c.secondId="user-"+(200+i);Message m=new Message();m.id="message-"+i;m.senderId=c.firstId;m.text="Please coordinate through the donation facility.";m.created=Instant.now().minusSeconds(i*600L).toString();c.messages.add(m);s.conversations.add(c);}
  return s;
 }
 public synchronized void reset(){change("admin","Demonstration data reset",()->{store=seed();return null;});}
 public synchronized void simulate(){change("simulation","Simulated activity",()->{
  User u=store.users.stream().filter(x->x.id.startsWith("user-")&&x.hasRole("DONOR")&&"AVAILABLE".equals(x.availability)).findFirst().orElseThrow();
  DonationOffer o=new DonationOffer();o.id=id();o.donorId=u.id;o.facilityId=u.facility;o.city=u.city;o.date=LocalDate.now().plusDays(2).toString();o.time="10:00";o.period="Morning";store.offers.add(0,o);return null;
 });}
}
