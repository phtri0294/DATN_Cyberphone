package cyberphone.com.config;


import cyberphone.com.cart.repository.adapter.JpaCurrentCustomerRoleChecker;
import cyberphone.com.catalog.repository.adapter.JpaPublicProductDetailSource;
import cyberphone.com.catalog.repository.adapter.JpaPublicProductListSource;
import cyberphone.com.cart.repository.adapter.JpaSelfCartReadSource;
import cyberphone.com.catalog.entity.ProductImage;
import cyberphone.com.catalog.service.PublicProductDetailService;
import cyberphone.com.catalog.service.PublicProductListService;
import cyberphone.com.account.entity.Role;
import cyberphone.com.cart.service.SelfCartReadService;
import cyberphone.com.cart.service.impl.SelfCartReadServiceImpl;
import cyberphone.com.catalog.service.TrustedPublicImageUrlPolicy;
import cyberphone.com.cart.repository.CartItemRepository;
import cyberphone.com.warehouse.repository.InventoryBalanceRepository;
import java.io.IOException;
import cyberphone.com.catalog.repository.adapter.JpaPublicVariantSource;
import cyberphone.com.catalog.service.PublicVariantService;
import cyberphone.com.catalog.repository.ProductRepository;
import cyberphone.com.catalog.repository.ProductImageRepository;
import cyberphone.com.catalog.repository.ProductVariantRepository;
import cyberphone.com.catalog.repository.VariantAttributeRepository;
import java.time.Clock;
import cyberphone.com.catalog.repository.CategoryRepository;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import cyberphone.com.account.repository.AuthSessionRepository;
import cyberphone.com.account.repository.UserRoleRepository;
import cyberphone.com.security.crypto.JwtRsaKeyRing;
import cyberphone.com.security.crypto.NimbusRs256JwtVerifier;
import cyberphone.com.security.integration.AccessRequestGate;
import cyberphone.com.security.integration.JpaJoinedSessionSnapshotProvider;
import cyberphone.com.security.integration.NimbusAccessTokenProofProvider;

/**
 * CODE0012 source-only bean wiring candidate: deliberately selects the joined
 * snapshot reader for /me, distinct from the legacy two-read @Service.
 * A Spring-managed SessionSnapshotProvider bean is necessary so that the
 * @Transactional advice on JpaJoinedSessionSnapshotProvider can apply.
 * This does NOT establish transaction snapshot semantics at SQL Server.
 * Actual Spring context startup / Hibernate / SQL Server / Nimbus NOT_RUN.
 */
@Configuration
public class MeCandidateWiring {
    /** CODE0021: separate Spring beans so read-only AOP advice can be applied.
     * Role check + cart read are NOT a single repeatable-read DB snapshot.
     */
    @Bean("jpaCartRoleChecker")
    public SelfCartReadService.CustomerRoleChecker jpaCartRoleChecker(UserRoleRepository roles) {
        return new JpaCurrentCustomerRoleChecker(roles);
    }
    @Bean("jpaSelfCartSnapshotSource")
    public SelfCartReadService.SnapshotSource jpaSelfCartSnapshotSource(
            CartItemRepository carts, ProductVariantRepository variants, ProductRepository products,
            CategoryRepository categories, InventoryBalanceRepository balances) {
        return new JpaSelfCartReadSource(carts,variants,products,categories,balances);
    }
    @Bean
    public SelfCartReadService cartReadService(
            @Qualifier("jpaCartRoleChecker") SelfCartReadService.CustomerRoleChecker roles,
            @Qualifier("jpaSelfCartSnapshotSource") SelfCartReadService.SnapshotSource source) {
        return new SelfCartReadServiceImpl(roles,source,Clock.systemUTC());
    }


