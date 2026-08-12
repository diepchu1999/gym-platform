package com.gym.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {
    private static final String ROLE_PREFIX = "ROLE_";
    private static final String STAFF_AUTHORITY = "ROLE_STAFF";
    private static final String MEMBER_AUTHORITY = "ROLE_MEMBER";

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/actuator/prometheus"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/payments/callback/*"
                        ).permitAll()
                        .requestMatchers("/api/v1/admin/**").access(staffOnly())
                        .requestMatchers("/api/v1/checkins/**").access(staffOnly())
                        .requestMatchers("/api/v1/me/**").access(memberOnly())
                        .requestMatchers("/api/v1/client/**").access(memberOnly())
                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(
                        jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)
                ))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopeAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();

        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>();

            Collection<GrantedAuthority> scopeAuthorities = scopeAuthoritiesConverter.convert(jwt);
            if (scopeAuthorities != null) {
                authorities.addAll(scopeAuthorities);
            }

            realmRoles(jwt).stream()
                    .map(SecurityConfig::toRoleAuthority)
                    .map(SimpleGrantedAuthority::new)
                    .forEach(authorities::add);

            return authorities;
        });

        return authenticationConverter;
    }

    private static List<String> realmRoles(Jwt jwt) {
        Object realmAccessClaim = jwt.getClaim("realm_access");
        if (!(realmAccessClaim instanceof Map<?, ?> realmAccess)) {
            return List.of();
        }

        Object rolesClaim = realmAccess.get("roles");
        if (!(rolesClaim instanceof Collection<?> roles)) {
            return List.of();
        }

        return roles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .map(String::trim)
                .filter(role -> !role.isBlank())
                .toList();
    }

    private static String toRoleAuthority(String role) {
        String normalizedRole = role.toUpperCase(Locale.ROOT);
        if (normalizedRole.startsWith(ROLE_PREFIX)) {
            return normalizedRole;
        }
        return ROLE_PREFIX + normalizedRole;
    }

    private static AuthorizationManager<RequestAuthorizationContext> staffOnly() {
        return exclusiveRealmRole(STAFF_AUTHORITY, MEMBER_AUTHORITY);
    }

    private static AuthorizationManager<RequestAuthorizationContext> memberOnly() {
        return exclusiveRealmRole(MEMBER_AUTHORITY, STAFF_AUTHORITY);
    }

    private static AuthorizationManager<RequestAuthorizationContext> exclusiveRealmRole(
            String requiredAuthority,
            String forbiddenAuthority
    ) {
        return (authenticationSupplier, context) -> {
            var authentication = authenticationSupplier.get();
            boolean granted = authentication != null
                    && authentication.isAuthenticated()
                    && authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .anyMatch(requiredAuthority::equals)
                    && authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .noneMatch(forbiddenAuthority::equals);
            return new AuthorizationDecision(granted);
        };
    }
}
