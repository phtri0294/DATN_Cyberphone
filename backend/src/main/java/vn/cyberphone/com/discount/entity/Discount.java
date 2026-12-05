package cyberphone.com.discount.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table Discount.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "Discount")
public class Discount {
    public Discount() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "code", nullable = false, length = 60, columnDefinition = "VARCHAR(60)")
    private String code;

    @Column(name = "name", nullable = false, length = 150, columnDefinition = "NVARCHAR(150)")
    private String name;

    @Column(name = "discount_type", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String discountType;

    @Column(name = "discount_value", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal discountValue;

    @Column(name = "max_discount", nullable = true, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal maxDiscount;

    @Column(name = "min_merchandise_amount", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal minMerchandiseAmount = BigDecimal.ZERO;

    @Column(name = "usage_limit", nullable = true, columnDefinition = "INT")
    private Integer usageLimit;

    @Column(name = "usage_count", nullable = false, columnDefinition = "INT")
    private Integer usageCount = 0;

    @Column(name = "start_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime endAt;

    @Column(name = "status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String status;

    @Version
    @Column(name = "version", nullable = false, columnDefinition = "INT")
    private Integer version = 0;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDiscountType() { return discountType; }
    public void setDiscountType(String discountType) { this.discountType = discountType; }

    public BigDecimal getDiscountValue() { return discountValue; }
    public void setDiscountValue(BigDecimal discountValue) { this.discountValue = discountValue; }

    public BigDecimal getMaxDiscount() { return maxDiscount; }
    public void setMaxDiscount(BigDecimal maxDiscount) { this.maxDiscount = maxDiscount; }

    public BigDecimal getMinMerchandiseAmount() { return minMerchandiseAmount; }
    public void setMinMerchandiseAmount(BigDecimal minMerchandiseAmount) { this.minMerchandiseAmount = minMerchandiseAmount; }

    public Integer getUsageLimit() { return usageLimit; }
    public void setUsageLimit(Integer usageLimit) { this.usageLimit = usageLimit; }

    public Integer getUsageCount() { return usageCount; }
    public void setUsageCount(Integer usageCount) { this.usageCount = usageCount; }

    public LocalDateTime getStartAt() { return startAt; }
    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }

    public LocalDateTime getEndAt() { return endAt; }
    public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

}