    /** CODE0024 RC-10: server-only userId + current CUSTOMER role + owner-scoped delete. */
    @Bean("jpaSelfCartDeleteSource")
    public cyberphone.com.cart.service.SelfCartDeleteService.OwnLineDeleter cartDeleteSource(
            CartItemRepository carts) {
        return new cyberphone.com.cart.repository.adapter.JpaSelfCartDeleteSource(carts);
    }
    @Bean
    public cyberphone.com.cart.service.SelfCartDeleteService selfCartDeleteService(
            @Qualifier("jpaCartWriteUserLocker") cyberphone.com.cart.service.CartUserWriteLock locker,
            @Qualifier("jpaCartRoleChecker") SelfCartReadService.CustomerRoleChecker role,
            @Qualifier("jpaSelfCartDeleteSource") cyberphone.com.cart.service.SelfCartDeleteService.OwnLineDeleter source) {
        return new cyberphone.com.cart.service.impl.SelfCartDeleteServiceImpl(locker,role,source);
    }
    /** CODE0024 RC-09: policy is wired ONLY for read-only preparation; no mutation enabled. */
    @Bean("jpaCartPutCatalogReader")
    public cyberphone.com.cart.service.SelfCartPutPreflightService.VariantStatusReader cartPutCatalogReader(
            ProductVariantRepository variants, ProductRepository products) {
        return new cyberphone.com.cart.repository.adapter.JpaSelfCartPutCatalogReader(variants,products);
    }
    @Bean
    public cyberphone.com.cart.service.SelfCartPutPreflightService cartPutPreflightService(
            @Qualifier("jpaCartRoleChecker") SelfCartReadService.CustomerRoleChecker role,
            @Qualifier("jpaCartPutCatalogReader") cyberphone.com.cart.service.SelfCartPutPreflightService.VariantStatusReader source) {
        return new cyberphone.com.cart.service.SelfCartPutPreflightService(role,source);
    }

    /** CODE0028 RC-09: cart writes share an owner row lock and transactional adapters. */
    @Bean("jpaCartWriteUserLocker")
    public cyberphone.com.cart.service.CartUserWriteLock cartWriteUserLocker(
            jakarta.persistence.EntityManager entityManager) {
        return new cyberphone.com.cart.repository.adapter.JpaCartUserWriteLock(entityManager);
    }
    @Bean("jpaCartPutWriter")
    public cyberphone.com.cart.service.SelfCartPutService.OwnLineUpserter cartPutWriter(
            CartItemRepository carts) {
        return new cyberphone.com.cart.repository.adapter.JpaSelfCartPutWriter(carts, Clock.systemUTC());
    }
    @Bean
    public cyberphone.com.cart.service.SelfCartPutService selfCartPutService(
            @Qualifier("jpaCartWriteUserLocker") cyberphone.com.cart.service.CartUserWriteLock locker,
            cyberphone.com.cart.service.SelfCartPutPreflightService preflight,
            @Qualifier("jpaCartPutWriter") cyberphone.com.cart.service.SelfCartPutService.OwnLineUpserter writer) {
        return new cyberphone.com.cart.service.impl.SelfCartPutServiceImpl(locker,preflight,writer);
    }

    /** CODE0032: dormant stock lock provider, not an order writer and not an HTTP API. */
    @Bean("jpaCheckoutStockLock")
    public cyberphone.com.order.service.CheckoutStockLock checkoutStockLock(
            jakarta.persistence.EntityManager manager) {
        return new cyberphone.com.order.repository.adapter.JpaCheckoutStockLock(manager);
    }

    /** CODE0033: owner-scoped read-only idempotency replay, NOT a Checkout writer or HTTP endpoint. */
    @Bean("jpaCheckoutReplayReader")
    public cyberphone.com.order.service.CheckoutReplayService.OwnerScopedReader checkoutReplayReader(
            cyberphone.com.order.repository.SalesOrderRepository orders) {
        return new cyberphone.com.order.repository.adapter.JpaCheckoutReplayReader(orders);
    }
    @Bean
    public cyberphone.com.order.service.CheckoutReplayService checkoutReplayService(
            @Qualifier("jpaCheckoutReplayReader") cyberphone.com.order.service.CheckoutReplayService.OwnerScopedReader reader) {
        return new cyberphone.com.order.service.impl.CheckoutReplayServiceImpl(reader);
    }

