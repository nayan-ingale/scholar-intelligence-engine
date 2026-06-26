package com.leap.sdi.config;

import com.leap.sdi.security.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Security (LLD §15): stateless JWT, role-gated. With {@code server.servlet.context-path=/api},
 * the matchers below are relative to that context (the {@code /api} prefix is already stripped):
 * <ul>
 *   <li>public: {@code /auth/**}, {@code /sim/**}, {@code /ai/health}</li>
 *   <li>STUDENT: {@code /explore/**}, {@code /advisor/**}, {@code /booking}</li>
 *   <li>COUNSELLOR (+ FINANCE_COUNSELLOR): {@code /brief}, {@code /students/**}</li>
 *   <li>MANAGER: {@code /manager/**}</li>
 * </ul>
 * The {@link JwtAuthFilter} runs before the username/password filter. CORS for the Next.js origin.
 */
@Configuration
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Public (incl. the unauthenticated AI Gateway health probe).
                        .requestMatchers("/auth/**", "/sim/**", "/ai/health").permitAll()
                        // STUDENT.
                        .requestMatchers("/explore/**", "/advisor/**", "/booking").hasRole("STUDENT")
                        // Insights / Opportunities funnel — the Manager view is now merged into the Counsellor workspace.
                        .requestMatchers("/manager/**").hasAnyRole("COUNSELLOR", "FINANCE_COUNSELLOR", "MANAGER")
                        // COUNSELLOR (finance counsellor is also a counsellor for these routes).
                        .requestMatchers("/brief", "/students/**")
                        .hasAnyRole("COUNSELLOR", "FINANCE_COUNSELLOR")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:3000"));
        config.setAllowedMethods(List.of("*"));
        config.setAllowedHeaders(List.of("*"));
        config.addAllowedHeader("Authorization");
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
