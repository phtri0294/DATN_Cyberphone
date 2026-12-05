package cyberphone.com.account.entity;

import jakarta.persistence.*;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table Role.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "Role")
public class Role {
    protected Role() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "code", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String code;

    @Column(name = "name", nullable = false, length = 100, columnDefinition = "NVARCHAR(100)")
    private String name;

    @Column(name = "description", nullable = true, length = 255, columnDefinition = "NVARCHAR(255)")
    private String description;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

}
