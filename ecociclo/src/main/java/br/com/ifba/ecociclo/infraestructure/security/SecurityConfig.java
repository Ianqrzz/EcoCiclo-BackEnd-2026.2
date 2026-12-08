package br.com.ifba.ecociclo.infraestructure.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ADMINISTRADOR = "ADMINISTRADOR";

    private final SecurityFilter securityFilter;
    private final ErroSegurancaHandler erroSeguranca;
    private final List<String> allowedOrigins;

public SecurityConfig(
            SecurityFilter securityFilter,
            ErroSegurancaHandler erroSeguranca,
            @Value("${app.cors.allowed-origins:http://localhost:5173}") List<String> allowedOrigins) {
        this.securityFilter = securityFilter;
        this.erroSeguranca = erroSeguranca;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .cors(cors -> cors.configurationSource(request -> {
                    CorsConfiguration config = new CorsConfiguration();
                    config.setAllowedOrigins(allowedOrigins);
                    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
                    config.setAllowedHeaders(List.of("*"));
                    return config;
                }))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'; base-uri 'none'"))
                        .frameOptions(frame -> frame.deny())
                        .contentTypeOptions(options -> {})
                        .crossOriginResourcePolicy(policy -> policy.policy(CrossOriginResourcePolicy.SAME_ORIGIN))
                )
                // 401 e 403 em JSON (ProblemDetail), no mesmo formato do handler global.
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(erroSeguranca)
                        .accessDeniedHandler(erroSeguranca)
                )
                // Libera o login e protege as demais rotas.
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/usuarios/login", "/api/usuarios",
                                "/api/usuarios/recuperar-senha", "/api/usuarios/recuperar-senha/validar",
                                "/api/usuarios/redefinir-senha").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        // Rotas exclusivas do administrador. A checagem por recurso (dono ou participante)
                        // continua nos services, via SecurityActor.
                        .requestMatchers(HttpMethod.GET,
                                "/api/associacoes/coletores", "/api/associacoes/*/membros",
                                "/api/avaliacoes", "/api/doacoes", "/api/resgates/pendentes",
                                "/api/usuarios").hasRole(ADMINISTRADOR)
                        .requestMatchers(HttpMethod.POST,
                                "/api/associacoes", "/api/recompensas", "/api/doacoes").hasRole(ADMINISTRADOR)
                        .requestMatchers(HttpMethod.PUT,
                                "/api/associacoes/*", "/api/associacoes/*/coletores/*",
                                "/api/recompensas/*").hasRole(ADMINISTRADOR)
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/associacoes/*", "/api/recompensas/*").hasRole(ADMINISTRADOR)
                        .requestMatchers(HttpMethod.PATCH,
                                "/api/recompensas/resgates/*/confirmar-retirada").hasRole(ADMINISTRADOR)
                        .anyRequest().authenticated()
                )
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
