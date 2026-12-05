/* CyberPhone_DATN — SQL Server DEV schema (28-table candidate, NOT production).
   DANGER: resetting EXISTING Cyberphone_DATN_CODE0083 permanently removes ALL data.
   Default RESET_EXISTING_DEV_DATABASE=0 prevents destructive rerun.
   To intentionally start from scratch: BACK UP your DEV data, disconnect users,
   set the flag to 1 below for THIS ONE RUN, then set it back to 0 immediately.
   Only the database named Cyberphone_DATN_CODE0083 is eligible for deletion. TEST is separate.
   SQL Server runtime execution/DDL integration has NOT been verified in this package.
*/
USE [master];
GO
EXEC sys.sp_set_session_context @key=N'CyberPhoneDatnDevSetupAuthorized', @value=0;
DECLARE @RESET_EXISTING_DEV_DATABASE bit = 0; -- SET TO 1 ONLY FOR AN INTENTIONAL, DESTRUCTIVE DEV RESET
IF DB_ID(N'Cyberphone_DATN_CODE0083') IS NOT NULL
BEGIN
    IF @RESET_EXISTING_DEV_DATABASE <> 1
        THROW 51010, 'Cyberphone_DATN_CODE0083 already exists. STOP. Back up and set RESET_EXISTING_DEV_DATABASE=1 only if you intend to ERASE its contents.', 1;
    ALTER DATABASE [Cyberphone_DATN_CODE0083] SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE [Cyberphone_DATN_CODE0083];
END;
IF DB_ID(N'Cyberphone_DATN_CODE0083') IS NULL
    EXEC(N'CREATE DATABASE [Cyberphone_DATN_CODE0083]');
EXEC sys.sp_set_session_context @key=N'CyberPhoneDatnDevSetupAuthorized', @value=1;
GO
USE [Cyberphone_DATN_CODE0083];
GO
-- Refuse to run schema batches after failed/unauthorized reset in SSMS F5.
IF COALESCE(TRY_CONVERT(int, SESSION_CONTEXT(N'CyberPhoneDatnDevSetupAuthorized')), 0) <> 1
    THROW 51011, 'DEV setup not authorized in this SSMS session; schema creation aborted.', 1;
SET NOCOUNT ON;
SET XACT_ABORT ON;
IF COALESCE(TRY_CONVERT(int, SESSION_CONTEXT(N'CyberPhoneDatnDevSetupAuthorized')),0) <> 1
    THROW 51011, 'DEV setup authorization missing; schema creation aborted.', 1;
IF DB_NAME() <> N'Cyberphone_DATN_CODE0083'
    THROW 51020, 'Refusing SQL DDL outside Cyberphone_DATN_CODE0083 database', 1;
IF SCHEMA_ID('dbo') IS NULL THROW 51021, 'dbo schema unavailable', 1;
IF OBJECT_ID(N'dbo.Seq_CartItem_Id',N'SO') IS NOT NULL THROW 51023,'Cart sequence already exists; no partial overwrite',1;
IF OBJECT_ID(N'dbo.Seq_SalesOrder_Id',N'SO') IS NOT NULL OR OBJECT_ID(N'dbo.Seq_OrderItem_Id',N'SO') IS NOT NULL
    THROW 51024,'Order ID sequence already exists; no partial overwrite',1;
IF OBJECT_ID(N'dbo.Seq_InventoryMovement_Id',N'SO') IS NOT NULL THROW 51025,'Movement sequence already exists',1;
IF EXISTS (SELECT 1 FROM sys.tables WHERE schema_id = SCHEMA_ID('dbo') AND name IN (
    N'AppUser',
    N'Role',
    N'UserRole',
    N'Customer',
    N'Category',
    N'Product',
    N'ProductVariant',
    N'VariantAttribute',
    N'ProductImage',
    N'CartItem',
    N'Discount',
    N'Supplier',
    N'StockReceipt',
    N'StockReceiptItem',
    N'StockReceiptDevice',
    N'DeviceUnit',
    N'InventoryBalance',
    N'InventoryMovement',
    N'SalesOrder',
    N'OrderItem',
    N'PaymentTransaction',
    N'Refund',
    N'ReturnRequest',
    N'ReturnInspection',
    N'ProductFavorite',
    N'ProductReview',
    N'AuditLog',
    N'AuthSession'
)) THROW 51022, 'Refusing to alter pre-existing V3.6 tables; use an empty database', 1;

BEGIN TRY
BEGIN TRANSACTION;