    /** CODE0037: lookup after an attempted order transaction has ENDED, never retry write.
     * The replay service is a separate @Transactional(readOnly=true) bean.
     */
    @Bean
    public cyberphone.com.order.service.CheckoutRecoveryTransactionGate checkoutRecoveryTransactionGate() {
        return new cyberphone.com.order.repository.adapter.SpringCheckoutRecoveryTransactionGate();
    }
    @Bean
    public cyberphone.com.order.service.CheckoutPostRollbackRecoveryService checkoutPostRollbackRecoveryService(
            cyberphone.com.order.service.CheckoutRecoveryTransactionGate gate,
            cyberphone.com.order.service.CheckoutReplayService replay) {
        return new cyberphone.com.order.service.impl.CheckoutPostRollbackRecoveryServiceImpl(gate,replay);
    }

    /** CODE0038: internal fail-closed duplicate-index bridge. Caller MUST wait for rollback.
     * The recovery service's transaction gate blocks reads inside a failed transaction.
     * No HTTP route or exception catch-all is enabled by this bean.
     */
    @Bean
    public cyberphone.com.order.service.CheckoutSqlServerUniqueRecoveryDispatcher checkoutSqlServerUniqueRecoveryDispatcher(
            cyberphone.com.order.service.CheckoutPostRollbackRecoveryService recovery) {
        return new cyberphone.com.order.service.CheckoutSqlServerUniqueRecoveryDispatcher(recovery);
    }

    /** CODE0050: optional INTERNAL post-transaction failure disposition; never a write retry,
     * never an HTTP endpoint, and MUST be invoked after the failed transaction ended.
     */
    @Bean
    public cyberphone.com.order.service.CheckoutPostTransactionDispositionService checkoutPostTransactionDispositionService(
            cyberphone.com.order.service.CheckoutSqlServerUniqueRecoveryDispatcher unique,
            cyberphone.com.order.service.CheckoutPostRollbackRecoveryService recovery) {
        return new cyberphone.com.order.service.CheckoutPostTransactionDispositionService(unique,recovery);
    }

    /** CODE0052: DORMANT internal programmatic outer transaction boundary.
     * It is NOT called by any REST controller; G4 NO-GO remains in force.
     * The submit bean joins this scope; commit errors are observed outside submit().
     */
    @Bean
    public cyberphone.com.order.service.CheckoutProgrammaticTransactionSupervisor.TransactionBoundary
    checkoutProgrammaticBoundary(
            @Qualifier(cyberphone.com.order.service.CheckoutTransactionBeanNames.MANAGER)
            org.springframework.transaction.PlatformTransactionManager transactionManager,
            @Qualifier(cyberphone.com.order.service.CheckoutTransactionBeanNames.ENTITY_MANAGER_FACTORY)
            jakarta.persistence.EntityManagerFactory entityManagerFactory,
            cyberphone.com.order.service.CheckoutAtomicSubmitService springManagedSubmitter) {
        // CODE0054: explicit JpaTransactionManager + EMF identity; fail closed on mismatch.
        // No extra HTTP endpoint and no schema change.
        return new cyberphone.com.order.repository.adapter.SpringCheckoutProgrammaticBoundary(
                transactionManager,
                new cyberphone.com.order.repository.adapter.SpringCheckoutJpaTransactionAffinityGate(
                        transactionManager, entityManagerFactory),
                new cyberphone.com.order.repository.adapter.SpringCheckoutMethodAdvisabilityGate(
                        springManagedSubmitter));
    }
    @Bean
    public cyberphone.com.order.service.CheckoutProgrammaticTransactionSupervisor
    checkoutProgrammaticTransactionSupervisor(
            cyberphone.com.order.service.CheckoutProgrammaticTransactionSupervisor.TransactionBoundary boundary,
            cyberphone.com.order.service.CheckoutAtomicSubmitService submitter,
            cyberphone.com.order.service.CheckoutPostTransactionDispositionService recovery,
            cyberphone.com.order.service.CheckoutRecoveryTransactionGate gate) {
        return new cyberphone.com.order.service.CheckoutProgrammaticTransactionSupervisor(
                boundary, submitter, recovery, gate);
    }

