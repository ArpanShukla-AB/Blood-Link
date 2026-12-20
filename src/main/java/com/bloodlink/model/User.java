package com.bloodlink.model;
import java.util.*;
public class User {
 public String id, name, email, passwordHash, city, state, district, pin, phone, facility, gender, lastDonation, availableDate;
 public int age;
 public BloodGroup bloodGroup;
 public Set<String> roles = new HashSet<>();
 public String availability = "AVAILABLE";
 public boolean urgent, suspended;
 public String displayName(){return name == null ? "Donor" : name.split(" ")[0];}
 public boolean hasRole(String role){return roles.contains(role);}
}
