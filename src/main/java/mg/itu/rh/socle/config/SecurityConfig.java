package mg.itu.rh.socle.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(a -> a
                .requestMatchers("/login", "/css/**", "/js/**", "/icons/**",
                        "/manifest.webmanifest", "/service-worker.js", "/error").permitAll()
                .requestMatchers("/carrieres/**").permitAll()          // page publique du module 2
                .requestMatchers("/approbation/email", "/approbation/email/**").permitAll() // WOW 1 : lien signe HMAC
                .requestMatchers("/portail/**").permitAll()          // WOW 2 bis : portail fournisseur (jeton HMAC)
                .requestMatchers("/fournisseurs/**")
                    .hasAnyRole("ACHETEUR", "FINANCE", "CHEF_COMPTABLE", "DIRECTEUR_FINANCIER",
                            "DIRECTION_GENERALE", "ADMIN")
                .requestMatchers("/consultations/**", "/bons-commande/**")
                    .hasAnyRole("ACHETEUR", "FINANCE", "CHEF_COMPTABLE", "DIRECTEUR_FINANCIER",
                            "DIRECTION_GENERALE", "ADMIN")
                .requestMatchers("/api/consultations/**")
                    .hasAnyRole("ACHETEUR", "FINANCE", "CHEF_COMPTABLE", "DIRECTEUR_FINANCIER",
                            "DIRECTION_GENERALE", "ADMIN")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/journal/**").hasAnyRole("RH", "DIRECTION", "ADMIN")
                .requestMatchers("/factures-fournisseur/**", "/paiements/**", "/echeancier/**")
    .hasAnyRole("CHEF_COMPTABLE", "DIRECTEUR_FINANCIER", "CAISSIER", "ADMIN", "DIRECTION", "FINANCE")
                .anyRequest().authenticated())
            .formLogin(f -> f
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .permitAll())
            .exceptionHandling(e -> e
                .authenticationEntryPoint(new ApiAuthenticationEntryPoint()))
            .csrf(c -> c.ignoringRequestMatchers("/temps/api/**", "/mobile/reception/**"))
            .logout(l -> l.logoutSuccessUrl("/login?logout"));
        return http.build();
    }

    private static class ApiAuthenticationEntryPoint implements AuthenticationEntryPoint {
        @Override
        public void commence(HttpServletRequest request, HttpServletResponse response,
                            AuthenticationException authException) throws IOException {
            if (request.getRequestURI().startsWith("/temps/api")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write("{\"accepte\":false,\"message\":\"Non authentifié\"}");
            } else {
                response.sendRedirect("/login");
            }
        }
    }
}
