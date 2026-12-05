package cyberphone.com.config;

import cyberphone.com.account.entity.UserRole;
import cyberphone.com.account.repository.UserRoleRepository;
import cyberphone.com.warehouse.repository.*;
import cyberphone.com.warehouse.repository.adapter.JpaWarehouseReadOnlyCandidateSource;
import cyberphone.com.warehouse.service.WarehouseReadOnlyCandidateService;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** B09/B10 read-only composition; role is checked against CURRENT database state. */
@Configuration
public class WarehouseReadOnlyConfiguration {
    @Bean
    public WarehouseReadOnlyCandidateService warehouseReadOnlyCandidateService(
        UserRoleRepository roles, SupplierRepository suppliers, StockReceiptRepository receipts,
        DeviceUnitRepository devices, InventoryBalanceRepository inventory) {
        WarehouseReadOnlyCandidateService.Authorizer permission = principal -> {
            List<UserRole> current = roles.findAllByUserId(principal.userId());
            if (current == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
            boolean allowed=current.stream().anyMatch(assignment -> assignment!=null
                && assignment.getRoleIdRef()!=null
                && List.of("ADMIN","MANAGER","WAREHOUSE").contains(assignment.getRoleIdRef().getCode()));
            if (!allowed) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        };
        return new WarehouseReadOnlyCandidateService(permission,
            new JpaWarehouseReadOnlyCandidateSource(suppliers,receipts,devices,inventory));
    }
}
