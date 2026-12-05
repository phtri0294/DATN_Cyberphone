package cyberphone.com.warehouse.service;

import cyberphone.com.warehouse.entity.*;
import cyberphone.com.warehouse.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** CODE0075 B09/B10: DTO-only warehouse details. Never returns JPA entities or mutates stock. */
@Service
public class WarehouseDetailReadService {
    public record MovementData(long id,long variantId,Long deviceUnitId,String type,int onHandDelta,
            int reservedDelta,String eventKey,LocalDateTime createdAt) {}
    public record ReceiptItemData(long id,long variantId,int quantity,BigDecimal unitCost) {}
    public record ReceiptDeviceData(long id,long receiptItemId,long deviceUnitId,String linkStatus) {}
    public record ReceiptDetail(long id,String code,long supplierId,String status,String note,
            LocalDateTime createdAt,List<ReceiptItemData> items,List<ReceiptDeviceData> devices) {}
    private final DeviceUnitRepository devices;
    private final InventoryMovementRepository movements;
    private final StockReceiptRepository receipts;
    private final StockReceiptItemRepository items;
    private final StockReceiptDeviceRepository links;
    public WarehouseDetailReadService(DeviceUnitRepository devices,InventoryMovementRepository movements,
            StockReceiptRepository receipts,StockReceiptItemRepository items,StockReceiptDeviceRepository links) {
        this.devices=devices;this.movements=movements;this.receipts=receipts;this.items=items;this.links=links;
    }
    private static void validId(long id) {if(id<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid ID");}
    private static PageRequest page(int number,int size) {
        if(number<1||number>10000||size<1||size>50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid page");
        return PageRequest.of(number-1,size,Sort.by(Sort.Direction.DESC,"id"));
    }
    private static MovementData view(InventoryMovement m) {return new MovementData(m.getId(),
            m.getVariantId(),m.getDeviceUnitId(),m.getMovementType(),m.getOnHandDelta(),
            m.getReservedDelta(),m.getEventKey(),m.getCreatedAt());}
    @Transactional(readOnly=true)
    public Page<MovementData> movementPage(int number,int size,Long variantId) {
        var request=page(number,size);
        if(variantId!=null) {validId(variantId);return movements.findByVariantId(variantId,request).map(WarehouseDetailReadService::view);}
        return movements.findAll(request).map(WarehouseDetailReadService::view);
    }
    @Transactional(readOnly=true)
    public Page<MovementData> deviceHistory(long deviceId,int number,int size) {
        validId(deviceId);
        if(!devices.existsById(deviceId))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"device not found");
        return movements.findByDeviceUnitId(deviceId,page(number,size)).map(WarehouseDetailReadService::view);
    }
    @Transactional(readOnly=true)
    public ReceiptDetail receipt(long receiptId) {
        validId(receiptId);
        var rec=receipts.findById(receiptId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"receipt not found"));
        var listed=items.findByReceiptIdOrderByIdAsc(receiptId);
        List<ReceiptItemData> itemData=listed.stream().map(x->new ReceiptItemData(
                x.getId(),x.getVariantId(),x.getQuantity(),x.getUnitCost())).toList();
        Set<Long> itemIds=listed.stream().map(StockReceiptItem::getId).collect(Collectors.toSet());
        List<ReceiptDeviceData> deviceData=itemIds.isEmpty()?List.of():links.findByReceiptItemIdIn(itemIds).stream()
                .map(x->new ReceiptDeviceData(x.getId(),x.getReceiptItemId(),x.getDeviceUnitId(),x.getLinkStatus())).toList();
        return new ReceiptDetail(rec.getId(),rec.getReceiptCode(),rec.getSupplierId(),rec.getStatus(),
                rec.getNote(),rec.getCreatedAt(),itemData,deviceData);
    }
}
