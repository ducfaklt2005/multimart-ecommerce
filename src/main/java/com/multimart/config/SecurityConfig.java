package com.multimart.config;

import com.multimart.security.LoginSuccessHandler;
import com.multimart.security.PrincipalRefreshFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Filter đã được chèn vào security filter chain; tắt đăng ký tự động ở tầng servlet để không chạy 2 lần. */
    @Bean
    public FilterRegistrationBean<PrincipalRefreshFilter> principalRefreshFilterRegistration(PrincipalRefreshFilter filter) {
        FilterRegistrationBean<PrincipalRefreshFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   LoginSuccessHandler loginSuccessHandler,
                                                   PrincipalRefreshFilter principalRefreshFilter,
                                                   SecurityContextRepository securityContextRepository,
                                                   AppProperties appProperties) throws Exception {
        http
                .securityContext(sc -> sc.securityContextRepository(securityContextRepository))
                .authorizeHttpRequests(auth -> auth
                        // Tài nguyên tĩnh & trang công khai
                        .requestMatchers("/", "/products/**", "/categories/**", "/shops/**", "/search/**",
                                "/vouchers", "/about", "/login", "/register", "/403",
                                "/css/**", "/js/**", "/images/**", "/uploads/**", "/favicon.ico",
                                "/error", "/api/search/**", "/actuator/health", "/actuator/info").permitAll()
                        // Khu vực quản trị
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // Đăng ký bán hàng: chỉ cần đăng nhập
                        .requestMatchers("/seller/register").authenticated()
                        // Kênh người bán
                        .requestMatchers("/seller/**").hasRole("SELLER")
                        // Còn lại: cần đăng nhập (giỏ hàng, thanh toán, đơn hàng, tài khoản...)
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(loginSuccessHandler)
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutRequestMatcher(new AntPathRequestMatcher("/logout", "POST"))
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID", "remember-me")
                        .permitAll()
                )
                .rememberMe(remember -> remember
                        .key(appProperties.getRememberMeKey())
                        .tokenValiditySeconds(7 * 24 * 60 * 60)
                        .rememberMeParameter("remember-me")
                )
                .exceptionHandling(ex -> ex.accessDeniedPage("/403"))
                .addFilterAfter(principalRefreshFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
