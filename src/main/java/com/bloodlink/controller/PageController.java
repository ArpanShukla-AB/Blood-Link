package com.bloodlink.controller;
import com.bloodlink.service.*;
import com.bloodlink.model.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import java.util.*;
@Controller
public class PageController {
 private final BloodLinkService service;
 public PageController(BloodLinkService service){this.service=service;}
 @GetMapping("/") public String home(Model m){var s=service.data();m.addAttribute("donors",s.users.stream().filter(u->u.hasRole("DONOR")).count());m.addAttribute("requests",s.requests.size());m.addAttribute("donations",s.donations.size());m.addAttribute("recentRequests",s.requests.stream().filter(r->r.status.equals("OPEN")).limit(3).toList());m.addAttribute("recentDonors",s.users.stream().filter(u->u.hasRole("DONOR")&&"AVAILABLE".equals(u.availability)).limit(4).map(u->Map.of("name",u.displayName(),"city",u.city,"group",u.bloodGroup.label())).toList());return "home";}
 @GetMapping("/login") public String login(Model m){m.addAttribute("mode","login");return "auth";}
 @GetMapping("/register") public String register(Model m){m.addAttribute("mode","register");return "auth";}
 @PostMapping("/register") public String register(@RequestParam Map<String,String> f,Model m){
  try{service.register(f);return "redirect:/login?registered";}catch(RuntimeException e){m.addAttribute("mode","register");m.addAttribute("error",e.getMessage());return "auth";}
 }
 @GetMapping("/workspace") public String workspace(){return "workspace";}
}
