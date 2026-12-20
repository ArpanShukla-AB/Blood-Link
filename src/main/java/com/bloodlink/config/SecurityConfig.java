package com.bloodlink.config;
import com.bloodlink.service.BloodLinkService;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.*;
@Configuration
public class SecurityConfig {
 @Bean public PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean public UserDetailsService users(BloodLinkService service){
  return email->{var u=service.byEmail(email); if(u==null||u.suspended)throw new UsernameNotFoundException("Account unavailable");
   return User.withUsername(u.email).password(u.passwordHash).roles(u.roles.toArray(String[]::new)).build();};
 }
 @Bean public SecurityFilterChain security(HttpSecurity http)throws Exception{
  http.authorizeHttpRequests(a->a.requestMatchers("/","/login","/register","/api/public/**","/css/**","/js/**","/error").permitAll()
   .requestMatchers("/api/admin/**").hasRole("ADMIN").anyRequest().authenticated())
   .formLogin(f->f.loginPage("/login").loginProcessingUrl("/login").defaultSuccessUrl("/workspace",true).failureUrl("/login?error").permitAll())
   .logout(l->l.logoutUrl("/logout").logoutSuccessUrl("/"));
  return http.build();
 }
}