    /** CODE0035: dormant server-side quote reader; NOT a checkout transaction coordinator.
     * Never call AFTER CheckoutSubmissionGuard.inspectLocked returns and releases locks.
     */
    @Bean("jpaCheckoutQuoteSource")
    public cyberphone.com.order.service.CheckoutQuoteSource checkoutQuoteSource(
            jakarta.persistence.EntityManager manager,
            cyberphone.com.discount.repository.DiscountRepository discounts) {
        return new cyberphone.com.order.repository.adapter.JpaCheckoutQuoteSource(manager, discounts);
    }

    /** CODE0036: atomic checkout persistence CANDIDATE; no HTTP endpoint and G4 NO-GO. */
    @Bean("jpaCheckoutAtomicStore")
    public cyberphone.com.order.service.CheckoutAtomicStore checkoutAtomicStore(
            jakarta.persistence.EntityManager manager,
            cyberphone.com.cart.repository.CartItemRepository carts,
            cyberphone.com.account.repository.CustomerRepository customers) {
        return new cyberphone.com.order.repository.adapter.JpaCheckoutAtomicStore(manager,carts,customers);
    }
    @Bean
    public cyberphone.com.order.service.CheckoutAtomicSubmitService checkoutAtomicSubmitService(
            cyberphone.com.order.service.CheckoutSubmissionGuard guard,
            @Qualifier("jpaCheckoutQuoteSource") cyberphone.com.order.service.CheckoutQuoteSource quote,
            @Qualifier("jpaCheckoutAtomicStore") cyberphone.com.order.service.CheckoutAtomicStore store) {
        return new cyberphone.com.order.service.impl.CheckoutAtomicSubmitServiceImpl(
                guard,quote,store,Clock.systemUTC());
    }

    /** CODE0034: INTERNAL lock+validate only, deliberately no Checkout HTTP or persistence writer. */
    @Bean("jpaCheckoutOwnedCartReader")
    public cyberphone.com.order.service.CheckoutSubmissionGuard.OwnCartReader checkoutOwnedCartReader(
            cyberphone.com.cart.repository.CartItemRepository carts) {
        return new cyberphone.com.order.repository.adapter.JpaCheckoutOwnedCartReader(carts);
    }
    @Bean
    public cyberphone.com.order.service.CheckoutSubmissionGuard checkoutSubmissionGuard(
            @Qualifier("jpaCartWriteUserLocker") cyberphone.com.cart.service.CartUserWriteLock locker,
            @Qualifier("jpaCartRoleChecker") cyberphone.com.cart.service.SelfCartReadService.CustomerRoleChecker roles,
            cyberphone.com.order.service.CheckoutReplayService replay,
            @Qualifier("jpaCheckoutOwnedCartReader") cyberphone.com.order.service.CheckoutSubmissionGuard.OwnCartReader ownCart,
            @Qualifier("jpaCheckoutStockLock") cyberphone.com.order.service.CheckoutStockLock stock) {
        return new cyberphone.com.order.service.impl.CheckoutSubmissionGuardImpl(
                locker, roles, replay, ownCart, stock);
    }

    /** CODE0031: INTERNAL read-only Checkout readiness; not an order submission. */
    @Bean
    public cyberphone.com.order.service.SelfCheckoutReadinessService selfCheckoutReadinessService(
            cyberphone.com.cart.service.SelfCartReadService ownCart) {
        return new cyberphone.com.order.service.impl.SelfCheckoutReadinessServiceImpl(ownCart);
    }

