package cyberphone.com.catalog.entity.id;

import java.io.Serializable;
import java.util.Objects;

public class VariantAttributeId implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long variantId;
    private String attributeCode;

    public VariantAttributeId() {}

    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }

    public String getAttributeCode() { return attributeCode; }
    public void setAttributeCode(String attributeCode) { this.attributeCode = attributeCode; }

    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof VariantAttributeId other)) return false;
        return Objects.equals(variantId, other.variantId) && Objects.equals(attributeCode, other.attributeCode);
    }
    @Override public int hashCode() { return Objects.hash(variantId, attributeCode); }
}
