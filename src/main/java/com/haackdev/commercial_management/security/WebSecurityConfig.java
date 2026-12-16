package com.haackdev.commercial_management.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JsonAccessDeniedHandler jsonAccessDeniedHandler;

    public WebSecurityConfig(JwtAuthFilter jwtAuthFilter, JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
                             JsonAccessDeniedHandler jsonAccessDeniedHandler) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
        this.jsonAccessDeniedHandler = jsonAccessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint) // 401: sem token ou token inválido
                        .accessDeniedHandler(jsonAccessDeniedHandler))         // 403: logado, mas sem permissão
                // As regras são lidas de cima para baixo: vale a PRIMEIRA que bater com a requisição
                .authorizeHttpRequests(auth -> auth
                        // Públicas: login, cadastro, documentação e health check
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/usuarios").permitAll()
                        .requestMatchers(HttpMethod.GET, "/").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health").permitAll()

                        // Só ADMIN: apagar qualquer coisa (é destrutivo e mexe no histórico)
                        .requestMatchers(HttpMethod.DELETE, "/**").hasRole("ADMIN")

                        // Só ADMIN: criar e editar o catálogo (fornecedores e produtos)
                        .requestMatchers(HttpMethod.POST, "/fornecedores/**", "/produtos/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/fornecedores/**", "/produtos/**").hasRole("ADMIN")

                        // Só ADMIN: passar um cliente (e seus pedidos) para outro representante
                        .requestMatchers(HttpMethod.PUT, "/clientes/*/representante").hasRole("ADMIN")

                        // Só ADMIN: listar os usuários (o /usuarios/me continua liberado para todos)
                        .requestMatchers(HttpMethod.GET, "/usuarios").hasRole("ADMIN")

                        // Qualquer usuário logado: ver e criar/editar clientes, desenvolvimentos e pedidos
                        // (o representante só enxerga a carteira dele: o filtro fica nos services)
                        .anyRequest().authenticated()
                );
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
