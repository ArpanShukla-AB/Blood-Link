package com.bloodlink.controller;
import com.bloodlink.model.*;
import com.bloodlink.service.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.http.*;
import java.util.*;
import java.time.*;
@RestController
public class ApiController {
 private final BloodLinkService s;
 private final DonorMatchingService matching;
 private final BloodCompatibilityService compatibility;
 private final SimulationService simulation;
 public ApiController(BloodLinkService s,DonorMatchingService m,BloodCompatibilityService c,SimulationService sim){this.s=s;matching=m;compatibility=c;simulation=sim;}
 private Map<String,Object> donor(User u){
  Map<String,Object> m=new LinkedHashMap<>();m.put("id",u.id);m.put("name",u.displayName());m.put("city",u.city);m.put("bloodGroup",u.bloodGroup);m.put("availability",u.availability);m.put("facility",u.facility);m.put("availableDate",u.availableDate);
  m.put("donations",s.data().donations.stream().filter(d->u.id.equals(d.donorId)).count());return m;
 }
 @GetMapping("/api/public/overview") public Object overview(){return Map.of("groups",BloodGroup.values(),"facilities",s.data().facilities);}
 @GetMapping("/api/workspace") public Object workspace(Authentication auth){
  synchronized(s){
   User u=s.current(auth.getName());Store d=s.data();Map<String,Object> out=new LinkedHashMap<>();
   out.put("me",Map.of("id",u.id,"name",u.name,"email",u.email,"roles",u.roles,"city",u.city,"availability",u.availability));
   out.put("profile",donor(u));out.put("groups",BloodGroup.values());out.put("components",BloodComponent.values());out.put("facilities",d.facilities);
   out.put("donors",d.users.stream().filter(x->x.hasRole("DONOR")&&!x.suspended&&"AVAILABLE".equals(x.availability)).map(this::donor).toList());
   out.put("requests",d.requests.stream().map(r->{BloodRequest copy=new BloodRequest();copy.id=r.id;copy.ownerId=r.ownerId;copy.hospitalId=r.hospitalId;copy.city=r.city;copy.date=r.date;copy.urgency=r.urgency;copy.status=r.status;copy.bloodGroup=r.bloodGroup;copy.component=r.component;copy.units=r.units;copy.confirmed=r.confirmed;return copy;}).toList());
   out.put("offers",d.offers.stream().filter(o->"AVAILABLE".equals(o.status)||u.id.equals(o.donorId)||u.id.equals(o.recipientId)||u.hasRole("HOSPITAL")&&Objects.equals(u.facility,o.facilityId)||u.hasRole("ADMIN")).toList());
   out.put("appointments",d.appointments.stream().filter(a->u.id.equals(a.donorId)||u.hasRole("HOSPITAL")&&Objects.equals(u.facility,a.facilityId)||d.offers.stream().anyMatch(o->Objects.equals(o.id,a.offerId)&&u.id.equals(o.recipientId))).toList());
   out.put("donations",d.donations.stream().filter(x->u.id.equals(x.donorId)).toList());
   out.put("notifications",d.notifications.stream().filter(n->u.id.equals(n.userId)).toList());
   out.put("conversations",d.conversations.stream().filter(c->u.id.equals(c.firstId)||u.id.equals(c.secondId)).toList());
   Map<String,Long> groups=new LinkedHashMap<>();for(BloodGroup g:BloodGroup.values())groups.put(g.label(),d.users.stream().filter(x->x.hasRole("DONOR")&&x.bloodGroup==g).count());
   out.put("stats",Map.of("users",d.users.size(),"donors",d.users.stream().filter(x->x.hasRole("DONOR")).count(),"available",d.users.stream().filter(x->x.hasRole("DONOR")&&"AVAILABLE".equals(x.availability)).count(),"requests",d.requests.size(),"donations",d.donations.size(),"facilities",d.facilities.size(),"groups",groups));
   if(u.hasRole("ADMIN")){out.put("users",d.users.stream().map(x->Map.of("id",x.id,"name",x.name,"email",x.email,"roles",x.roles,"suspended",x.suspended)).toList());out.put("activity",d.activity.stream().limit(100).toList());out.put("simulation",Map.of("running",simulation.running(),"seconds",simulation.seconds()));}
   return out;
  }
 }
 @GetMapping("/api/matches/{id}") public Object matches(@PathVariable String id){synchronized(s){return matching.find(s.data(),s.request(id)).stream().map(m->Map.of("donor",donor(m.donor()),"relevance",m.relevance())).toList();}}
 @GetMapping("/api/certificate/{id}") public ResponseEntity<byte[]> certificate(@PathVariable String id,Authentication auth){
  synchronized(s){User u=s.current(auth.getName());DonationRecord d=s.data().donations.stream().filter(x->x.id.equals(id)&&x.donorId.equals(u.id)).findFirst().orElseThrow(()->new SecurityException("Certificate unavailable"));
   byte[] pdf=new CertificateService().create(u,d,s.facility(d.facilityId));
   return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=BloodLink-demo-certificate.pdf").body(pdf);
  }
 }
 @GetMapping("/api/reference/{group}") public Object reference(@PathVariable BloodGroup group){return compatibility.reference(group);}
 @PostMapping("/api/action/{action}") public Object action(@PathVariable String action,@RequestBody Map<String,String> f,Authentication auth){
  synchronized(s){User u=s.current(auth.getName());
   switch(action){
    case "request" -> s.createRequest(u,f);
    case "offer" -> s.createOffer(u,f);
    case "requestOffer" -> s.requestOffer(u,f.get("offerId"),f.get("requestId"));
    case "respond" -> s.respond(u,f.get("requestId"));
    case "accept","decline","cancel","schedule","confirm" -> s.transition(u,f.get("offerId"),action,f);
    case "availability" -> {s.require(u,"DONOR");String v=f.get("value");if(!Set.of("AVAILABLE","TEMPORARILY_UNAVAILABLE","APPOINTMENT_SCHEDULED","RECENTLY_DONATED").contains(v))throw new IllegalArgumentException("Invalid availability");s.change(u.id,"Availability updated",()->{u.availability=v;return null;});}
    case "inventory" -> {s.require(u,"HOSPITAL");BloodGroup g=BloodGroup.valueOf(f.get("bloodGroup"));int count=Integer.parseInt(f.get("count"));if(count<0||count>10000)throw new IllegalArgumentException("Invalid inventory count");s.change(u.id,"Inventory updated",()->{s.facility(u.facility).inventory.put(g,count);return null;});}
    case "profile" -> s.change(u.id,"Profile updated",()->{u.name=BloodLinkService.required(f.get("name"),"name");u.city=BloodLinkService.required(f.get("city"),"city");u.state=f.get("state");u.district=f.get("district");u.pin=f.get("pin");u.facility=f.get("facility");u.urgent="true".equals(f.get("urgent"));return null;});
    case "read","delete" -> s.change(u.id,"Notifications updated",()->{if(action.equals("delete"))s.data().notifications.removeIf(n->u.id.equals(n.userId)&&Objects.equals(n.id,f.get("id")));else s.data().notifications.stream().filter(n->u.id.equals(n.userId)&&("*".equals(f.get("id"))||Objects.equals(n.id,f.get("id")))).forEach(n->n.read=true);return null;});
    case "cancelRequest" -> s.change(u.id,"Request cancelled",()->{BloodRequest r=s.request(f.get("requestId"));if(!r.ownerId.equals(u.id)&&!u.hasRole("ADMIN"))throw new SecurityException("Access denied");if(r.confirmed>0)throw new IllegalArgumentException("Confirmed requests cannot be cancelled");r.status="CANCELLED";s.data().offers.stream().filter(o->r.id.equals(o.requestId)&&!Set.of("CONFIRMED","CANCELLED","DECLINED").contains(o.status)).forEach(o->o.status="CANCELLED");s.data().appointments.stream().filter(a->r.id.equals(a.requestId)&&a.status.equals("SCHEDULED")).forEach(a->a.status="CANCELLED");return null;});
    case "message" -> s.change(u.id,"Message sent",()->{String other=f.get("userId");s.user(other);boolean linked=s.data().offers.stream().anyMatch(o->(u.id.equals(o.donorId)&&other.equals(o.recipientId)||u.id.equals(o.recipientId)&&other.equals(o.donorId))&&Set.of("ACCEPTED","SCHEDULED").contains(o.status));if(!linked)throw new SecurityException("An accepted coordination is required");Conversation c=s.data().conversations.stream().filter(x->u.id.equals(x.firstId)&&other.equals(x.secondId)||other.equals(x.firstId)&&u.id.equals(x.secondId)).findFirst().orElseGet(()->{Conversation n=new Conversation();n.id=BloodLinkService.id();n.firstId=u.id;n.secondId=other;s.data().conversations.add(n);return n;});Message m=new Message();m.id=BloodLinkService.id();m.senderId=u.id;m.text=BloodLinkService.required(f.get("text"),"message");m.created=Instant.now().toString();c.messages.add(m);s.notifyUser(other,"MESSAGE","You have a new coordination message.");return null;});
    default -> throw new IllegalArgumentException("Unknown action");
   }
   return Map.of("ok",true);
  }
 }
 @PostMapping("/api/admin/{action}") public Object admin(@PathVariable String action,@RequestBody Map<String,String> f,Authentication auth){
  synchronized(s){User u=s.current(auth.getName());s.require(u,"ADMIN");
   switch(action){case "reset" -> simulation.control("stop",30);case "simulation" -> simulation.control(f.get("command"),Integer.parseInt(f.getOrDefault("seconds","30")));case "suspend" -> s.change(u.id,"Account status changed",()->{User x=s.user(f.get("id"));if(x.hasRole("ADMIN"))throw new IllegalArgumentException("Cannot suspend administrator");x.suspended=!x.suspended;return null;});default -> throw new IllegalArgumentException("Unknown action");}
   if(action.equals("reset"))s.reset();return Map.of("ok",true);
  }
 }
 @ExceptionHandler({IllegalArgumentException.class,IllegalStateException.class,SecurityException.class,java.time.DateTimeException.class,NullPointerException.class})
 public ResponseEntity<?> error(RuntimeException e){return ResponseEntity.status(e instanceof SecurityException?403:400).body(Map.of("error",e.getMessage()==null?"Invalid input":e.getMessage()));}
}
