package org.example.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer.AuthorizationManagerRequestMatcherRegistry;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer.AuthorizedUrl;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;

import static org.mockito.Mockito.*;

@Tag("mockito")
@SuppressWarnings({"unchecked", "rawtypes"})
class SecurityConfigTest {

    private final AuthorizationManagerRequestMatcherRegistry registry =
            mock(AuthorizationManagerRequestMatcherRegistry.class);

    /** Her yol grubuna ayrı bir sahte nesne: hangi gruba hangi yetkinin verildiği doğrulanabilir. */
    private AuthorizedUrl url() {
        return mock(AuthorizedUrl.class, call -> registry);
    }

    private AuthorizedUrl paths(String... patterns) {
        AuthorizedUrl url = url();
        when(registry.requestMatchers(patterns)).thenReturn(url);
        return url;
    }

    private AuthorizedUrl paths(HttpMethod method, String pattern) {
        AuthorizedUrl url = url();
        when(registry.requestMatchers(method, pattern)).thenReturn(url);
        return url;
    }

    @Test
    @DisplayName("CSRF kapatılır ve her yol grubuna doğru yetki verilir")
    void filterChain_whenKurulur_kurallarTanimlanir() throws Exception {
        var open = paths("/", "/index.html", "/app.js", "/favicon.ico", "/api/users/register", "/error");
        var donor = paths("/api/donors/**", "/api/donations/**", "/api/brotherhood/**",
                "/api/emergencies/**", "/api/campaigns/*/participation");
        var hospital = paths("/api/hospital/staff/**", "/api/hospital/campaigns");
        var verifyUrl = paths("/api/hospital/donations/**");
        var transfer = paths("/api/hospital/transfers/**");
        var requestPost = paths(HttpMethod.POST, "/api/hospital/requests/**");
        var requestPut = paths(HttpMethod.PUT, "/api/hospital/requests/**");
        var stockPost = paths(HttpMethod.POST, "/api/hospital/stock/**");
        var shared = paths("/api/hospital/**");
        AuthorizedUrl rest = url();
        when(registry.anyRequest()).thenReturn(rest);
        HttpSecurity http = mock(HttpSecurity.class, RETURNS_SELF);

        new SecurityConfig().filterChain(http);

        ArgumentCaptor<Customizer> csrf = ArgumentCaptor.forClass(Customizer.class);
        verify(http).csrf(csrf.capture());
        CsrfConfigurer<HttpSecurity> csrfConfigurer = mock(CsrfConfigurer.class);
        csrf.getValue().customize(csrfConfigurer);
        verify(csrfConfigurer).disable();

        ArgumentCaptor<Customizer> rules = ArgumentCaptor.forClass(Customizer.class);
        verify(http).authorizeHttpRequests(rules.capture());
        rules.getValue().customize(registry);
        verify(open).permitAll();
        verify(donor).hasRole("DONOR");
        verify(hospital).hasRole("HOSPITAL");
        verify(verifyUrl).hasAuthority("VERIFY");
        verify(transfer).hasAuthority("TRANSFER");
        verify(requestPost).hasAuthority("STOCK");
        verify(requestPut).hasAuthority("STOCK");
        verify(stockPost).hasAuthority("STOCK");
        verify(shared).hasAnyRole("HOSPITAL", "STAFF");
        verify(rest).authenticated();
        verify(http).httpBasic(any(Customizer.class));
    }
}