CREATE TABLE [dbo].[AppUser] (
    [id] BIGINT NOT NULL,
    [username] VARCHAR(60) NOT NULL,
    [email] VARCHAR(254) NOT NULL,
    [password_hash] VARCHAR(255) NOT NULL,
    [full_name] NVARCHAR(150) NOT NULL,
    [phone] VARCHAR(20) NULL,
    [status] VARCHAR(20) NOT NULL,
    [role_version] INT NOT NULL CONSTRAINT [DF_AppUser_role_version] DEFAULT (0),
    [reset_token_hash] VARCHAR(255) NULL,
    [reset_expires_at] DATETIME2(3) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_AppUser] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[Role] (
    [id] BIGINT NOT NULL,
    [code] VARCHAR(30) NOT NULL,
    [name] NVARCHAR(100) NOT NULL,
    [description] NVARCHAR(255) NULL,
    CONSTRAINT [PK_Role] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[UserRole] (
    [user_id] BIGINT NOT NULL,
    [role_id] BIGINT NOT NULL,
    [assigned_by] BIGINT NULL,
    [assigned_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_UserRole] PRIMARY KEY ([user_id], [role_id])
);

CREATE TABLE [dbo].[Customer] (
    [id] BIGINT NOT NULL,
    [user_id] BIGINT NULL,
    [full_name] NVARCHAR(150) NOT NULL,
    [phone] VARCHAR(20) NULL,
    [email] VARCHAR(254) NULL,
    [auto_tier] VARCHAR(20) NOT NULL CONSTRAINT [DF_Customer_auto_tier] DEFAULT ('NORMAL'),
    [manual_tier_override] VARCHAR(20) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_Customer] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[Category] (
    [id] BIGINT NOT NULL,
    [parent_id] BIGINT NULL,
    [name] NVARCHAR(120) NOT NULL,
    [slug] VARCHAR(150) NOT NULL,
    [status] VARCHAR(20) NOT NULL,
    [created_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_Category] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[Product] (
    [id] BIGINT NOT NULL,
    [category_id] BIGINT NOT NULL,
    [name] NVARCHAR(200) NOT NULL,
    [slug] VARCHAR(220) NOT NULL,
    [product_type] VARCHAR(20) NOT NULL,
    [brand_name] NVARCHAR(100) NOT NULL,
    [description] NVARCHAR(MAX) NULL,
    [status] VARCHAR(20) NOT NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_Product] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[ProductVariant] (
    [id] BIGINT NOT NULL,
    [product_id] BIGINT NOT NULL,
    [sku_code] VARCHAR(80) NOT NULL,
    [variant_name] NVARCHAR(200) NOT NULL,
    [variant_signature] VARCHAR(255) NOT NULL,
    [price] DECIMAL(19,2) NOT NULL,
    [sale_price] DECIMAL(19,2) NULL,
    [sale_start_at] DATETIME2(3) NULL,
    [sale_end_at] DATETIME2(3) NULL,
    [status] VARCHAR(20) NOT NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_ProductVariant] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[VariantAttribute] (
    [variant_id] BIGINT NOT NULL,
    [attribute_code] VARCHAR(50) NOT NULL,
    [attribute_value] NVARCHAR(150) NOT NULL,
    CONSTRAINT [PK_VariantAttribute] PRIMARY KEY ([variant_id], [attribute_code])
);

CREATE TABLE [dbo].[ProductImage] (
    [id] BIGINT NOT NULL,
    [product_id] BIGINT NOT NULL,
    [variant_id] BIGINT NULL,
    [image_url] NVARCHAR(1000) NOT NULL,
    [alt_text] NVARCHAR(255) NULL,
    [sort_order] INT NOT NULL CONSTRAINT [DF_ProductImage_sort_order] DEFAULT (0),
    [is_primary] BIT NOT NULL CONSTRAINT [DF_ProductImage_is_primary] DEFAULT (0),
    [created_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_ProductImage] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[CartItem] (
    [id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    [variant_id] BIGINT NOT NULL,
    [quantity] INT NOT NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_CartItem] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[Discount] (
    [id] BIGINT NOT NULL,
    [code] VARCHAR(60) NOT NULL,
    [name] NVARCHAR(150) NOT NULL,
    [discount_type] VARCHAR(20) NOT NULL,
    [discount_value] DECIMAL(19,2) NOT NULL,
    [max_discount] DECIMAL(19,2) NULL,
    [min_merchandise_amount] DECIMAL(19,2) NOT NULL CONSTRAINT [DF_Discount_min_merchandise_amount] DEFAULT (0),
    [usage_limit] INT NULL,
    [usage_count] INT NOT NULL CONSTRAINT [DF_Discount_usage_count] DEFAULT (0),
    [start_at] DATETIME2(3) NOT NULL,
    [end_at] DATETIME2(3) NOT NULL,
    [status] VARCHAR(20) NOT NULL,
    [version] INT NOT NULL CONSTRAINT [DF_Discount_version] DEFAULT (0),
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_Discount] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[Supplier] (
    [id] BIGINT NOT NULL,
    [supplier_code] VARCHAR(50) NOT NULL,
    [name] NVARCHAR(200) NOT NULL,
    [phone] VARCHAR(20) NULL,
    [email] VARCHAR(254) NULL,
    [address] NVARCHAR(500) NULL,
    [status] VARCHAR(20) NOT NULL,
    [created_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_Supplier] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[StockReceipt] (
    [id] BIGINT NOT NULL,
    [receipt_code] VARCHAR(50) NOT NULL,
    [supplier_id] BIGINT NOT NULL,
    [status] VARCHAR(20) NOT NULL,
    [note] NVARCHAR(500) NULL,
    [created_by] BIGINT NOT NULL,
    [confirmed_by] BIGINT NULL,
    [confirmed_at] DATETIME2(3) NULL,
    [void_approved_by] BIGINT NULL,
    [void_reason] NVARCHAR(500) NULL,
    [voided_at] DATETIME2(3) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_StockReceipt] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[StockReceiptItem] (
    [id] BIGINT NOT NULL,
    [receipt_id] BIGINT NOT NULL,
    [variant_id] BIGINT NOT NULL,
    [quantity] INT NOT NULL,
    [unit_cost] DECIMAL(19,2) NOT NULL,
    [note] NVARCHAR(255) NULL,
    CONSTRAINT [PK_StockReceiptItem] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[StockReceiptDevice] (
    [id] BIGINT NOT NULL,
    [receipt_item_id] BIGINT NOT NULL,
    [device_unit_id] BIGINT NOT NULL,
    [link_status] VARCHAR(20) NOT NULL,
    [linked_by] BIGINT NOT NULL,
    [linked_at] DATETIME2(3) NOT NULL,
    [confirmed_at] DATETIME2(3) NULL,
    [voided_at] DATETIME2(3) NULL,
    [note] NVARCHAR(500) NULL,
    CONSTRAINT [PK_StockReceiptDevice] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[DeviceUnit] (
    [id] BIGINT NOT NULL,
    [imei] VARCHAR(15) NOT NULL,
    [variant_id] BIGINT NOT NULL,
    [status] VARCHAR(30) NOT NULL,
    [condition_status] VARCHAR(20) NOT NULL,
    [condition_note] NVARCHAR(500) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_DeviceUnit] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[InventoryBalance] (
    [variant_id] BIGINT NOT NULL,
    [on_hand] INT NOT NULL CONSTRAINT [DF_InventoryBalance_on_hand] DEFAULT (0),
    [reserved] INT NOT NULL CONSTRAINT [DF_InventoryBalance_reserved] DEFAULT (0),
    [version] INT NOT NULL CONSTRAINT [DF_InventoryBalance_version] DEFAULT (0),
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_InventoryBalance] PRIMARY KEY ([variant_id])
);

CREATE TABLE [dbo].[InventoryMovement] (
    [id] BIGINT NOT NULL,
    [event_key] VARCHAR(120) NOT NULL,
    [variant_id] BIGINT NOT NULL,
    [device_unit_id] BIGINT NULL,
    [receipt_item_id] BIGINT NULL,
    [stock_receipt_device_id] BIGINT NULL,
    [order_item_id] BIGINT NULL,
    [return_inspection_id] BIGINT NULL,
    [movement_type] VARCHAR(40) NOT NULL,
    [on_hand_delta] INT NOT NULL,
    [reserved_delta] INT NOT NULL,
    [performed_by] BIGINT NULL,
    [note] NVARCHAR(500) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_InventoryMovement] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[SalesOrder] (
    [id] BIGINT NOT NULL,
    [order_code] VARCHAR(50) NOT NULL,
    [request_key] VARCHAR(120) NOT NULL,
    [request_hash] VARCHAR(64) NOT NULL,
    [channel] VARCHAR(20) NOT NULL,
    [customer_id] BIGINT NULL,
    [created_by_user_id] BIGINT NOT NULL,
    [recipient_name] NVARCHAR(150) NULL,
    [recipient_phone] VARCHAR(20) NULL,
    [delivery_address] NVARCHAR(500) NULL,
    [order_status] VARCHAR(30) NOT NULL,
    [payment_status] VARCHAR(30) NOT NULL,
    [fulfillment_status] VARCHAR(30) NOT NULL,
    [fulfillment_method] VARCHAR(20) NOT NULL,
    [payment_method] VARCHAR(30) NOT NULL,
    [payment_due_at] DATETIME2(3) NULL,
    [payment_reported_at] DATETIME2(3) NULL,
    [verification_due_at] DATETIME2(3) NULL,
    [verification_extension_used] BIT NOT NULL CONSTRAINT [DF_SalesOrder_verification_extension_used] DEFAULT (0),
    [payment_review_status] VARCHAR(30) NULL,
    [confirmed_at] DATETIME2(3) NULL,
    [ready_for_pickup_at] DATETIME2(3) NULL,
    [pickup_due_at] DATETIME2(3) NULL,
    [pickup_escalated_at] DATETIME2(3) NULL,
    [shipped_at] DATETIME2(3) NULL,
    [carrier_name] NVARCHAR(150) NULL,
    [tracking_code] VARCHAR(120) NULL,
    [delivery_failed_at] DATETIME2(3) NULL,
    [delivery_failure_reason] NVARCHAR(500) NULL,
    [shipment_returned_at] DATETIME2(3) NULL,
    [delivered_at] DATETIME2(3) NULL,
    [customer_received_at] DATETIME2(3) NULL,
    [completed_at] DATETIME2(3) NULL,
    [cancelled_at] DATETIME2(3) NULL,
    [cancel_reason] NVARCHAR(500) NULL,
    [subtotal] DECIMAL(19,2) NOT NULL,
    [sku_discount_total] DECIMAL(19,2) NOT NULL CONSTRAINT [DF_SalesOrder_sku_discount_total] DEFAULT (0),
    [merchandise_amount] DECIMAL(19,2) NOT NULL,
    [discount_id] BIGINT NULL,
    [discount_code_snapshot] VARCHAR(60) NULL,
    [coupon_status] VARCHAR(20) NOT NULL,
    [order_discount_total] DECIMAL(19,2) NOT NULL CONSTRAINT [DF_SalesOrder_order_discount_total] DEFAULT (0),
    [shipping_fee] DECIMAL(19,2) NOT NULL CONSTRAINT [DF_SalesOrder_shipping_fee] DEFAULT (0),
    [grand_total] DECIMAL(19,2) NOT NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_SalesOrder] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[OrderItem] (
    [id] BIGINT NOT NULL,
    [order_id] BIGINT NOT NULL,
    [variant_id] BIGINT NOT NULL,
    [device_unit_id] BIGINT NULL,
    [product_name_snapshot] NVARCHAR(200) NOT NULL,
    [sku_code_snapshot] VARCHAR(80) NOT NULL,
    [variant_snapshot] NVARCHAR(500) NOT NULL,
    [device_condition_snapshot] VARCHAR(20) NULL,
    [quantity] INT NOT NULL,
    [unit_list_price] DECIMAL(19,2) NOT NULL,
    [unit_selling_price] DECIMAL(19,2) NOT NULL,
    [sku_discount_total] DECIMAL(19,2) NOT NULL,
    [line_total] DECIMAL(19,2) NOT NULL,
    [reservation_status] VARCHAR(20) NOT NULL,
    [allocation_status] VARCHAR(20) NOT NULL,
    [reserved_at] DATETIME2(3) NULL,
    [reservation_consumed_at] DATETIME2(3) NULL,
    [reservation_released_at] DATETIME2(3) NULL,
    [assigned_at] DATETIME2(3) NULL,
    [handed_over_at] DATETIME2(3) NULL,
    [returned_at] DATETIME2(3) NULL,
    CONSTRAINT [PK_OrderItem] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[PaymentTransaction] (
    [id] BIGINT NOT NULL,
    [transaction_code] VARCHAR(60) NOT NULL,
    [order_id] BIGINT NULL,
    [payment_method] VARCHAR(30) NOT NULL,
    [payment_source] VARCHAR(100) NULL,
    [external_reference] VARCHAR(150) NULL,
    [amount] DECIMAL(19,2) NOT NULL,
    [applied_amount] DECIMAL(19,2) NOT NULL CONSTRAINT [DF_PaymentTransaction_applied_amount] DEFAULT (0),
    [status] VARCHAR(20) NOT NULL,
    [reconciliation_status] VARCHAR(30) NOT NULL,
    [reconciliation_reason] NVARCHAR(500) NULL,
    [bank_received_at] DATETIME2(3) NULL,
    [confirmed_by] BIGINT NULL,
    [confirmed_at] DATETIME2(3) NULL,
    [evidence_reference] NVARCHAR(1000) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_PaymentTransaction] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[Refund] (
    [id] BIGINT NOT NULL,
    [refund_code] VARCHAR(60) NOT NULL,
    [request_key] VARCHAR(120) NOT NULL,
    [payment_transaction_id] BIGINT NOT NULL,
    [order_id] BIGINT NULL,
    [return_request_id] BIGINT NULL,
    [refund_reason] VARCHAR(30) NOT NULL,
    [requested_amount] DECIMAL(19,2) NOT NULL,
    [approved_amount] DECIMAL(19,2) NULL,
    [executed_amount] DECIMAL(19,2) NOT NULL CONSTRAINT [DF_Refund_executed_amount] DEFAULT (0),
    [status] VARCHAR(30) NOT NULL,
    [requested_by] BIGINT NOT NULL,
    [approved_by] BIGINT NULL,
    [approved_at] DATETIME2(3) NULL,
    [approval_reason] NVARCHAR(1000) NULL,
    [recorded_by] BIGINT NULL,
    [recorded_at] DATETIME2(3) NULL,
    [refund_method] VARCHAR(30) NULL,
    [due_at] DATETIME2(3) NULL,
    [transfer_reference] VARCHAR(150) NULL,
    [evidence_reference] NVARCHAR(1000) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_Refund] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[ReturnRequest] (
    [id] BIGINT NOT NULL,
    [return_code] VARCHAR(60) NOT NULL,
    [order_id] BIGINT NOT NULL,
    [created_by] BIGINT NOT NULL,
    [reason] NVARCHAR(1000) NOT NULL,
    [status] VARCHAR(30) NOT NULL,
    [requested_at] DATETIME2(3) NOT NULL,
    [received_at] DATETIME2(3) NULL,
    [approved_by] BIGINT NULL,
    [approved_at] DATETIME2(3) NULL,
    [approval_reason] NVARCHAR(1000) NULL,
    [refund_due_amount] DECIMAL(19,2) NULL,
    [completed_at] DATETIME2(3) NULL,
    [rejected_at] DATETIME2(3) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_ReturnRequest] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[ReturnInspection] (
    [id] BIGINT NOT NULL,
    [inspection_source] VARCHAR(30) NOT NULL,
    [return_request_id] BIGINT NULL,
    [order_item_id] BIGINT NOT NULL,
    [device_unit_id] BIGINT NULL,
    [received_quantity] INT NOT NULL,
    [resalable_quantity] INT NOT NULL,
    [inspection_status] VARCHAR(20) NOT NULL,
    [condition_after_inspection] VARCHAR(20) NULL,
    [received_by] BIGINT NULL,
    [inspected_by] BIGINT NULL,
    [inspected_at] DATETIME2(3) NULL,
    [restocked_at] DATETIME2(3) NULL,
    [returned_to_customer_at] DATETIME2(3) NULL,
    [note] NVARCHAR(1000) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_ReturnInspection] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[ProductFavorite] (
    [user_id] BIGINT NOT NULL,
    [product_id] BIGINT NOT NULL,
    [created_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_ProductFavorite] PRIMARY KEY ([user_id], [product_id])
);

CREATE TABLE [dbo].[ProductReview] (
    [id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    [product_id] BIGINT NOT NULL,
    [order_item_id] BIGINT NOT NULL,
    [rating] INT NOT NULL,
    [comment] NVARCHAR(2000) NULL,
    [status] VARCHAR(20) NOT NULL,
    [moderated_by] BIGINT NULL,
    [moderated_at] DATETIME2(3) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [updated_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_ProductReview] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[AuditLog] (
    [id] BIGINT NOT NULL,
    [actor_user_id] BIGINT NULL,
    [action] VARCHAR(100) NOT NULL,
    [target_type] VARCHAR(60) NOT NULL,
    [target_id] BIGINT NOT NULL,
    [old_value] NVARCHAR(MAX) NULL,
    [new_value] NVARCHAR(MAX) NULL,
    [reason] NVARCHAR(1000) NULL,
    [correlation_id] VARCHAR(120) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    CONSTRAINT [PK_AuditLog] PRIMARY KEY ([id])
);

CREATE TABLE [dbo].[AuthSession] (
    [id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    [session_public_id] UNIQUEIDENTIFIER NOT NULL,
    [refresh_token_hash] CHAR(64) NOT NULL,
    [rotation_counter] INT NOT NULL CONSTRAINT [DF_AuthSession_rotation_counter] DEFAULT (0),
    [device_label] NVARCHAR(120) NULL,
    [created_at] DATETIME2(3) NOT NULL,
    [last_rotated_at] DATETIME2(3) NULL,
    [last_used_at] DATETIME2(3) NULL,
    [expires_at] DATETIME2(3) NOT NULL,
    [revoked_at] DATETIME2(3) NULL,
    [revoke_reason] VARCHAR(40) NULL,
    [version] INT NOT NULL CONSTRAINT [DF_AuthSession_version] DEFAULT (0),
    CONSTRAINT [PK_AuthSession] PRIMARY KEY ([id])
);

-- Add FK after all CREATE TABLE (circular dependencies allowed without cascade).

ALTER TABLE [dbo].[UserRole] ADD CONSTRAINT [FK_UserRole_user_id_AppUser] FOREIGN KEY ([user_id]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[UserRole] ADD CONSTRAINT [FK_UserRole_role_id_Role] FOREIGN KEY ([role_id]) REFERENCES [dbo].[Role] ([id]);

ALTER TABLE [dbo].[UserRole] ADD CONSTRAINT [FK_UserRole_assigned_by_AppUser] FOREIGN KEY ([assigned_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[Customer] ADD CONSTRAINT [FK_Customer_user_id_AppUser] FOREIGN KEY ([user_id]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[Category] ADD CONSTRAINT [FK_Category_parent_id_Category] FOREIGN KEY ([parent_id]) REFERENCES [dbo].[Category] ([id]);

ALTER TABLE [dbo].[Product] ADD CONSTRAINT [FK_Product_category_id_Category] FOREIGN KEY ([category_id]) REFERENCES [dbo].[Category] ([id]);

ALTER TABLE [dbo].[ProductVariant] ADD CONSTRAINT [FK_ProductVariant_product_id_Product] FOREIGN KEY ([product_id]) REFERENCES [dbo].[Product] ([id]);

ALTER TABLE [dbo].[VariantAttribute] ADD CONSTRAINT [FK_VariantAttribute_variant_id_ProductVariant] FOREIGN KEY ([variant_id]) REFERENCES [dbo].[ProductVariant] ([id]);

ALTER TABLE [dbo].[ProductImage] ADD CONSTRAINT [FK_ProductImage_product_id_Product] FOREIGN KEY ([product_id]) REFERENCES [dbo].[Product] ([id]);

ALTER TABLE [dbo].[ProductImage] ADD CONSTRAINT [FK_ProductImage_variant_id_ProductVariant] FOREIGN KEY ([variant_id]) REFERENCES [dbo].[ProductVariant] ([id]);

ALTER TABLE [dbo].[CartItem] ADD CONSTRAINT [FK_CartItem_user_id_AppUser] FOREIGN KEY ([user_id]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[CartItem] ADD CONSTRAINT [FK_CartItem_variant_id_ProductVariant] FOREIGN KEY ([variant_id]) REFERENCES [dbo].[ProductVariant] ([id]);

ALTER TABLE [dbo].[StockReceipt] ADD CONSTRAINT [FK_StockReceipt_supplier_id_Supplier] FOREIGN KEY ([supplier_id]) REFERENCES [dbo].[Supplier] ([id]);

ALTER TABLE [dbo].[StockReceipt] ADD CONSTRAINT [FK_StockReceipt_created_by_AppUser] FOREIGN KEY ([created_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[StockReceipt] ADD CONSTRAINT [FK_StockReceipt_confirmed_by_AppUser] FOREIGN KEY ([confirmed_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[StockReceipt] ADD CONSTRAINT [FK_StockReceipt_void_approved_by_AppUser] FOREIGN KEY ([void_approved_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[StockReceiptItem] ADD CONSTRAINT [FK_StockReceiptItem_receipt_id_StockReceipt] FOREIGN KEY ([receipt_id]) REFERENCES [dbo].[StockReceipt] ([id]);

ALTER TABLE [dbo].[StockReceiptItem] ADD CONSTRAINT [FK_StockReceiptItem_variant_id_ProductVariant] FOREIGN KEY ([variant_id]) REFERENCES [dbo].[ProductVariant] ([id]);

ALTER TABLE [dbo].[StockReceiptDevice] ADD CONSTRAINT [FK_StockReceiptDevice_receipt_item_id_StockReceiptItem] FOREIGN KEY ([receipt_item_id]) REFERENCES [dbo].[StockReceiptItem] ([id]);

ALTER TABLE [dbo].[StockReceiptDevice] ADD CONSTRAINT [FK_StockReceiptDevice_device_unit_id_DeviceUnit] FOREIGN KEY ([device_unit_id]) REFERENCES [dbo].[DeviceUnit] ([id]);

ALTER TABLE [dbo].[StockReceiptDevice] ADD CONSTRAINT [FK_StockReceiptDevice_linked_by_AppUser] FOREIGN KEY ([linked_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[DeviceUnit] ADD CONSTRAINT [FK_DeviceUnit_variant_id_ProductVariant] FOREIGN KEY ([variant_id]) REFERENCES [dbo].[ProductVariant] ([id]);

ALTER TABLE [dbo].[InventoryBalance] ADD CONSTRAINT [FK_InventoryBalance_variant_id_ProductVariant] FOREIGN KEY ([variant_id]) REFERENCES [dbo].[ProductVariant] ([id]);

ALTER TABLE [dbo].[InventoryMovement] ADD CONSTRAINT [FK_InventoryMovement_variant_id_ProductVariant] FOREIGN KEY ([variant_id]) REFERENCES [dbo].[ProductVariant] ([id]);

ALTER TABLE [dbo].[InventoryMovement] ADD CONSTRAINT [FK_InventoryMovement_device_unit_id_DeviceUnit] FOREIGN KEY ([device_unit_id]) REFERENCES [dbo].[DeviceUnit] ([id]);

ALTER TABLE [dbo].[InventoryMovement] ADD CONSTRAINT [FK_InventoryMovement_receipt_item_id_StockReceiptItem] FOREIGN KEY ([receipt_item_id]) REFERENCES [dbo].[StockReceiptItem] ([id]);

ALTER TABLE [dbo].[InventoryMovement] ADD CONSTRAINT [FK_InventoryMovement_stock_receipt_device_id_StockReceiptDevice] FOREIGN KEY ([stock_receipt_device_id]) REFERENCES [dbo].[StockReceiptDevice] ([id]);

ALTER TABLE [dbo].[InventoryMovement] ADD CONSTRAINT [FK_InventoryMovement_order_item_id_OrderItem] FOREIGN KEY ([order_item_id]) REFERENCES [dbo].[OrderItem] ([id]);

ALTER TABLE [dbo].[InventoryMovement] ADD CONSTRAINT [FK_InventoryMovement_return_inspection_id_ReturnInspection] FOREIGN KEY ([return_inspection_id]) REFERENCES [dbo].[ReturnInspection] ([id]);

ALTER TABLE [dbo].[InventoryMovement] ADD CONSTRAINT [FK_InventoryMovement_performed_by_AppUser] FOREIGN KEY ([performed_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[SalesOrder] ADD CONSTRAINT [FK_SalesOrder_customer_id_Customer] FOREIGN KEY ([customer_id]) REFERENCES [dbo].[Customer] ([id]);

ALTER TABLE [dbo].[SalesOrder] ADD CONSTRAINT [FK_SalesOrder_created_by_user_id_AppUser] FOREIGN KEY ([created_by_user_id]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[SalesOrder] ADD CONSTRAINT [FK_SalesOrder_discount_id_Discount] FOREIGN KEY ([discount_id]) REFERENCES [dbo].[Discount] ([id]);

ALTER TABLE [dbo].[OrderItem] ADD CONSTRAINT [FK_OrderItem_order_id_SalesOrder] FOREIGN KEY ([order_id]) REFERENCES [dbo].[SalesOrder] ([id]);

ALTER TABLE [dbo].[OrderItem] ADD CONSTRAINT [FK_OrderItem_variant_id_ProductVariant] FOREIGN KEY ([variant_id]) REFERENCES [dbo].[ProductVariant] ([id]);

ALTER TABLE [dbo].[OrderItem] ADD CONSTRAINT [FK_OrderItem_device_unit_id_DeviceUnit] FOREIGN KEY ([device_unit_id]) REFERENCES [dbo].[DeviceUnit] ([id]);

ALTER TABLE [dbo].[PaymentTransaction] ADD CONSTRAINT [FK_PaymentTransaction_order_id_SalesOrder] FOREIGN KEY ([order_id]) REFERENCES [dbo].[SalesOrder] ([id]);

ALTER TABLE [dbo].[PaymentTransaction] ADD CONSTRAINT [FK_PaymentTransaction_confirmed_by_AppUser] FOREIGN KEY ([confirmed_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [FK_Refund_payment_transaction_id_PaymentTransaction] FOREIGN KEY ([payment_transaction_id]) REFERENCES [dbo].[PaymentTransaction] ([id]);

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [FK_Refund_order_id_SalesOrder] FOREIGN KEY ([order_id]) REFERENCES [dbo].[SalesOrder] ([id]);

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [FK_Refund_return_request_id_ReturnRequest] FOREIGN KEY ([return_request_id]) REFERENCES [dbo].[ReturnRequest] ([id]);

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [FK_Refund_requested_by_AppUser] FOREIGN KEY ([requested_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [FK_Refund_approved_by_AppUser] FOREIGN KEY ([approved_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [FK_Refund_recorded_by_AppUser] FOREIGN KEY ([recorded_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[ReturnRequest] ADD CONSTRAINT [FK_ReturnRequest_order_id_SalesOrder] FOREIGN KEY ([order_id]) REFERENCES [dbo].[SalesOrder] ([id]);

ALTER TABLE [dbo].[ReturnRequest] ADD CONSTRAINT [FK_ReturnRequest_created_by_AppUser] FOREIGN KEY ([created_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[ReturnRequest] ADD CONSTRAINT [FK_ReturnRequest_approved_by_AppUser] FOREIGN KEY ([approved_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[ReturnInspection] ADD CONSTRAINT [FK_ReturnInspection_return_request_id_ReturnRequest] FOREIGN KEY ([return_request_id]) REFERENCES [dbo].[ReturnRequest] ([id]);

ALTER TABLE [dbo].[ReturnInspection] ADD CONSTRAINT [FK_ReturnInspection_order_item_id_OrderItem] FOREIGN KEY ([order_item_id]) REFERENCES [dbo].[OrderItem] ([id]);

ALTER TABLE [dbo].[ReturnInspection] ADD CONSTRAINT [FK_ReturnInspection_device_unit_id_DeviceUnit] FOREIGN KEY ([device_unit_id]) REFERENCES [dbo].[DeviceUnit] ([id]);

ALTER TABLE [dbo].[ReturnInspection] ADD CONSTRAINT [FK_ReturnInspection_received_by_AppUser] FOREIGN KEY ([received_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[ReturnInspection] ADD CONSTRAINT [FK_ReturnInspection_inspected_by_AppUser] FOREIGN KEY ([inspected_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[ProductFavorite] ADD CONSTRAINT [FK_ProductFavorite_user_id_AppUser] FOREIGN KEY ([user_id]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[ProductFavorite] ADD CONSTRAINT [FK_ProductFavorite_product_id_Product] FOREIGN KEY ([product_id]) REFERENCES [dbo].[Product] ([id]);

ALTER TABLE [dbo].[ProductReview] ADD CONSTRAINT [FK_ProductReview_user_id_AppUser] FOREIGN KEY ([user_id]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[ProductReview] ADD CONSTRAINT [FK_ProductReview_product_id_Product] FOREIGN KEY ([product_id]) REFERENCES [dbo].[Product] ([id]);

ALTER TABLE [dbo].[ProductReview] ADD CONSTRAINT [FK_ProductReview_order_item_id_OrderItem] FOREIGN KEY ([order_item_id]) REFERENCES [dbo].[OrderItem] ([id]);

ALTER TABLE [dbo].[ProductReview] ADD CONSTRAINT [FK_ProductReview_moderated_by_AppUser] FOREIGN KEY ([moderated_by]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[AuditLog] ADD CONSTRAINT [FK_AuditLog_actor_user_id_AppUser] FOREIGN KEY ([actor_user_id]) REFERENCES [dbo].[AppUser] ([id]);

ALTER TABLE [dbo].[AuthSession] ADD CONSTRAINT [FK_AuthSession_user_id_AppUser] FOREIGN KEY ([user_id]) REFERENCES [dbo].[AppUser] ([id]);

-- Explicit deterministic uniqueness; collation and additional filtered indexes need review.

CREATE UNIQUE INDEX [UX_AppUser_username] ON [dbo].[AppUser] ([username]);

CREATE UNIQUE INDEX [UX_AppUser_email] ON [dbo].[AppUser] ([email]);

CREATE UNIQUE INDEX [UX_Role_code] ON [dbo].[Role] ([code]);

CREATE UNIQUE INDEX [UX_Customer_user_id] ON [dbo].[Customer] ([user_id]) WHERE [user_id] IS NOT NULL;

CREATE UNIQUE INDEX [UX_Category_slug] ON [dbo].[Category] ([slug]);

CREATE UNIQUE INDEX [UX_Product_slug] ON [dbo].[Product] ([slug]);

CREATE UNIQUE INDEX [UX_ProductVariant_sku_code] ON [dbo].[ProductVariant] ([sku_code]);

CREATE UNIQUE INDEX [UX_ProductVariant_product_id_variant_signature] ON [dbo].[ProductVariant] ([product_id], [variant_signature]);

CREATE UNIQUE INDEX [UX_CartItem_user_id_variant_id] ON [dbo].[CartItem] ([user_id], [variant_id]);

CREATE UNIQUE INDEX [UX_Discount_code] ON [dbo].[Discount] ([code]);

CREATE UNIQUE INDEX [UX_Supplier_supplier_code] ON [dbo].[Supplier] ([supplier_code]);

CREATE UNIQUE INDEX [UX_StockReceipt_receipt_code] ON [dbo].[StockReceipt] ([receipt_code]);

CREATE UNIQUE INDEX [UX_StockReceiptItem_receipt_id_variant_id] ON [dbo].[StockReceiptItem] ([receipt_id], [variant_id]);

CREATE UNIQUE INDEX [UX_StockReceiptDevice_receipt_item_id_device_unit_id] ON [dbo].[StockReceiptDevice] ([receipt_item_id], [device_unit_id]);

CREATE UNIQUE INDEX [UX_DeviceUnit_imei] ON [dbo].[DeviceUnit] ([imei]);

CREATE UNIQUE INDEX [UX_InventoryMovement_event_key] ON [dbo].[InventoryMovement] ([event_key]);

CREATE UNIQUE INDEX [UX_SalesOrder_order_code] ON [dbo].[SalesOrder] ([order_code]);

CREATE UNIQUE INDEX [UX_SalesOrder_request_key] ON [dbo].[SalesOrder] ([request_key]);

CREATE UNIQUE INDEX [UX_PaymentTransaction_transaction_code] ON [dbo].[PaymentTransaction] ([transaction_code]);

CREATE UNIQUE INDEX [UX_Refund_refund_code] ON [dbo].[Refund] ([refund_code]);

CREATE UNIQUE INDEX [UX_Refund_request_key] ON [dbo].[Refund] ([request_key]);

CREATE UNIQUE INDEX [UX_ReturnRequest_return_code] ON [dbo].[ReturnRequest] ([return_code]);

CREATE UNIQUE INDEX [UX_ProductReview_user_id_product_id] ON [dbo].[ProductReview] ([user_id], [product_id]);

CREATE UNIQUE INDEX [UX_AuthSession_session_public_id] ON [dbo].[AuthSession] ([session_public_id]);

CREATE UNIQUE INDEX [UX_AuthSession_refresh_token_hash] ON [dbo].[AuthSession] ([refresh_token_hash]);

-- Row-local check candidates only (no invented cross-table CHECK).

ALTER TABLE [dbo].[AuthSession] ADD CONSTRAINT [CK_AuthSession_01] CHECK ([rotation_counter] >= 0);

ALTER TABLE [dbo].[AuthSession] ADD CONSTRAINT [CK_AuthSession_02] CHECK ([version] >= 0);

ALTER TABLE [dbo].[AuthSession] ADD CONSTRAINT [CK_AuthSession_03] CHECK ([expires_at] > [created_at]);

ALTER TABLE [dbo].[AuthSession] ADD CONSTRAINT [CK_AuthSession_04] CHECK ((([revoked_at] IS NULL AND [revoke_reason] IS NULL) OR ([revoked_at] IS NOT NULL AND [revoke_reason] IS NOT NULL)));

ALTER TABLE [dbo].[InventoryBalance] ADD CONSTRAINT [CK_InventoryBalance_01] CHECK ([on_hand] >= 0);

ALTER TABLE [dbo].[InventoryBalance] ADD CONSTRAINT [CK_InventoryBalance_02] CHECK ([reserved] >= 0);

ALTER TABLE [dbo].[InventoryBalance] ADD CONSTRAINT [CK_InventoryBalance_03] CHECK ([reserved] <= [on_hand]);

ALTER TABLE [dbo].[CartItem] ADD CONSTRAINT [CK_CartItem_01] CHECK ([quantity] > 0);

ALTER TABLE [dbo].[ProductVariant] ADD CONSTRAINT [CK_ProductVariant_01] CHECK ([price] >= 0);

ALTER TABLE [dbo].[ProductVariant] ADD CONSTRAINT [CK_ProductVariant_02] CHECK (([sale_price] IS NULL OR ([sale_price] >= 0 AND [sale_price] <= [price])));

ALTER TABLE [dbo].[ProductVariant] ADD CONSTRAINT [CK_ProductVariant_03] CHECK (([sale_start_at] IS NULL OR [sale_end_at] IS NULL OR [sale_start_at] < [sale_end_at]));

ALTER TABLE [dbo].[ProductImage] ADD CONSTRAINT [CK_ProductImage_01] CHECK ([sort_order] >= 0);

ALTER TABLE [dbo].[Discount] ADD CONSTRAINT [CK_Discount_01] CHECK ([discount_value] > 0);

ALTER TABLE [dbo].[Discount] ADD CONSTRAINT [CK_Discount_02] CHECK (([max_discount] IS NULL OR [max_discount] >= 0));

ALTER TABLE [dbo].[Discount] ADD CONSTRAINT [CK_Discount_03] CHECK ([min_merchandise_amount] >= 0);

ALTER TABLE [dbo].[Discount] ADD CONSTRAINT [CK_Discount_04] CHECK ([usage_count] >= 0);

ALTER TABLE [dbo].[Discount] ADD CONSTRAINT [CK_Discount_05] CHECK (([usage_limit] IS NULL OR [usage_limit] > 0));

ALTER TABLE [dbo].[Discount] ADD CONSTRAINT [CK_Discount_06] CHECK ([end_at] > [start_at]);

ALTER TABLE [dbo].[Discount] ADD CONSTRAINT [CK_Discount_07] CHECK (([discount_type] <> 'PERCENT' OR [discount_value] <= 100));

ALTER TABLE [dbo].[StockReceiptItem] ADD CONSTRAINT [CK_StockReceiptItem_01] CHECK ([quantity] > 0);

ALTER TABLE [dbo].[StockReceiptItem] ADD CONSTRAINT [CK_StockReceiptItem_02] CHECK ([unit_cost] >= 0);

ALTER TABLE [dbo].[SalesOrder] ADD CONSTRAINT [CK_SalesOrder_01] CHECK ([subtotal] >= 0);

ALTER TABLE [dbo].[SalesOrder] ADD CONSTRAINT [CK_SalesOrder_02] CHECK ([sku_discount_total] >= 0);

ALTER TABLE [dbo].[SalesOrder] ADD CONSTRAINT [CK_SalesOrder_03] CHECK ([merchandise_amount] >= 0);

ALTER TABLE [dbo].[SalesOrder] ADD CONSTRAINT [CK_SalesOrder_04] CHECK ([order_discount_total] >= 0);

ALTER TABLE [dbo].[SalesOrder] ADD CONSTRAINT [CK_SalesOrder_05] CHECK ([shipping_fee] >= 0);

ALTER TABLE [dbo].[SalesOrder] ADD CONSTRAINT [CK_SalesOrder_06] CHECK ([grand_total] >= 0);

ALTER TABLE [dbo].[PaymentTransaction] ADD CONSTRAINT [CK_PaymentTransaction_01] CHECK ([amount] >= 0);

ALTER TABLE [dbo].[PaymentTransaction] ADD CONSTRAINT [CK_PaymentTransaction_02] CHECK ([applied_amount] >= 0);

ALTER TABLE [dbo].[PaymentTransaction] ADD CONSTRAINT [CK_PaymentTransaction_03] CHECK ([applied_amount] <= [amount]);

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [CK_Refund_01] CHECK ([requested_amount] > 0);

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [CK_Refund_02] CHECK (([approved_amount] IS NULL OR [approved_amount] > 0));

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [CK_Refund_03] CHECK ([executed_amount] >= 0);

ALTER TABLE [dbo].[Refund] ADD CONSTRAINT [CK_Refund_04] CHECK (([approved_amount] IS NULL OR [executed_amount] <= [approved_amount]));

ALTER TABLE [dbo].[ReturnInspection] ADD CONSTRAINT [CK_ReturnInspection_01] CHECK ([received_quantity] >= 0);

ALTER TABLE [dbo].[ReturnInspection] ADD CONSTRAINT [CK_ReturnInspection_02] CHECK ([resalable_quantity] >= 0);

ALTER TABLE [dbo].[ReturnInspection] ADD CONSTRAINT [CK_ReturnInspection_03] CHECK ([resalable_quantity] <= [received_quantity]);

ALTER TABLE [dbo].[ProductReview] ADD CONSTRAINT [CK_ProductReview_01] CHECK ([rating] BETWEEN 1 AND 5);

CREATE INDEX [IX_AuthSession_user_revoked_expires] ON [dbo].[AuthSession] ([user_id], [revoked_at], [expires_at]);


-- CODE0028: approved candidate CartItem generator; JPA allocationSize=1 matches INCREMENT BY 1.
CREATE SEQUENCE [dbo].[Seq_CartItem_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
-- CODE0032: independent, non-MAX(id)+1 order ID allocators for NEW V3.6 databases.
CREATE SEQUENCE [dbo].[Seq_SalesOrder_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_OrderItem_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
-- CODE0036: movement IDs used by atomic Checkout RESERVE event writer (FRESH DB ONLY).
CREATE SEQUENCE [dbo].[Seq_InventoryMovement_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;


-- CODE0072: monotonic keys required for Sprint 2 write APIs (fresh database only).
CREATE SEQUENCE [dbo].[Seq_AppUser_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_Customer_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_AuthSession_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_Category_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_Product_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_ProductVariant_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_ProductImage_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
-- CODE0074: discount writer requires a server-side ID sequence.
CREATE SEQUENCE [dbo].[Seq_Discount_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_Supplier_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_StockReceipt_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_StockReceiptItem_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
-- CODE0078: keys for staged IMEI links and POS cash ledger (fresh DB).
CREATE SEQUENCE [dbo].[Seq_DeviceUnit_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_StockReceiptDevice_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE [dbo].[Seq_PaymentTransaction_Id] AS BIGINT START WITH 1 INCREMENT BY 1 NO CYCLE;

-- CODE0072: reference role codes only; no default privileged user/password.
INSERT INTO [dbo].[Role] ([id],[code],[name]) VALUES (1,'CUSTOMER',N'Khách hàng');
INSERT INTO [dbo].[Role] ([id],[code],[name]) VALUES (2,'ADMIN',N'Quản trị');
INSERT INTO [dbo].[Role] ([id],[code],[name]) VALUES (3,'MANAGER',N'Quản lý');
INSERT INTO [dbo].[Role] ([id],[code],[name]) VALUES (4,'SALES',N'Nhân viên bán hàng');
INSERT INTO [dbo].[Role] ([id],[code],[name]) VALUES (5,'WAREHOUSE',N'Nhân viên kho');

COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;

GO
-- Final confirmation may only run after the authorized setup batch.
IF COALESCE(TRY_CONVERT(int, SESSION_CONTEXT(N'CyberPhoneDatnDevSetupAuthorized')), 0) <> 1
    THROW 51011, 'DEV setup was refused; no successful verification is available.', 1;
-- Read-only confirmation in same F5 session. Do not confuse these SELECTs with an external test.
SELECT DB_NAME() AS database_name, COUNT(*) AS v36_table_count
FROM sys.tables WHERE schema_id=SCHEMA_ID(N'dbo')
AND name IN (N'AppUser',N'Role',N'UserRole',N'Customer',N'Category',N'Product',N'ProductVariant',N'VariantAttribute',N'ProductImage',N'CartItem',N'Discount',N'Supplier',N'StockReceipt',N'StockReceiptItem',N'StockReceiptDevice',N'DeviceUnit',N'InventoryBalance',N'InventoryMovement',N'SalesOrder',N'OrderItem',N'PaymentTransaction',N'Refund',N'ReturnRequest',N'ReturnInspection',N'ProductFavorite',N'ProductReview',N'AuditLog',N'AuthSession');
SELECT name, CAST(start_value AS BIGINT) AS start_value, CAST(increment AS BIGINT) AS increment_by
FROM sys.sequences WHERE name IN (N'Seq_CartItem_Id', N'Seq_SalesOrder_Id', N'Seq_OrderItem_Id', N'Seq_InventoryMovement_Id') AND schema_id=SCHEMA_ID(N'dbo');
GO
