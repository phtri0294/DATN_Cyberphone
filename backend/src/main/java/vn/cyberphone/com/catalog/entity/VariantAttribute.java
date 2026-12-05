package cyberphone.com.catalog.entity;

import jakarta.persistence.*;
import cyberphone.com.catalog.entity.id.VariantAttributeId;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table VariantAttribute.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "VariantAttribute")
@IdClass(VariantAttributeId.class)
public class VariantAttribute {
    public VariantAttribute() {}

    @Id
    @Column(name = "variant_id", nullable = false, columnDefinition = "BIGINT")
    private Long variantId;

    @Id
    @Column(name = "attribute_code", nullable = false, length = 50, columnDefinition = "VARCHAR(50)")
    private String attributeCode;

    @Column(name = "attribute_value", nullable = false, length = 150, columnDefinition = "NVARCHAR(150)")
    private String attributeValue;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private ProductVariant variantIdRef;

    public static VariantAttribute create(Long variantId, String code, String value) {
        VariantAttribute attribute = new VariantAttribute();
        attribute.variantId = variantId;
        attribute.attributeCode = code;
        attribute.attributeValue = value;
        return attribute;
    }
    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }

    public String getAttributeCode() { return attributeCode; }
    public void setAttributeCode(String attributeCode) { this.attributeCode = attributeCode; }

    public String getAttributeValue() { return attributeValue; }
    public void setAttributeValue(String attributeValue) { this.attributeValue = attributeValue; }

    public ProductVariant getVariantIdRef() { return variantIdRef; }
}