    @Bean
    public JwtRsaKeyRing jwtRsaKeyRing(
            @Value("${cyberphone.jwt.access.kid}") String accessKid,
            @Value("${cyberphone.jwt.refresh.kid}") String refreshKid,
            @Value("${cyberphone.jwt.access.public-key-file}") String accessPem,
            @Value("${cyberphone.jwt.refresh.public-key-file}") String refreshPem)
            throws IOException, GeneralSecurityException {
        return new JwtRsaKeyRing(
                Map.of(accessKid, TrustedRsaPemLoader.loadPublicKey(Path.of(accessPem))),
                Map.of(refreshKid, TrustedRsaPemLoader.loadPublicKey(Path.of(refreshPem))));
    }

    @Bean
    public NimbusRs256JwtVerifier nimbusRs256JwtVerifier(
            JwtRsaKeyRing ring,
            @Value("${cyberphone.jwt.issuer}") String issuer,
            @Value("${cyberphone.jwt.audience}") String audience) {
        return new NimbusRs256JwtVerifier(ring, issuer, audience);
    }

    @Bean("joinedSessionSnapshotProvider")
    public AccessRequestGate.SessionSnapshotProvider joinedSessionSnapshotProvider(
            AuthSessionRepository sessions) {
        return new JpaJoinedSessionSnapshotProvider(sessions);
    }

    @Bean
    public AccessRequestGate accessRequestGate(
            NimbusRs256JwtVerifier jwt,
            @Qualifier("joinedSessionSnapshotProvider") AccessRequestGate.SessionSnapshotProvider snapshots,
            @Value("${cyberphone.jwt.issuer}") String issuer,
            @Value("${cyberphone.jwt.audience}") String audience) {
        return new AccessRequestGate(new NimbusAccessTokenProofProvider(jwt), snapshots, issuer, audience);
    }

    /** Empty approved-host list is safe: no unverified ProductImage URLs escape. */
    @Bean
    public TrustedPublicImageUrlPolicy trustedPublicImageUrlPolicy(
            @Value("${cyberphone.catalog.trusted-image-hosts:}") String hosts) {
        return new TrustedPublicImageUrlPolicy(hosts);
    }
    @Bean("jpaPublicProductDetailSource")
    public PublicProductDetailService.SnapshotSource publicProductDetailSource(
            ProductRepository products, ProductVariantRepository variants,
            CategoryRepository categories, ProductImageRepository images) {
        return new JpaPublicProductDetailSource(products, variants, categories, images);
    }
    @Bean
    public PublicProductDetailService publicProductDetailService(
            @Qualifier("jpaPublicProductDetailSource") PublicProductDetailService.SnapshotSource source,
            TrustedPublicImageUrlPolicy images) {
        return new PublicProductDetailService(source, images, Clock.systemUTC());
    }
    @Bean("jpaPublicProductListSource")
    public PublicProductListService.SnapshotSource publicProductListSource(
            ProductRepository products,CategoryRepository categories,
            ProductVariantRepository variants,ProductImageRepository images){
        return new JpaPublicProductListSource(products,categories,variants,images);
    }
    @Bean
    public PublicProductListService publicProductListService(
            @Qualifier("jpaPublicProductListSource") PublicProductListService.SnapshotSource source,
            TrustedPublicImageUrlPolicy trustedImages){
        return new PublicProductListService(source,trustedImages,Clock.systemUTC());
    }
    @Bean("jpaPublicVariantSource")
    public PublicVariantService.SnapshotSource publicVariantSource(
            ProductVariantRepository variants, ProductRepository products,
            CategoryRepository categories, VariantAttributeRepository attributes) {
        return new JpaPublicVariantSource(variants,products,categories,attributes);
    }
    @Bean
    public PublicVariantService publicVariantService(
            @Qualifier("jpaPublicVariantSource") PublicVariantService.SnapshotSource source) {
        return new PublicVariantService(source,Clock.systemUTC());
    }
}
