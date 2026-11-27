package bo.ucb.rrhh.reclutamiento.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import bo.ucb.rrhh.reclutamiento.security.web.SessionTokenAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Value("${app.security.enabled:false}") boolean securityEnabled,
            SessionTokenAuthenticationFilter sessionTokenFilter
    ) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(Customizer.withDefaults())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(sessionTokenFilter, UsernamePasswordAuthenticationFilter.class);
        if (!securityEnabled) {
            http.authorizeHttpRequests(authorize -> authorize
                    .requestMatchers("/api/setup/admin", "/api/auth/login", "/api/auth/logout", "/api/auth/password-reset/**").permitAll()
                    .requestMatchers("/api/auth/me").authenticated()
                    .requestMatchers("/api/users/**", "/api/user-types/**").hasRole("ADMIN")
                    .requestMatchers("/api/audit-events/**").hasRole("ADMIN")
                    .anyRequest().permitAll());
        } else {
            http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .requestMatchers("/api/setup/admin", "/api/auth/login", "/api/auth/logout", "/api/auth/password-reset/**").permitAll()
                        .requestMatchers("/api/auth/me").authenticated()
                        .requestMatchers("/api/users/**", "/api/user-types/**").hasRole("ADMIN")
                        .requestMatchers("/api/audit-events/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("ADMIN", "RECRUITER", "VIEWER")
                        .requestMatchers("/api/**").hasAnyRole("ADMIN", "RECRUITER")
                        .anyRequest().permitAll());
        }
        return http.build();
    }
}
