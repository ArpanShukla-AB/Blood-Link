package com.bloodlink.service;
import com.bloodlink.model.BloodGroup;
import org.springframework.stereotype.Service;
import java.util.*;
import static com.bloodlink.model.BloodGroup.*;
@Service
public class BloodCompatibilityService {
 private final Map<BloodGroup,Set<BloodGroup>> groups=new HashMap<>();
 public BloodCompatibilityService(){
  groups.put(A_POS,Set.of(A_POS,A_NEG,O_POS,O_NEG)); groups.put(A_NEG,Set.of(A_NEG,O_NEG));
  groups.put(B_POS,Set.of(B_POS,B_NEG,O_POS,O_NEG)); groups.put(B_NEG,Set.of(B_NEG,O_NEG));
  groups.put(AB_POS,EnumSet.allOf(BloodGroup.class)); groups.put(AB_NEG,Set.of(AB_NEG,A_NEG,B_NEG,O_NEG));
  groups.put(O_POS,Set.of(O_POS,O_NEG)); groups.put(O_NEG,Set.of(O_NEG));
 }
 public Set<BloodGroup> reference(BloodGroup recipient){return Set.copyOf(groups.get(recipient));}
}
