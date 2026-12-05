package cyberphone.com.common.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Explicit SQL Server sequence keys: V3.6 tables use BIGINT without IDENTITY. */
@Component
public final class IdSequence {
    public enum Table { APP_USER, CUSTOMER, AUTH_SESSION, CATEGORY, PRODUCT, VARIANT, IMAGE, DISCOUNT, SUPPLIER, STOCK_RECEIPT, STOCK_RECEIPT_ITEM, DEVICE_UNIT, STOCK_RECEIPT_DEVICE, PAYMENT_TRANSACTION }
    private final JdbcTemplate jdbc;
    public IdSequence(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public long next(Table table) {
        // Fixed server constants only; NEVER construct SQL from request input.
        String sequence = switch(table) {
            case APP_USER -> "Seq_AppUser_Id";
            case CUSTOMER -> "Seq_Customer_Id";
            case AUTH_SESSION -> "Seq_AuthSession_Id";
            case CATEGORY -> "Seq_Category_Id";
            case PRODUCT -> "Seq_Product_Id";
            case VARIANT -> "Seq_ProductVariant_Id";
            case IMAGE -> "Seq_ProductImage_Id";
            case DISCOUNT -> "Seq_Discount_Id";
            case SUPPLIER -> "Seq_Supplier_Id";
            case STOCK_RECEIPT -> "Seq_StockReceipt_Id";
            case STOCK_RECEIPT_ITEM -> "Seq_StockReceiptItem_Id";
            case DEVICE_UNIT -> "Seq_DeviceUnit_Id";
            case STOCK_RECEIPT_DEVICE -> "Seq_StockReceiptDevice_Id";
            case PAYMENT_TRANSACTION -> "Seq_PaymentTransaction_Id";
        };
        Long next = jdbc.queryForObject("SELECT NEXT VALUE FOR dbo."+sequence, Long.class);
        if (next == null || next <= 0) throw new IllegalStateException("invalid SQL sequence value");
        return next;
    }
}
