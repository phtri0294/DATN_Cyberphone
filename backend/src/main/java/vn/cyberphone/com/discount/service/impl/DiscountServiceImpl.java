package cyberphone.com.discount.service.impl;

import cyberphone.com.common.service.IdSequence;
import cyberphone.com.discount.entity.Discount;
import cyberphone.com.discount.repository.DiscountRepository;
import cyberphone.com.discount.service.DiscountFormPolicy;
import cyberphone.com.discount.service.DiscountQuoteEvaluationPolicy;
import cyberphone.com.discount.service.DiscountService;
import cyberphone.com.order.dto.CheckoutCouponSnapshot;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** CODE0074 B06 candidate; no coupon usage is incremented here. */
@Service
public class DiscountServiceImpl implements DiscountService {
    private final DiscountRepository discounts;
    private final IdSequence sequences;

    public DiscountServiceImpl(DiscountRepository discounts, IdSequence sequences) {
        this.discounts = discounts;
        this.sequences = sequences;
    }

    private static DiscountData data(Discount d) {
        return new DiscountData(d.getId(), d.getCode(), d.getName(), d.getDiscountType(),
                d.getDiscountValue(), d.getMaxDiscount(), d.getMinMerchandiseAmount(),
                d.getUsageLimit(), d.getUsageCount(), d.getStartAt(), d.getEndAt(), d.getStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DiscountData> list(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return discounts.findAll(PageRequest.of(page, size, Sort.by("id"))).map(DiscountServiceImpl::data);
    }

    @Override
    @Transactional
    public DiscountData create(DiscountFormPolicy.Input input) {
        DiscountFormPolicy.Input form = form(input);
        if (discounts.findByCode(form.code()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        Discount d = new Discount();
        d.setId(sequences.next(IdSequence.Table.DISCOUNT));
        apply(d, form);
        d.setUsageCount(0);
        d.setVersion(0);
        d.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        d.setUpdatedAt(d.getCreatedAt());
        return data(discounts.saveAndFlush(d));
    }

    @Override
    @Transactional
    public DiscountData update(long id, DiscountFormPolicy.Input input) {
        if (id <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (input == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Discount d = discounts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        DiscountFormPolicy.Input form = form(new DiscountFormPolicy.Input(
                input.code() != null ? input.code() : d.getCode(),
                input.name() != null ? input.name() : d.getName(),
                input.discountType() != null ? input.discountType() : d.getDiscountType(),
                input.discountValue() != null ? input.discountValue() : d.getDiscountValue(),
                input.maxDiscount() != null ? input.maxDiscount() : d.getMaxDiscount(),
                input.minMerchandiseAmount() != null ? input.minMerchandiseAmount() : d.getMinMerchandiseAmount(),
                input.usageLimit() != null ? input.usageLimit() : d.getUsageLimit(),
                input.startAt() != null ? input.startAt() : d.getStartAt(),
                input.endAt() != null ? input.endAt() : d.getEndAt(),
                input.status() != null ? input.status() : d.getStatus()));
        if (!d.getCode().equals(form.code())) throw new ResponseStatusException(HttpStatus.CONFLICT);
        if (d.getUsageCount() == null || d.getUsageCount() < 0
                || (form.usageLimit() != null && form.usageLimit() < d.getUsageCount()))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        apply(d, form);
        d.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        return data(discounts.saveAndFlush(d));
    }

    @Override
    @Transactional(readOnly = true)
    public CouponCheck validate(String code, BigDecimal amount) {
        if (code == null || !code.matches("[A-Z0-9_-]{1,60}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        try {
            DiscountFormPolicy.validateMerchandise(amount);
        } catch (IllegalArgumentException bad) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Discount d = discounts.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (d.getId() == null || d.getVersion() == null || d.getUsageCount() == null)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        CheckoutCouponSnapshot snapshot = new CheckoutCouponSnapshot(d.getId(), d.getCode(), d.getStatus(),
                d.getDiscountType(), d.getDiscountValue(), d.getMaxDiscount(), d.getMinMerchandiseAmount(),
                d.getUsageLimit(), d.getUsageCount(), d.getVersion(), d.getStartAt(), d.getEndAt());
        try {
            BigDecimal reduction = DiscountQuoteEvaluationPolicy.calculate(code, snapshot, amount,
                    LocalDateTime.now(ZoneOffset.UTC));
            return new CouponCheck(code, amount, reduction, amount.subtract(reduction));
        } catch (IllegalStateException rejected) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    private static DiscountFormPolicy.Input form(DiscountFormPolicy.Input input) {
        try {
            return DiscountFormPolicy.validate(input);
        } catch (IllegalArgumentException rejected) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    private static void apply(Discount d, DiscountFormPolicy.Input form) {
        d.setCode(form.code());
        d.setName(form.name().strip());
        d.setDiscountType(form.discountType());
        d.setDiscountValue(form.discountValue());
        d.setMaxDiscount(form.maxDiscount());
        d.setMinMerchandiseAmount(form.minMerchandiseAmount());
        d.setUsageLimit(form.usageLimit());
        d.setStartAt(form.startAt());
        d.setEndAt(form.endAt());
        d.setStatus(form.status());
    }
}
