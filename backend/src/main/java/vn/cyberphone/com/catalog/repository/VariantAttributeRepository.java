package cyberphone.com.catalog.repository;

import cyberphone.com.catalog.entity.VariantAttribute;
import cyberphone.com.catalog.entity.id.VariantAttributeId;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface VariantAttributeRepository extends JpaRepository<VariantAttribute, VariantAttributeId> {
    java.util.List<VariantAttribute> findAllByVariantId(Long variantId);
    void deleteByVariantId(Long variantId);
}
