package cyberphone.com.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * CODE0013: conservative framework boundary.
 * Allowlisted protected routes must authenticate and authorize in their controllers
 * using the signed Access JWT, live AuthSession and current database roles.
 * Public catalog routes apply their own visibility rules. All undeclared routes
 * remain blocked until an explicit controller gate and CSRF decision exist.
 * <p>
 * This code is a CANDIDATE, NOT a verified Spring Security runtime build.
 * No production user credentials / session-backed HTTP login are provisioned.
 * CSRF remains enabled for all state-changing routes.
 */
@Configuration
public class HttpSecurityBoundaryConfiguration {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Spring Security CSRF remains ON for writes; token issued by /api/v1/auth/csrf.
                .csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .sessionManagement(sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> {
                    authorizeIdentityAndManagementRoutes(auth);
                    authorizeCatalogRoutes(auth);
                    authorizeWarehouseRoutes(auth);
                    authorizeCommerceAndCommunityRoutes(auth);
                    auth.anyRequest().denyAll();
                });
        return http.build();
    }

    private static void authorizeIdentityAndManagementRoutes(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        // These requests must reach the controller's JWT/session/role gate; permitAll is not public access.
        auth.requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/me/permissions").permitAll();
        auth.requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/register",
                "/api/v1/auth/logout", "/api/v1/auth/refresh",
                "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/me").permitAll();
        auth.requestMatchers(HttpMethod.PATCH, "/api/v1/me").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/admin/roles", "/api/v1/admin/users",
                "/api/v1/admin/users/*").permitAll();
        auth.requestMatchers(HttpMethod.PUT, "/api/v1/admin/users/*/roles").permitAll();
        auth.requestMatchers(HttpMethod.PATCH, "/api/v1/admin/users/*/status").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/admin/permissions/matrix",
                "/api/v1/admin/roles/*/permissions").permitAll();
        auth.requestMatchers(HttpMethod.PUT, "/api/v1/admin/permissions").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/management/discounts",
                "/api/v1/staff/orders", "/api/v1/staff/orders/*").permitAll();
        auth.requestMatchers(HttpMethod.POST, "/api/v1/management/discounts").permitAll();
        auth.requestMatchers(HttpMethod.PATCH, "/api/v1/management/discounts/*").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/management/customers").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/management/favorites").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/staff/refunds",
                "/api/v1/staff/refunds/*").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/staff/returns",
                "/api/v1/staff/returns/*").permitAll();
        auth.requestMatchers(HttpMethod.POST, "/api/v1/staff/returns",
                "/api/v1/warehouse/returns/*/finish-inspection").permitAll();
        auth.requestMatchers(HttpMethod.PUT, "/api/v1/warehouse/returns/*/inspections/*").permitAll();
    }

    private static void authorizeCatalogRoutes(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        auth.requestMatchers(HttpMethod.POST, "/api/v1/management/categories", "/api/v1/management/products",
                "/api/v1/management/products/*/variants", "/api/v1/management/products/*/images",
                "/api/v1/management/variants/*/images").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/management/images").permitAll();
        auth.requestMatchers(HttpMethod.PATCH, "/api/v1/management/categories/*", "/api/v1/management/products/*",
                "/api/v1/management/variants/*", "/api/v1/management/images/*").permitAll();
        auth.requestMatchers(HttpMethod.PUT, "/api/v1/management/variants/*/attributes").permitAll();
        auth.requestMatchers(HttpMethod.DELETE, "/api/v1/management/images/*").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/categories").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/variants/{variantId}").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/products/{productId}",
                "/api/v1/products").permitAll();
    }

    private static void authorizeWarehouseRoutes(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        auth.requestMatchers(HttpMethod.GET, "/api/v1/warehouse/suppliers",
                "/api/v1/warehouse/receipts", "/api/v1/warehouse/devices",
                "/api/v1/warehouse/inventory", "/api/v1/warehouse/inventory/movements",
                "/api/v1/warehouse/receipts/*", "/api/v1/warehouse/devices/*/history").permitAll();
        auth.requestMatchers(HttpMethod.POST, "/api/v1/warehouse/suppliers",
                "/api/v1/warehouse/receipts", "/api/v1/warehouse/receipts/*/cancel-draft",
                "/api/v1/warehouse/receipts/*/confirm", "/api/v1/warehouse/receipts/*/void",
                "/api/v1/warehouse/orders/*/assign-imei").permitAll();
        auth.requestMatchers(HttpMethod.PUT, "/api/v1/warehouse/receipts/*/items",
                "/api/v1/warehouse/receipts/*/items/*/imeis").permitAll();
    }

    private static void authorizeCommerceAndCommunityRoutes(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        auth.requestMatchers(HttpMethod.POST, "/api/v1/discounts/validate",
                "/api/v1/checkout/preview").permitAll();
        auth.requestMatchers(HttpMethod.POST, "/api/v1/orders", "/api/v1/pos/orders",
                "/api/v1/staff/orders/*/confirm").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/me/orders",
                "/api/v1/me/orders/*", "/api/v1/me/tier").permitAll();
        auth.requestMatchers(HttpMethod.POST, "/api/v1/me/orders/*/cancel",
                "/api/v1/staff/orders/*/cancel",
                "/api/v1/me/orders/*/report-bank-transfer").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/payments/reconciliation-queue",
                "/api/v1/orders/*/payments", "/api/v1/payments/*",
                "/api/v1/fulfillment/queues").permitAll();
        auth.requestMatchers(HttpMethod.POST, "/api/v1/fulfillment/orders/*/prepare",
                "/api/v1/fulfillment/orders/*/ready-for-pickup",
                "/api/v1/fulfillment/orders/*/pickup-handover",
                "/api/v1/fulfillment/orders/*/handover",
                "/api/v1/fulfillment/orders/*/confirm-delivery",
                "/api/v1/fulfillment/orders/*/mark-delivery-failed",
                "/api/v1/fulfillment/orders/*/receive-failed-shipment").permitAll();
        auth.requestMatchers(HttpMethod.GET, "/api/v1/me/cart", "/api/v1/me/favorites",
                "/api/v1/products/*/reviews", "/api/v1/management/reviews").permitAll();
        // Cart mutation routes have controller-level bearer/session/role checks; CSRF remains enabled.
        auth.requestMatchers(HttpMethod.PUT, "/api/v1/me/cart/items/*").permitAll();
        auth.requestMatchers(HttpMethod.DELETE, "/api/v1/me/cart/items/*").permitAll();
        auth.requestMatchers(HttpMethod.PUT, "/api/v1/me/favorites/*").permitAll();
        auth.requestMatchers(HttpMethod.DELETE, "/api/v1/me/favorites/*").permitAll();
        auth.requestMatchers(HttpMethod.POST, "/api/v1/me/reviews",
                "/api/v1/management/reviews/*/approve",
                "/api/v1/management/reviews/*/reject").permitAll();
        auth.requestMatchers(HttpMethod.PATCH, "/api/v1/me/reviews/*").permitAll();
    }
}
