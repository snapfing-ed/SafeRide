package com.saferide.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RateLimitFilter, SecurityHeadersFilter, and ApiKeyFilter are plain Filter
 * beans here (not @Component) specifically so Spring Boot's automatic filter
 * auto-registration is disabled (setEnabled(false)) — they're wired into
 * the Spring Security chain exactly once, via SecurityConfig's
 * addFilterBefore calls, instead of running twice per request.
 */
@Configuration
public class FilterBeanConfig {

    @Bean
    public RateLimitFilter rateLimitFilter(
            @Value("${saferide.security.rate-limit.enabled:true}") boolean enabled) {
        return new RateLimitFilter(enabled);
    }

    @Bean
    public SecurityHeadersFilter securityHeadersFilter() {
        return new SecurityHeadersFilter();
    }

    @Bean
    public ApiKeyFilter apiKeyFilter(
            @Value("${saferide.mobile.api-key}") String mobileApiKey,
            @Value("${saferide.security.api-key.enabled:true}") boolean enabled) {
        return new ApiKeyFilter(mobileApiKey, enabled);
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> disableAutoRegistration(RateLimitFilter filter) {
        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<SecurityHeadersFilter> disableAutoRegistrationHeaders(SecurityHeadersFilter filter) {
        FilterRegistrationBean<SecurityHeadersFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<ApiKeyFilter> disableAutoRegistrationApiKey(ApiKeyFilter filter) {
        FilterRegistrationBean<ApiKeyFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
