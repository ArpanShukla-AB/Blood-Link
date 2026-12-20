package com.bloodlink;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties="bloodlink.data=target/security-test-data")
@AutoConfigureMockMvc
class SecurityTest {
 @Autowired MockMvc mvc;
 @Test void homeAndLoginRender() throws Exception {
  mvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Donate Blood.")));
  mvc.perform(get("/login")).andExpect(status().isOk());
  mvc.perform(get("/register")).andExpect(status().isOk());
 }
 @Test void protectedAndCsrf() throws Exception {
  mvc.perform(get("/api/workspace")).andExpect(status().is3xxRedirection());
  mvc.perform(post("/api/action/profile").with(user("donor@bloodlink.demo"))).andExpect(status().isForbidden());
  mvc.perform(post("/api/admin/reset").with(user("donor@bloodlink.demo")).with(csrf()).contentType("application/json").content("{}")).andExpect(status().isForbidden());
 }
 @Test void demoLogin() throws Exception {
  mvc.perform(post("/login").with(csrf()).param("username","donor@bloodlink.demo").param("password","Donor@123")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/workspace"));
 }
}
