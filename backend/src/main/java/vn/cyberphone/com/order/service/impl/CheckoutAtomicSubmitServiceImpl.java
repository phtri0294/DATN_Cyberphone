package cyberphone.com.order.service.impl;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.order.service.CheckoutTransactionBeanNames;
import cyberphone.com.order.dto.CheckoutQuote;
import cyberphone.com.order.service.CheckoutAtomicStore;
import cyberphone.com.order.service.CheckoutAtomicSubmitService;
import cyberphone.com.order.service.CheckoutQuotePolicy;
import cyberphone.com.order.service.CheckoutQuoteSource;
import cyberphone.com.order.service.CheckoutSubmissionGuard;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.security.integration.AccessRequestGate;

/** CODE0036: ONE OUTER transactional service. DO NOT invoke guard and commit in separate transactions.
 * The DB unique(request_key) is the final duplicate-writer fence; a conflicting insert
 * must ROLLBACK, then be resolved only in a SEPARATE transaction (no auto-retry here).
 * No outbound bank call, HTTP exposure, or payment success assertion.
 */
public class CheckoutAtomicSubmitServiceImpl implements CheckoutAtomicSubmitService {
    private final CheckoutSubmissionGuard guard;
    private final CheckoutQuoteSource authoritativePrices;
    private final CheckoutAtomicStore store;
    private final Clock clock;
    public CheckoutAtomicSubmitServiceImpl(CheckoutSubmissionGuard guard,
            CheckoutQuoteSource authoritativePrices, CheckoutAtomicStore store, Clock clock) {
        this.guard=Objects.requireNonNull(guard);
        this.authoritativePrices=Objects.requireNonNull(authoritativePrices);
        this.store=Objects.requireNonNull(store);
        this.clock=Objects.requireNonNull(clock);
    }
    @Override @Transactional(transactionManager = CheckoutTransactionBeanNames.MANAGER)
    public Result submit(AccessRequestGate.Principal principal, CheckoutWireRequest request) {
        Objects.requireNonNull(principal,"trusted principal");
        Objects.requireNonNull(request,"strict Checkout request");
        // Must fail BEFORE any lock if @Transactional was accidentally bypassed (self-invocation etc.).
        store.requireJoinedTransaction();
        CheckoutSubmissionGuard.Observation observed=guard.inspectLocked(principal,request);
        if (observed.stage()==CheckoutSubmissionGuard.Stage.REPLAY_EXISTING_ORDER)
            return new Result(Outcome.REPLAYED,observed.replay());
        if (observed.stage()!=CheckoutSubmissionGuard.Stage.NEEDS_AUTHORITATIVE_PRICE_AND_COMMIT)
            throw new IllegalStateException("unknown Checkout guard stage");
        List<Long> sortedVariants=observed.cart().stream().map(x->x.variantId()).toList();
        CheckoutQuoteSource.Inputs source=authoritativePrices.readLockedSortedVariants(
                sortedVariants,request.intent().couponCode());
        LocalDateTime serverNow=LocalDateTime.now(clock);
        CheckoutQuote quote=CheckoutQuotePolicy.calculate(request.intent(),source,serverNow);
        // Locks, quote, persistence and cart clear MUST all share the SAME outer transaction.
        return new Result(Outcome.CREATED,store.commitLocked(observed,request,quote,serverNow));
    }
}
