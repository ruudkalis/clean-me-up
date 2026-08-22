package com.effcode.clean.me.rest.config;

import com.effcode.clean.me.rest.security.EmailRateLimitFilter;
import com.effcode.clean.me.rest.security.EmailRateLimiter;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    // HTTP Basic credentials must only be transported over HTTPS. TLS enforcement and termination
    // are intentionally delegated to the deployment ingress or reverse proxy.
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            EmailSecurityProperties properties,
            EmailRateLimiter rateLimiter) throws Exception {
        var rateLimitFilter = new EmailRateLimitFilter(rateLimiter);

        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().hasRole("EMAIL_SENDER"))
                .httpBasic(Customizer.withDefaults())
                .addFilterAfter(rateLimitFilter, BasicAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService emailApiUserDetailsService(
            EmailSecurityProperties properties,
            PasswordEncoder passwordEncoder) {
        var user = User.withUsername(properties.username())
                .password(passwordEncoder.encode(properties.password()))
                .roles("EMAIL_SENDER")
                .build();
        return new InMemoryUserDetailsManager(user);
    }
}
