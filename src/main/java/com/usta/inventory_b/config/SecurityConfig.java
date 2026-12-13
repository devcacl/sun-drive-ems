package com.usta.inventory_b.config;

import com.usta.inventory_b.security.RoleBasedSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * Who may open what. The rules follow the requirements table:
 * ADMIN manages users, products and the dashboard and may cancel sales;
 * VENDEDOR registers sales; both can browse the inventory and the sales history.
 */
@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Keeps track of who is logged in, so a user's sessions can be ended when an admin changes them. */
    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Tells the registry when a session ends, so it does not keep sessions that are gone. */
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SessionRegistry sessionRegistry) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/error", "/css/**", "/images/**", "/js/**", "/favicon.ico")
                        .permitAll()
                        .requestMatchers("/users/**", "/dashboard/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/products", "/products/detail/**")
                        .hasAnyRole("ADMIN", "VENDEDOR")
                        .requestMatchers("/products/**").hasRole("ADMIN")
                        .requestMatchers("/sales/new").hasRole("VENDEDOR")
                        .requestMatchers("/sales/cancel/**").hasRole("ADMIN")
                        .requestMatchers("/sales/**").hasAnyRole("ADMIN", "VENDEDOR")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(new RoleBasedSuccessHandler())
                        .failureUrl("/login?error")
                        .permitAll())
                .sessionManagement(session -> session
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry)
                        .expiredUrl("/login?expired"))
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());
        return http.build();
    }
}
