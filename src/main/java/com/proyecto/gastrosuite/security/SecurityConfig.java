package com.proyecto.gastrosuite.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration)
            throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth

                        // 1. Auth pública y peticiones pre-flight OPTIONS
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()

                        // 2. Restaurantes
                        .requestMatchers(HttpMethod.GET, "/api/restaurantes", "/api/restaurantes/**")
                        .hasAnyRole("CLIENTE", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/restaurantes", "/api/restaurantes/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/restaurantes", "/api/restaurantes/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/restaurantes", "/api/restaurantes/**")
                        .hasRole("ADMIN")

                        // 3. Mesas
                        // Permitir que los clientes consulten solo las mesas disponibles o por
                        // restaurante para reservar
                        .requestMatchers(HttpMethod.GET, "/api/mesas/restaurante/**").hasAnyRole("CLIENTE", "ADMIN")

                        // El listado global de todas las mesas y cualquier modificación queda
                        // exclusivamente para ADMIN
                        .requestMatchers(HttpMethod.GET, "/api/mesas").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/mesas", "/api/mesas/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/mesas", "/api/mesas/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/mesas", "/api/mesas/**").hasRole("ADMIN")

                        // 4. Reservas
                        .requestMatchers(HttpMethod.POST, "/api/reservas", "/api/reservas/**")
                        .hasAnyRole("CLIENTE", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/reservas", "/api/reservas/**")
                        .hasAnyRole("CLIENTE", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/reservas/*/confirmar", "/api/reservas/*/cancelar")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/reservas", "/api/reservas/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/reservas", "/api/reservas/**").hasRole("ADMIN")

                        // 5. Usuarios
                        // a) Permitir que cualquier usuario autenticado (Cliente o Admin) vea o edite
                        // su propio perfil
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/perfil").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/usuarios/perfil").authenticated()

                        // b) La gestión general de usuarios (listar todos, ver por ID, eliminar, etc.)
                        // queda exclusiva para el ADMIN
                        .requestMatchers("/api/usuarios", "/api/usuarios/**").hasRole("ADMIN")

                        // Cualquier otra petición debe estar autenticada
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
