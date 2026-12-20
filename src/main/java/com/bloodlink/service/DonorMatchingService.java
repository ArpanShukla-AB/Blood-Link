package com.bloodlink.service;
import com.bloodlink.model.*;
import org.springframework.stereotype.Service;
import java.util.*;
import java.time.*;
@Service
public class DonorMatchingService {
 public record Match(User donor,int relevance){}
 public List<Match> find(Store store,BloodRequest request){
  return store.users.stream().filter(u->u.hasRole("DONOR")&&!u.suspended&&"AVAILABLE".equals(u.availability))
   .filter(u->store.appointments.stream().noneMatch(a->u.id.equals(a.donorId)&&"SCHEDULED".equals(a.status)&&Objects.equals(a.date,request.date)))
   .filter(u->u.bloodGroup==request.bloodGroup)
   .map(u->new Match(u,(Objects.equals(u.city,request.city)?50:0)+(Objects.equals(u.availableDate,request.date)?30:0)+(u.facility!=null&&u.facility.equals(request.hospitalId)?20:0)))
   .sorted(Comparator.comparingInt(Match::relevance).reversed().thenComparing(m->m.donor().name)).toList();
 }
}
