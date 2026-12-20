package com.bloodlink.service;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
@Service
public class SimulationService {
 private final BloodLinkService service;
 private volatile boolean running=true;
 private volatile long interval=30_000,last=System.currentTimeMillis();
 public SimulationService(BloodLinkService service){this.service=service;}
 @Scheduled(fixedDelay=1000) public void tick(){if(running&&System.currentTimeMillis()-last>=interval){service.simulate();last=System.currentTimeMillis();}}
 public synchronized void control(String action,int seconds){
  switch(action){case "start" -> {running=true;last=System.currentTimeMillis();}case "pause","stop" -> running=false;case "speed" -> interval=Math.max(20,Math.min(120,seconds))*1000L;case "generate" -> service.simulate();default -> throw new IllegalArgumentException("Unknown simulation action");}
 }
 public boolean running(){return running;}
 public long seconds(){return interval/1000;}
}
