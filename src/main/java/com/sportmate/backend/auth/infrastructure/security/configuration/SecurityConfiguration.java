package com.sportmate.backend.auth.infrastructure.security.configuration;

import com.sportmate.backend.auth.infrastructure.security.constant.JwtSecurityConstant;
import com.sportmate.backend.auth.infrastructure.security.service.ApiSecurityErrorHandler;
import com.sportmate.backend.auth.presentation.constant.AuthApiConstant;
import com.sportmate.backend.auth.presentation.constant.MunicipalAuthApiConstant;
import com.sportmate.backend.event.presentation.constant.EventApiConstant;
import com.sportmate.backend.geography.presentation.constant.GeographyApiConstant;
import com.sportmate.backend.notification.presentation.constant.NotificationApiConstant;
import com.sportmate.backend.registration.presentation.constant.RegistrationApiConstant;
import com.sportmate.backend.sport.presentation.constant.SportApiConstant;
import com.sportmate.backend.townhall.presentation.constant.TownHallApiConstant;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import com.sportmate.backend.user.presentation.constant.UserApiConstant;
import jakarta.servlet.DispatcherType;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configures authentication and HTTP security.
 */
@Configuration
public class SecurityConfiguration {

    private static final int BCRYPT_STRENGTH = 12;

    private static final String USER_NOT_FOUND_MESSAGE =
            "User not found";

    private static final String CITIZEN_AUTHORITY =
            JwtSecurityConstant.ROLE_PREFIX + UserRoleEnum.CITIZEN.name();

    private static final String MUNICIPAL_ADMIN_AUTHORITY =
            JwtSecurityConstant.ROLE_PREFIX + UserRoleEnum.MUNICIPAL_ADMIN.name();

