package ke.go.socialassistance.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(PasswordEncoder encoder,
                                          @Value("${app.security.data-entry-username:entry.officer}") String entryUser,
                                          @Value("${app.security.data-entry-password:ChangeMe123!}") String entryPassword,
                                          @Value("${app.security.approver-username:approver}") String approverUser,
                                          @Value("${app.security.approver-password:ChangeMe123!}") String approverPassword) {
        return new InMemoryUserDetailsManager(
                User.withUsername(entryUser).password(encoder.encode(entryPassword)).roles("DATA_ENTRY_OFFICER").build(),
                User.withUsername(approverUser).password(encoder.encode(approverPassword)).roles("APPROVER").build());
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http.cors(Customizer.withDefaults()).csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.requestMatchers("/actuator/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/applications").hasRole("DATA_ENTRY_OFFICER")
                        .requestMatchers(HttpMethod.PUT, "/api/applications/*").hasRole("DATA_ENTRY_OFFICER")
                        .requestMatchers("/api/applications/*/workflow/submit").hasRole("DATA_ENTRY_OFFICER")
                        .requestMatchers("/api/applications/*/workflow/start-review", "/api/applications/*/workflow/approve", "/api/applications/*/workflow/reject", "/api/applications/*/workflow/return", "/api/applications/*/official-use").hasRole("APPROVER")
                        .requestMatchers("/api/**").hasAnyRole("DATA_ENTRY_OFFICER", "APPROVER").anyRequest().permitAll())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(Customizer.withDefaults()).build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins:http://localhost:5173}") String origins) {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of(origins.split(",")));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Request-ID", "If-Match", "Idempotency-Key"));
        c.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource s = new UrlBasedCorsConfigurationSource();
        s.registerCorsConfiguration("/api/**", c);
        return s;
    }
}
