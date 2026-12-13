package com.usta.inventory_b.config;

import com.usta.inventory_b.security.RoleBasedSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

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

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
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
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());
        return http.build();
    }
}