    private static final String[] PUBLIC_GEOGRAPHY_ENDPOINTS = {
            GeographyApiConstant.BASE_PATH + GeographyApiConstant.COUNTRIES_PATH,
            GeographyApiConstant.BASE_PATH + GeographyApiConstant.COMMUNITIES_PATH,
            GeographyApiConstant.BASE_PATH + GeographyApiConstant.COMMUNITY_PROVINCES_PATH,
            GeographyApiConstant.BASE_PATH + GeographyApiConstant.PROVINCE_MUNICIPALITIES_PATH,
            GeographyApiConstant.BASE_PATH + GeographyApiConstant.MUNICIPALITY_LOCALITIES_PATH,
            GeographyApiConstant.BASE_PATH + GeographyApiConstant.MUNICIPALITY_POSTAL_CODES_PATH,
            GeographyApiConstant.BASE_PATH + GeographyApiConstant.LOCALITY_POSTAL_CODES_PATH,
            GeographyApiConstant.BASE_PATH + GeographyApiConstant.SEARCH_PATH
    };

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ApiSecurityErrorHandler errorHandler
    ) throws Exception {

        http.csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .authorizeHttpRequests(this::configureAuthorization)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler)
                )
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                createJwtAuthenticationConverter()
                        ))
                );

        return http.build();
    }

    private void configureAuthorization(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry authorize
    ) {
        authorize.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, PUBLIC_GEOGRAPHY_ENDPOINTS).permitAll()
                .requestMatchers(HttpMethod.POST,
                        AuthApiConstant.REGISTER_ENDPOINT,
                        AuthApiConstant.LOGIN_ENDPOINT,
                        AuthApiConstant.REFRESH_ENDPOINT,
                        AuthApiConstant.LOGOUT_ENDPOINT,
                        MunicipalAuthApiConstant.LOGIN_ENDPOINT,
                        MunicipalAuthApiConstant.PASSWORD_ENDPOINT,
                        MunicipalAuthApiConstant.ENROLL_ENDPOINT,
                        MunicipalAuthApiConstant.VERIFY_ENDPOINT).permitAll()
                .requestMatchers(HttpMethod.GET, TownHallApiConstant.ME_ENDPOINT)
                .hasAuthority(MUNICIPAL_ADMIN_AUTHORITY)
                .requestMatchers(HttpMethod.GET, UserApiConstant.ME_ENDPOINT, SportApiConstant.BASE_PATH)
                .hasAnyAuthority(CITIZEN_AUTHORITY, MUNICIPAL_ADMIN_AUTHORITY)
                .requestMatchers(HttpMethod.POST,
                        AuthApiConstant.LOGOUT_ALL_ENDPOINT,
                        UserApiConstant.CHANGE_PASSWORD_ENDPOINT)
                .hasAnyAuthority(CITIZEN_AUTHORITY, MUNICIPAL_ADMIN_AUTHORITY)
                .requestMatchers(HttpMethod.PATCH, UserApiConstant.ME_ENDPOINT)
                .hasAuthority(CITIZEN_AUTHORITY)
                .requestMatchers(HttpMethod.POST, UserApiConstant.DELETION_ENDPOINT)
                .hasAuthority(CITIZEN_AUTHORITY)
                .requestMatchers(HttpMethod.GET, EventApiConstant.BASE_PATH, EventApiConstant.OWN_ENDPOINT,
                        EventApiConstant.HISTORY_ENDPOINT, EventApiConstant.DETAIL_ENDPOINT, RegistrationApiConstant.PARTICIPANTS_ENDPOINT,
                        RegistrationApiConstant.ACTIVE_PARTICIPANTS_ENDPOINT)
                .hasAnyAuthority(CITIZEN_AUTHORITY, MUNICIPAL_ADMIN_AUTHORITY)
                .requestMatchers(HttpMethod.POST, EventApiConstant.BASE_PATH, EventApiConstant.CANCEL_ENDPOINT)
                .hasAnyAuthority(CITIZEN_AUTHORITY, MUNICIPAL_ADMIN_AUTHORITY)
                .requestMatchers(HttpMethod.PUT, EventApiConstant.DETAIL_ENDPOINT)
                .hasAnyAuthority(CITIZEN_AUTHORITY, MUNICIPAL_ADMIN_AUTHORITY)
                .requestMatchers(HttpMethod.DELETE, EventApiConstant.DETAIL_ENDPOINT)
                .hasAnyAuthority(CITIZEN_AUTHORITY, MUNICIPAL_ADMIN_AUTHORITY)
                .requestMatchers(HttpMethod.POST, EventApiConstant.BULK_DELETE_ENDPOINT,
                        EventApiConstant.CLEAR_HISTORY_ENDPOINT)
                .hasAnyAuthority(CITIZEN_AUTHORITY, MUNICIPAL_ADMIN_AUTHORITY)
                .requestMatchers(HttpMethod.POST, RegistrationApiConstant.REGISTRATION_ENDPOINT, RegistrationApiConstant.RECONFIRM_ENDPOINT)
                .hasAuthority(CITIZEN_AUTHORITY)
                .requestMatchers(HttpMethod.DELETE, RegistrationApiConstant.EXPEL_PARTICIPANT_ENDPOINT)
                .hasAnyAuthority(CITIZEN_AUTHORITY, MUNICIPAL_ADMIN_AUTHORITY)
                .requestMatchers(HttpMethod.DELETE, RegistrationApiConstant.OWN_REGISTRATION_ENDPOINT)
                .hasAuthority(CITIZEN_AUTHORITY)
                .requestMatchers(HttpMethod.GET, RegistrationApiConstant.OWN_LIST_ENDPOINT)
                .hasAuthority(CITIZEN_AUTHORITY)
                .requestMatchers(HttpMethod.GET, NotificationApiConstant.BASE_PATH, NotificationApiConstant.UNREAD_COUNT_PATH)
                .hasAuthority(CITIZEN_AUTHORITY)
                .requestMatchers(HttpMethod.PUT, NotificationApiConstant.READ_PATH, NotificationApiConstant.DEVICE_PATH,
                        NotificationApiConstant.MARK_ALL_READ_PATH)
                .hasAuthority(CITIZEN_AUTHORITY)
                .requestMatchers(HttpMethod.DELETE, NotificationApiConstant.DEVICE_PATH, NotificationApiConstant.DETAIL_PATH,
                        NotificationApiConstant.DELETE_READ_PATH).hasAuthority(CITIZEN_AUTHORITY)
                .anyRequest().denyAll();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(BCRYPT_STRENGTH);
    }

    @Bean
    public UserDetailsService userDetailsService(
            UserRepository userRepository
    ) {
        return email -> userRepository.findByEmail(email)
                .map(user -> User.withUsername(user.getEmail())
                        .password(user.getPasswordHash())
                        .roles(user.getRole().name())
                        .disabled(!user.isEnabled())
                        .build()
                )
                .orElseThrow(() -> new UsernameNotFoundException(
                        USER_NOT_FOUND_MESSAGE
                ));
    }

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    private JwtAuthenticationConverter createJwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName(
                JwtSecurityConstant.ROLE_CLAIM
        );

        authoritiesConverter.setAuthorityPrefix(
                JwtSecurityConstant.ROLE_PREFIX
        );

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return authenticationConverter;
    }
}
