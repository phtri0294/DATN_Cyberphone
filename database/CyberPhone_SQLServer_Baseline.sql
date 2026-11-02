USE [master];
GO
IF DB_ID(N'CyberPhoneDB') IS NULL
BEGIN
    EXEC (N'CREATE DATABASE [CyberPhoneDB]');
END;
GO
USE [CyberPhoneDB];
GO

-- ==============================================================
-- 01. AUTHENTICATION, AUTHORIZATION, CUSTOMER
-- ==============================================================

IF OBJECT_ID(N'dbo.[User]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[User]
    (
        id               BIGINT IDENTITY(1,1) NOT NULL,
        username         NVARCHAR(100) NULL,
        full_name        NVARCHAR(150) NOT NULL,
        email            NVARCHAR(254) NULL,
        password_hash    NVARCHAR(255) NULL,
        phone            VARCHAR(20) NULL,
        date_of_birth    DATE NULL,
        gender           NVARCHAR(20) NULL,
        auth_provider    VARCHAR(30) NOT NULL
            CONSTRAINT DF_User_AuthProvider DEFAULT ('LOCAL'),
        is_active        BIT NOT NULL
            CONSTRAINT DF_User_IsActive DEFAULT (1),
        CONSTRAINT PK_User PRIMARY KEY CLUSTERED (id),
        CONSTRAINT CK_User_Username_NotBlank
            CHECK (username IS NULL OR LEN(LTRIM(RTRIM(username))) > 0),
        CONSTRAINT CK_User_FullName_NotBlank
            CHECK (LEN(LTRIM(RTRIM(full_name))) > 0)
    );
END;
GO

IF OBJECT_ID(N'dbo.[Role]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[Role]
    (
        id           BIGINT IDENTITY(1,1) NOT NULL,
        role_name    NVARCHAR(100) NOT NULL,
        description  NVARCHAR(500) NULL,
        CONSTRAINT PK_Role PRIMARY KEY CLUSTERED (id),
        CONSTRAINT UQ_Role_RoleName UNIQUE (role_name)
    );
END;
GO

IF OBJECT_ID(N'dbo.[UserRole]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[UserRole]
    (
        id           BIGINT IDENTITY(1,1) NOT NULL,
        user_id      BIGINT NOT NULL,
        role_id      BIGINT NOT NULL,
        description  NVARCHAR(500) NULL,
        CONSTRAINT PK_UserRole PRIMARY KEY CLUSTERED (id),
        CONSTRAINT UQ_UserRole_User_Role UNIQUE (user_id, role_id),
        CONSTRAINT FK_UserRole_User FOREIGN KEY (user_id)
            REFERENCES dbo.[User](id),
        CONSTRAINT FK_UserRole_Role FOREIGN KEY (role_id)
            REFERENCES dbo.[Role](id)
    );
END;
GO

IF OBJECT_ID(N'dbo.[Customer]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[Customer]
    (
        id           BIGINT IDENTITY(1,1) NOT NULL,
        user_id      BIGINT NULL, -- NULL = checkout as guest
        full_name    NVARCHAR(150) NOT NULL,
        address      NVARCHAR(500) NULL,
        phone        VARCHAR(20) NOT NULL,
        CONSTRAINT PK_Customer PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_Customer_User FOREIGN KEY (user_id)
            REFERENCES dbo.[User](id),
        CONSTRAINT CK_Customer_Phone_NotBlank
            CHECK (LEN(LTRIM(RTRIM(phone))) > 0)
    );
END;
GO

-- ==============================================================
-- 02. CATALOG AND TRACKED DEVICE UNITS
-- ==============================================================

IF OBJECT_ID(N'dbo.[Category]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[Category]
    (
        id             BIGINT IDENTITY(1,1) NOT NULL,
        category_name  NVARCHAR(150) NOT NULL,
        description    NVARCHAR(MAX) NULL,
        CONSTRAINT PK_Category PRIMARY KEY CLUSTERED (id),
        CONSTRAINT UQ_Category_Name UNIQUE (category_name)
    );
END;
GO

IF OBJECT_ID(N'dbo.[Product]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[Product]
    (
        id           BIGINT IDENTITY(1,1) NOT NULL,
        category_id  BIGINT NOT NULL,
        name         NVARCHAR(200) NOT NULL,
        brand        NVARCHAR(100) NULL,
        description  NVARCHAR(MAX) NULL,
        is_active    BIT NOT NULL
            CONSTRAINT DF_Product_IsActive DEFAULT (1),
        CONSTRAINT PK_Product PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_Product_Category FOREIGN KEY (category_id)
            REFERENCES dbo.[Category](id)
    );
END;
GO

IF OBJECT_ID(N'dbo.[ProductVariant]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[ProductVariant]
    (
        id              BIGINT IDENTITY(1,1) NOT NULL,
        product_id      BIGINT NOT NULL,
        sku             VARCHAR(100) NOT NULL,
        color           NVARCHAR(100) NULL,
        storage         NVARCHAR(50) NULL, -- e.g. 128GB, 256GB
        ram             NVARCHAR(50) NULL, -- e.g. 8GB
        price           DECIMAL(18,2) NOT NULL,
        stock_quantity  INT NOT NULL
            CONSTRAINT DF_ProductVariant_StockQuantity DEFAULT (0),
        img_url         NVARCHAR(1000) NULL,
        status          NVARCHAR(30) NOT NULL
            CONSTRAINT DF_ProductVariant_Status DEFAULT (N'ACTIVE'),
        CONSTRAINT PK_ProductVariant PRIMARY KEY CLUSTERED (id),
        CONSTRAINT UQ_ProductVariant_SKU UNIQUE (sku),
        CONSTRAINT FK_ProductVariant_Product FOREIGN KEY (product_id)
            REFERENCES dbo.[Product](id),
        CONSTRAINT CK_ProductVariant_Price CHECK (price >= 0),
        CONSTRAINT CK_ProductVariant_Stock CHECK (stock_quantity >= 0)
    );
END;
GO

IF OBJECT_ID(N'dbo.[DeviceUnit]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[DeviceUnit]
    (
        id                  BIGINT IDENTITY(1,1) NOT NULL,
        product_variant_id  BIGINT NOT NULL,
        imei                VARCHAR(20) NULL,
        serial_number       VARCHAR(100) NULL,
        status              NVARCHAR(30) NOT NULL
            CONSTRAINT DF_DeviceUnit_Status DEFAULT (N'IN_STOCK'),
        created_at          DATETIME2(0) NOT NULL
            CONSTRAINT DF_DeviceUnit_CreatedAt DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_DeviceUnit PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_DeviceUnit_ProductVariant FOREIGN KEY (product_variant_id)
            REFERENCES dbo.[ProductVariant](id),
        CONSTRAINT CK_DeviceUnit_Identifier
            CHECK (imei IS NOT NULL OR serial_number IS NOT NULL)
    );
END;
GO

-- ==============================================================
-- 03. SUPPLIERS AND STOCK RECEIPTS
-- ==============================================================

IF OBJECT_ID(N'dbo.[Supplier]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[Supplier]
    (
        id       BIGINT IDENTITY(1,1) NOT NULL,
        name     NVARCHAR(200) NOT NULL,
        phone    VARCHAR(20) NULL,
        address  NVARCHAR(500) NULL,
        email    NVARCHAR(254) NULL,
        CONSTRAINT PK_Supplier PRIMARY KEY CLUSTERED (id)
    );
END;
GO

IF OBJECT_ID(N'dbo.[StockReceipt]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[StockReceipt]
    (
        id                  BIGINT IDENTITY(1,1) NOT NULL,
        supplier_id         BIGINT NOT NULL,
        created_by_user_id  BIGINT NOT NULL,
        receipt_date        DATETIME2(0) NOT NULL
            CONSTRAINT DF_StockReceipt_Date DEFAULT (SYSUTCDATETIME()),
        total_amount        DECIMAL(18,2) NOT NULL
            CONSTRAINT DF_StockReceipt_Total DEFAULT (0),
        status              NVARCHAR(30) NOT NULL
            CONSTRAINT DF_StockReceipt_Status DEFAULT (N'DRAFT'),
        CONSTRAINT PK_StockReceipt PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_StockReceipt_Supplier FOREIGN KEY (supplier_id)
            REFERENCES dbo.[Supplier](id),
        CONSTRAINT FK_StockReceipt_CreatedBy FOREIGN KEY (created_by_user_id)
            REFERENCES dbo.[User](id),
        CONSTRAINT CK_StockReceipt_Total CHECK (total_amount >= 0),
        CONSTRAINT CK_StockReceipt_Status
            CHECK (status IN (N'DRAFT', N'CONFIRMED', N'CANCELLED'))
    );
END;
GO

IF OBJECT_ID(N'dbo.[StockReceiptDetail]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[StockReceiptDetail]
    (
        id                  BIGINT IDENTITY(1,1) NOT NULL,
        stock_receipt_id    BIGINT NOT NULL,
        product_variant_id  BIGINT NOT NULL,
        quantity            INT NOT NULL,
        unit_cost           DECIMAL(18,2) NOT NULL,
        line_total          AS CONVERT(DECIMAL(18,2), quantity * unit_cost) PERSISTED,
        CONSTRAINT PK_StockReceiptDetail PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_StockReceiptDetail_Receipt FOREIGN KEY (stock_receipt_id)
            REFERENCES dbo.[StockReceipt](id),
        CONSTRAINT FK_StockReceiptDetail_Variant FOREIGN KEY (product_variant_id)
            REFERENCES dbo.[ProductVariant](id),
        CONSTRAINT CK_StockReceiptDetail_Quantity CHECK (quantity > 0),
        CONSTRAINT CK_StockReceiptDetail_Cost CHECK (unit_cost >= 0)
    );
END;
GO

-- ==============================================================
-- 04. DISCOUNTS AND ORDERING
-- ==============================================================

IF OBJECT_ID(N'dbo.[Discount]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[Discount]
    (
        id                   BIGINT IDENTITY(1,1) NOT NULL,
        code                 VARCHAR(50) NOT NULL,
        name                 NVARCHAR(200) NOT NULL,
        scope                VARCHAR(30) NOT NULL,
        discount_type        VARCHAR(30) NOT NULL,
        discount_value       DECIMAL(18,2) NOT NULL,
        max_discount_amount  DECIMAL(18,2) NULL,
        start_date           DATETIME2(0) NOT NULL,
        end_date             DATETIME2(0) NOT NULL,
        CONSTRAINT PK_Discount PRIMARY KEY CLUSTERED (id),
        CONSTRAINT UQ_Discount_Code UNIQUE (code),
        CONSTRAINT CK_Discount_Scope
            CHECK (scope IN ('ORDER', 'VARIANT')),
        CONSTRAINT CK_Discount_Type
            CHECK (discount_type IN ('PERCENT', 'AMOUNT')),
        CONSTRAINT CK_Discount_Value CHECK (discount_value >= 0),
        CONSTRAINT CK_Discount_Percent
            CHECK (discount_type <> 'PERCENT' OR discount_value <= 100),
        CONSTRAINT CK_Discount_MaxAmount
            CHECK (max_discount_amount IS NULL OR max_discount_amount >= 0),
        CONSTRAINT CK_Discount_Dates CHECK (end_date >= start_date)
    );
END;
GO

IF OBJECT_ID(N'dbo.[DiscountVariant]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[DiscountVariant]
    (
        discount_id        BIGINT NOT NULL,
        product_variant_id BIGINT NOT NULL,
        CONSTRAINT PK_DiscountVariant PRIMARY KEY CLUSTERED
            (discount_id, product_variant_id),
        CONSTRAINT FK_DiscountVariant_Discount FOREIGN KEY (discount_id)
            REFERENCES dbo.[Discount](id),
        CONSTRAINT FK_DiscountVariant_Variant FOREIGN KEY (product_variant_id)
            REFERENCES dbo.[ProductVariant](id)
    );
END;
GO

IF OBJECT_ID(N'dbo.[SalesOrder]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[SalesOrder]
    (
        id                    BIGINT IDENTITY(1,1) NOT NULL,
        customer_id           BIGINT NOT NULL,
        created_by_user_id    BIGINT NULL, -- may be NULL for self-service checkout
        discount_id           BIGINT NULL,
        contact_phone         VARCHAR(20) NOT NULL,
        shipping_address      NVARCHAR(500) NULL, -- NULL for in-store pickup
        payment_method        NVARCHAR(50) NOT NULL,
        status                NVARCHAR(30) NOT NULL
            CONSTRAINT DF_SalesOrder_Status DEFAULT (N'PENDING'),
        subtotal              DECIMAL(18,2) NOT NULL
            CONSTRAINT DF_SalesOrder_Subtotal DEFAULT (0),
        order_discount_total  DECIMAL(18,2) NOT NULL
            CONSTRAINT DF_SalesOrder_Discount DEFAULT (0),
        total_amount          DECIMAL(18,2) NOT NULL
            CONSTRAINT DF_SalesOrder_Total DEFAULT (0),
        created_at            DATETIME2(0) NOT NULL
            CONSTRAINT DF_SalesOrder_CreatedAt DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_SalesOrder PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_SalesOrder_Customer FOREIGN KEY (customer_id)
            REFERENCES dbo.[Customer](id),
        CONSTRAINT FK_SalesOrder_CreatedBy FOREIGN KEY (created_by_user_id)
            REFERENCES dbo.[User](id),
        CONSTRAINT FK_SalesOrder_Discount FOREIGN KEY (discount_id)
            REFERENCES dbo.[Discount](id),
        CONSTRAINT CK_SalesOrder_Amounts
            CHECK (subtotal >= 0 AND order_discount_total >= 0
                   AND total_amount >= 0),
        CONSTRAINT CK_SalesOrder_DiscountLESubtotal
            CHECK (order_discount_total <= subtotal),
        CONSTRAINT CK_SalesOrder_Phone_NotBlank
            CHECK (LEN(LTRIM(RTRIM(contact_phone))) > 0)
    );
END;
GO

IF OBJECT_ID(N'dbo.[OrderDetail]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[OrderDetail]
    (
        id                  BIGINT IDENTITY(1,1) NOT NULL,
        order_id            BIGINT NOT NULL,
        product_variant_id  BIGINT NOT NULL,
        unit_price          DECIMAL(18,2) NOT NULL,
        quantity            INT NOT NULL,
        line_total          AS CONVERT(DECIMAL(18,2), quantity * unit_price) PERSISTED,
        CONSTRAINT PK_OrderDetail PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_OrderDetail_Order FOREIGN KEY (order_id)
            REFERENCES dbo.[SalesOrder](id),
        CONSTRAINT FK_OrderDetail_Variant FOREIGN KEY (product_variant_id)
            REFERENCES dbo.[ProductVariant](id),
        CONSTRAINT CK_OrderDetail_Quantity CHECK (quantity > 0),
        CONSTRAINT CK_OrderDetail_UnitPrice CHECK (unit_price >= 0)
    );
END;
GO

-- ==============================================================
-- 05. STOCK ISSUES
-- ==============================================================

IF OBJECT_ID(N'dbo.[StockIssue]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[StockIssue]
    (
        id                  BIGINT IDENTITY(1,1) NOT NULL,
        order_id            BIGINT NULL, -- NULL permits issue not linked to an order
        created_by_user_id  BIGINT NOT NULL,
        issue_date          DATETIME2(0) NOT NULL
            CONSTRAINT DF_StockIssue_Date DEFAULT (SYSUTCDATETIME()),
        total_cost          DECIMAL(18,2) NOT NULL
            CONSTRAINT DF_StockIssue_Total DEFAULT (0),
        status              NVARCHAR(30) NOT NULL
            CONSTRAINT DF_StockIssue_Status DEFAULT (N'DRAFT'),
        CONSTRAINT PK_StockIssue PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_StockIssue_Order FOREIGN KEY (order_id)
            REFERENCES dbo.[SalesOrder](id),
        CONSTRAINT FK_StockIssue_CreatedBy FOREIGN KEY (created_by_user_id)
            REFERENCES dbo.[User](id),
        CONSTRAINT CK_StockIssue_Cost CHECK (total_cost >= 0),
        CONSTRAINT CK_StockIssue_Status
            CHECK (status IN (N'DRAFT', N'CONFIRMED', N'CANCELLED'))
    );
END;
GO

IF OBJECT_ID(N'dbo.[StockIssueDetail]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[StockIssueDetail]
    (
        id                  BIGINT IDENTITY(1,1) NOT NULL,
        stock_issue_id      BIGINT NOT NULL,
        product_variant_id  BIGINT NOT NULL,
        quantity            INT NOT NULL,
        unit_cost           DECIMAL(18,2) NOT NULL,
        line_total          AS CONVERT(DECIMAL(18,2), quantity * unit_cost) PERSISTED,
        CONSTRAINT PK_StockIssueDetail PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_StockIssueDetail_Issue FOREIGN KEY (stock_issue_id)
            REFERENCES dbo.[StockIssue](id),
        CONSTRAINT FK_StockIssueDetail_Variant FOREIGN KEY (product_variant_id)
            REFERENCES dbo.[ProductVariant](id),
        CONSTRAINT CK_StockIssueDetail_Quantity CHECK (quantity > 0),
        CONSTRAINT CK_StockIssueDetail_Cost CHECK (unit_cost >= 0)
    );
END;
GO

-- ==============================================================
-- 06. UNIQUE INDEXES / FK LOOKUP AND REPORTING INDEXES
-- ==============================================================

IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE object_id = OBJECT_ID(N'dbo.[User]') AND name = N'UX_User_Username')
    CREATE UNIQUE INDEX UX_User_Username
    ON dbo.[User](username) WHERE username IS NOT NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE object_id = OBJECT_ID(N'dbo.[User]') AND name = N'UX_User_Email')
    CREATE UNIQUE INDEX UX_User_Email
    ON dbo.[User](email) WHERE email IS NOT NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE object_id = OBJECT_ID(N'dbo.[Customer]') AND name = N'UX_Customer_UserId')
    CREATE UNIQUE INDEX UX_Customer_UserId
    ON dbo.[Customer](user_id) WHERE user_id IS NOT NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE object_id = OBJECT_ID(N'dbo.[DeviceUnit]') AND name = N'UX_DeviceUnit_IMEI')
    CREATE UNIQUE INDEX UX_DeviceUnit_IMEI
    ON dbo.[DeviceUnit](imei) WHERE imei IS NOT NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE object_id = OBJECT_ID(N'dbo.[DeviceUnit]') AND name = N'UX_DeviceUnit_SerialNumber')
    CREATE UNIQUE INDEX UX_DeviceUnit_SerialNumber
    ON dbo.[DeviceUnit](serial_number) WHERE serial_number IS NOT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[UserRole]') AND name = N'IX_UserRole_RoleId')
    CREATE INDEX IX_UserRole_RoleId ON dbo.[UserRole](role_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[Product]') AND name = N'IX_Product_CategoryId')
    CREATE INDEX IX_Product_CategoryId ON dbo.[Product](category_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[ProductVariant]') AND name = N'IX_ProductVariant_ProductId')
    CREATE INDEX IX_ProductVariant_ProductId ON dbo.[ProductVariant](product_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[DeviceUnit]') AND name = N'IX_DeviceUnit_Variant_Status')
    CREATE INDEX IX_DeviceUnit_Variant_Status ON dbo.[DeviceUnit](product_variant_id, status);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[StockReceipt]') AND name = N'IX_StockReceipt_Supplier_Date')
    CREATE INDEX IX_StockReceipt_Supplier_Date ON dbo.[StockReceipt](supplier_id, receipt_date DESC);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[StockReceipt]') AND name = N'IX_StockReceipt_UserId')
    CREATE INDEX IX_StockReceipt_UserId ON dbo.[StockReceipt](created_by_user_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[StockReceiptDetail]') AND name = N'IX_StockReceiptDetail_ReceiptId')
    CREATE INDEX IX_StockReceiptDetail_ReceiptId ON dbo.[StockReceiptDetail](stock_receipt_id, product_variant_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[StockReceiptDetail]') AND name = N'IX_StockReceiptDetail_VariantId')
    CREATE INDEX IX_StockReceiptDetail_VariantId ON dbo.[StockReceiptDetail](product_variant_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[DiscountVariant]') AND name = N'IX_DiscountVariant_VariantId')
    CREATE INDEX IX_DiscountVariant_VariantId ON dbo.[DiscountVariant](product_variant_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[SalesOrder]') AND name = N'IX_SalesOrder_Customer_Date')
    CREATE INDEX IX_SalesOrder_Customer_Date ON dbo.[SalesOrder](customer_id, created_at DESC);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[SalesOrder]') AND name = N'IX_SalesOrder_Status_Date')
    CREATE INDEX IX_SalesOrder_Status_Date ON dbo.[SalesOrder](status, created_at DESC);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[SalesOrder]') AND name = N'IX_SalesOrder_CreatedBy')
    CREATE INDEX IX_SalesOrder_CreatedBy ON dbo.[SalesOrder](created_by_user_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[SalesOrder]') AND name = N'IX_SalesOrder_DiscountId')
    CREATE INDEX IX_SalesOrder_DiscountId ON dbo.[SalesOrder](discount_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[OrderDetail]') AND name = N'IX_OrderDetail_OrderId')
    CREATE INDEX IX_OrderDetail_OrderId ON dbo.[OrderDetail](order_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[OrderDetail]') AND name = N'IX_OrderDetail_VariantId')
    CREATE INDEX IX_OrderDetail_VariantId ON dbo.[OrderDetail](product_variant_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[StockIssue]') AND name = N'IX_StockIssue_OrderId')
    CREATE INDEX IX_StockIssue_OrderId ON dbo.[StockIssue](order_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[StockIssue]') AND name = N'IX_StockIssue_User_Date')
    CREATE INDEX IX_StockIssue_User_Date ON dbo.[StockIssue](created_by_user_id, issue_date DESC);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[StockIssueDetail]') AND name = N'IX_StockIssueDetail_IssueId')
    CREATE INDEX IX_StockIssueDetail_IssueId ON dbo.[StockIssueDetail](stock_issue_id, product_variant_id);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.[StockIssueDetail]') AND name = N'IX_StockIssueDetail_VariantId')
    CREATE INDEX IX_StockIssueDetail_VariantId ON dbo.[StockIssueDetail](product_variant_id);
GO

-- ==============================================================
-- 07. TRANSACTION-SAFE STOCK POSTING
-- Only call for DRAFT documents after all detail lines are entered.
-- An already CONFIRMED document cannot be posted a second time.
-- Application should not change CONFIRMED status/stock_quantity manually.
-- ==============================================================

CREATE OR ALTER PROCEDURE dbo.usp_ConfirmStockReceipt
    @StockReceiptId BIGINT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    BEGIN TRY
        BEGIN TRANSACTION;

        DECLARE @status NVARCHAR(30);
        SELECT @status = status
        FROM dbo.[StockReceipt] WITH (UPDLOCK, HOLDLOCK)
        WHERE id = @StockReceiptId;

        IF @status IS NULL
            THROW 51001, 'StockReceipt does not exist.', 1;
        IF @status <> N'DRAFT'
            THROW 51002, 'Only DRAFT StockReceipt can be confirmed.', 1;

        DECLARE @incoming TABLE
        (
            product_variant_id BIGINT NOT NULL PRIMARY KEY,
            qty BIGINT NOT NULL
        );

        INSERT INTO @incoming (product_variant_id, qty)
        SELECT product_variant_id, SUM(CONVERT(BIGINT, quantity))
        FROM dbo.[StockReceiptDetail] WITH (UPDLOCK, HOLDLOCK)
        WHERE stock_receipt_id = @StockReceiptId
        GROUP BY product_variant_id;

        IF NOT EXISTS (SELECT 1 FROM @incoming)
            THROW 51003, 'StockReceipt has no detail lines.', 1;

        -- Reject quantities larger than INT stock capacity.
        IF EXISTS
        (
            SELECT 1 FROM dbo.[ProductVariant] pv
            JOIN @incoming q ON q.product_variant_id = pv.id
            WHERE q.qty > CONVERT(BIGINT, 2147483647) - pv.stock_quantity
        )
            THROW 51004, 'Receipt would overflow stock_quantity.', 1;

        UPDATE pv
        SET stock_quantity = stock_quantity + CONVERT(INT, q.qty)
        FROM dbo.[ProductVariant] pv
        JOIN @incoming q ON q.product_variant_id = pv.id;

        DECLARE @receiptTotal DECIMAL(18,2);
        SELECT @receiptTotal = COALESCE(SUM(line_total), 0)
        FROM dbo.[StockReceiptDetail]
        WHERE stock_receipt_id = @StockReceiptId;

        UPDATE dbo.[StockReceipt]
        SET total_amount = @receiptTotal, status = N'CONFIRMED'
        WHERE id = @StockReceiptId;

        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
        THROW;
    END CATCH;
END;
GO

CREATE OR ALTER PROCEDURE dbo.usp_ConfirmStockIssue
    @StockIssueId BIGINT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    BEGIN TRY
        BEGIN TRANSACTION;

        DECLARE @status NVARCHAR(30);
        SELECT @status = status
        FROM dbo.[StockIssue] WITH (UPDLOCK, HOLDLOCK)
        WHERE id = @StockIssueId;

        IF @status IS NULL
            THROW 51011, 'StockIssue does not exist.', 1;
        IF @status <> N'DRAFT'
            THROW 51012, 'Only DRAFT StockIssue can be confirmed.', 1;

        DECLARE @outgoing TABLE
        (
            product_variant_id BIGINT NOT NULL PRIMARY KEY,
            qty BIGINT NOT NULL
        );

        INSERT INTO @outgoing (product_variant_id, qty)
        SELECT product_variant_id, SUM(CONVERT(BIGINT, quantity))
        FROM dbo.[StockIssueDetail] WITH (UPDLOCK, HOLDLOCK)
        WHERE stock_issue_id = @StockIssueId
        GROUP BY product_variant_id;

        IF NOT EXISTS (SELECT 1 FROM @outgoing)
            THROW 51013, 'StockIssue has no detail lines.', 1;

        DECLARE @requiredVariants INT;
        SELECT @requiredVariants = COUNT(*) FROM @outgoing;

        -- The UPDATE acquires write locks; quantity predicate prevents
        -- concurrent issues from ever making inventory negative.
        UPDATE pv
        SET stock_quantity = stock_quantity - CONVERT(INT, q.qty)
        FROM dbo.[ProductVariant] pv
        JOIN @outgoing q ON q.product_variant_id = pv.id
        WHERE CONVERT(BIGINT, pv.stock_quantity) >= q.qty;

        IF @@ROWCOUNT <> @requiredVariants
            THROW 51014, 'Insufficient stock for at least one variant.', 1;

        DECLARE @issueTotal DECIMAL(18,2);
        SELECT @issueTotal = COALESCE(SUM(line_total), 0)
        FROM dbo.[StockIssueDetail]
        WHERE stock_issue_id = @StockIssueId;

        UPDATE dbo.[StockIssue]
        SET total_cost = @issueTotal, status = N'CONFIRMED'
        WHERE id = @StockIssueId;

        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
        THROW;
    END CATCH;
END;
GO

-- ==============================================================
-- 08. OPTIONAL ROLE SEED (uncomment when these fit your UC model)
-- ==============================================================
/*
INSERT INTO dbo.[Role] (role_name, description)
SELECT v.role_name, v.description
FROM (VALUES
    (N'ADMIN', N'Quan tri he thong'),
    (N'MANAGER', N'Quan ly'),
    (N'SALES', N'Nhan vien ban hang'),
    (N'WAREHOUSE', N'Nhan vien kho'),
    (N'CUSTOMER', N'Khach hang'),
    (N'CSKH_MARKETING', N'Cham soc khach hang va marketing')
) AS v(role_name, description)
WHERE NOT EXISTS
    (SELECT 1 FROM dbo.[Role] r WHERE r.role_name = v.role_name);
*/

-- ==============================================================
-- 09. USAGE EXAMPLES (read only - do not execute posting as part of setup)
-- ==============================================================
-- EXEC dbo.usp_ConfirmStockReceipt @StockReceiptId = 1;
-- EXEC dbo.usp_ConfirmStockIssue   @StockIssueId   = 1;
-- SELECT * FROM dbo.[ProductVariant] WHERE stock_quantity <= 5;
-- SELECT COUNT(*) AS NumberOfTables
-- FROM sys.tables WHERE schema_id = SCHEMA_ID(N'dbo');

PRINT N'CyberPhoneDB schema is ready (17 original ERD tables).';
GO
