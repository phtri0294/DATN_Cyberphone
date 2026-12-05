package cyberphone.com.warehouse.service;

import cyberphone.com.common.service.IdSequence;
import cyberphone.com.common.service.IdSequence.Table;
import cyberphone.com.warehouse.entity.*;
import cyberphone.com.warehouse.repository.*;
import cyberphone.com.catalog.repository.ProductVariantRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** CODE0075: capstone administrative drafts. Disabled by default while Warehouse G3 is pending. */
@Service
public class WarehouseDraftService {
    public record SupplierInput(String code,String name,String phone,String email,String address) {}
    public record ReceiptInput(Long supplierId,String note) {}
    public record ItemInput(Long variantId,Integer quantity,BigDecimal unitCost) {}
    public record SupplierData(long id,String code,String name,String status) {}
    public record DraftData(long id,String code,String status) {}
    private final SupplierRepository suppliers;
    private final StockReceiptRepository receipts;
    private final StockReceiptItemRepository items;
    private final StockReceiptDeviceRepository links;
    private final ProductVariantRepository variants;
    private final IdSequence ids;
    private final boolean writesEnabled;
    public WarehouseDraftService(SupplierRepository suppliers, StockReceiptRepository receipts,
            StockReceiptItemRepository items,StockReceiptDeviceRepository links,
            ProductVariantRepository variants,IdSequence ids,
            @Value("${cyberphone.sprint3.warehouse-writes-enabled:false}") boolean writesEnabled) {
        this.suppliers=suppliers;this.receipts=receipts;this.items=items;this.links=links;
        this.variants=variants;this.ids=ids;this.writesEnabled=writesEnabled;
    }
    private void writable() {if(!writesEnabled)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
            "Warehouse writes pending G3 approval and SQL integration");}
    private static String string(String s,int max) {
        if(s==null||s.isBlank()||s.length()>max)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid required text");
        String result=s.strip();
        if(result.chars().anyMatch(Character::isISOControl))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid text");
        return result;
    }
    private static String optional(String s,int max) {return s==null||s.isBlank()?null:string(s,max);}
    private static void validId(Long id) {if(id==null||id<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid ID");}
    @Transactional
    public SupplierData createSupplier(SupplierInput input) {
        writable();if(input==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String code=string(input.code(),50);
        if(!code.matches("[A-Z0-9_-]{2,50}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid supplier code");
        if(suppliers.existsBySupplierCode(code))throw new ResponseStatusException(HttpStatus.CONFLICT,"supplier exists");
        Supplier supplier=new Supplier();supplier.setId(ids.next(Table.SUPPLIER));supplier.setSupplierCode(code);
        supplier.setName(string(input.name(),200));supplier.setPhone(optional(input.phone(),20));
        supplier.setEmail(optional(input.email(),254));supplier.setAddress(optional(input.address(),500));
        supplier.setStatus("ACTIVE");supplier.setCreatedAt(LocalDateTime.now());
        suppliers.saveAndFlush(supplier);
        return new SupplierData(supplier.getId(),supplier.getSupplierCode(),supplier.getName(),supplier.getStatus());
    }
    @Transactional
    public DraftData createReceipt(long currentUserId,ReceiptInput input) {
        writable();if(currentUserId<1||input==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        validId(input.supplierId());
        Supplier supplier=suppliers.findById(input.supplierId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"supplier not found"));
        if(!"ACTIVE".equals(supplier.getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"supplier inactive");
        long id=ids.next(Table.STOCK_RECEIPT);
        StockReceipt receipt=new StockReceipt();receipt.setId(id);receipt.setReceiptCode("NK-"+id);
        receipt.setSupplierId(input.supplierId());receipt.setStatus("DRAFT");receipt.setNote(optional(input.note(),500));
        receipt.setCreatedBy(currentUserId);LocalDateTime now=LocalDateTime.now();
        receipt.setCreatedAt(now);receipt.setUpdatedAt(now);receipts.saveAndFlush(receipt);
        return new DraftData(id,receipt.getReceiptCode(),receipt.getStatus());
    }
    @Transactional
    public DraftData cancelDraft(long receiptId) {
        writable();if(receiptId<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        StockReceipt receipt=lockedDraft(receiptId);
        var old=items.findByReceiptIdOrderByIdAsc(receiptId);
        // A draft with existing IMEI links must not be silently cancelled.
        if(!old.isEmpty() && !links.findByReceiptItemIdIn(old.stream().map(StockReceiptItem::getId).toList()).isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"remove IMEI links before cancellation");
        receipt.setStatus("CANCELLED");receipt.setUpdatedAt(LocalDateTime.now());
        receipts.saveAndFlush(receipt);
        return new DraftData(receipt.getId(),receipt.getReceiptCode(),receipt.getStatus());
    }
    @Transactional
    public DraftData replaceItems(long receiptId,List<ItemInput> input) {
        writable();if(receiptId<1||input==null||input.isEmpty()||input.size()>50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid item list");
        StockReceipt receipt=lockedDraft(receiptId);
        var old=items.findByReceiptIdOrderByIdAsc(receiptId);
        // Never orphan IMEI references when replacing lines.
        if(!old.isEmpty() && !links.findByReceiptItemIdIn(old.stream().map(StockReceiptItem::getId).toList()).isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"remove IMEI links before replacement");
        var seen=new HashSet<Long>();
        for(ItemInput line:input) {
            if(line==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            validId(line.variantId());
            if(!seen.add(line.variantId())||line.quantity()==null||line.quantity()<1||line.quantity()>200
                    ||line.unitCost()==null||line.unitCost().scale()>2||line.unitCost().signum()<0
                    ||line.unitCost().compareTo(new BigDecimal("99999999999999999.99"))>0)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid receipt line");
            if(!variants.existsById(line.variantId()))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"variant not found");
        }
        items.deleteAllInBatch(old);
        for(ItemInput line:input) {
            StockReceiptItem item=new StockReceiptItem();item.setId(ids.next(Table.STOCK_RECEIPT_ITEM));
            item.setReceiptId(receiptId);item.setVariantId(line.variantId());
            item.setQuantity(line.quantity());item.setUnitCost(line.unitCost());items.save(item);
        }
        receipt.setUpdatedAt(LocalDateTime.now());receipts.save(receipt);items.flush();
        return new DraftData(receipt.getId(),receipt.getReceiptCode(),receipt.getStatus());
    }
    private StockReceipt lockedDraft(long id) {
        StockReceipt receipt=receipts.findTopById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"receipt not found"));
        if(!"DRAFT".equals(receipt.getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"receipt not editable");
        return receipt;
    }
}
