/* CODE0083 role-permission storage and baseline grants.
   Run after 00_SETUP_ALL_DEV.sql (and before starting the backend).
   Safe to re-run; only missing role/permission grants are inserted.
   This script may be applied to an existing isolated CODE0083 DEV database without reset.
*/
USE [Cyberphone_DATN_CODE0083];
GO
SET NOCOUNT ON;
SET XACT_ABORT ON;
IF DB_NAME() <> N'Cyberphone_DATN_CODE0083'
    THROW 51800, 'Refusing role-permission setup outside Cyberphone_DATN_CODE0083', 1;
IF OBJECT_ID(N'dbo.Role', N'U') IS NULL
    THROW 51801, 'Run 00_SETUP_ALL_DEV.sql before role-permission setup', 1;
IF OBJECT_ID(N'dbo.RolePermission', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.RolePermission (
        role_id BIGINT NOT NULL,
        permission_code VARCHAR(50) NOT NULL,
        granted BIT NOT NULL,
        CONSTRAINT PK_RolePermission PRIMARY KEY (role_id, permission_code),
        CONSTRAINT FK_RolePermission_Role FOREIGN KEY (role_id) REFERENCES dbo.Role(id)
    );
END;
ELSE IF COL_LENGTH(N'dbo.RolePermission', N'role_id') IS NULL
     OR COL_LENGTH(N'dbo.RolePermission', N'permission_code') IS NULL
     OR COL_LENGTH(N'dbo.RolePermission', N'granted') IS NULL
    THROW 51802, 'Existing RolePermission table does not match CODE0083 schema; inspect before repair', 1;

BEGIN TRY
    BEGIN TRANSACTION;
    ;WITH permission_seed AS (
        SELECT v.role_code, v.permission_code
        FROM (VALUES
            ('ADMIN','DASHBOARD_VIEW'),('ADMIN','REPORT_VIEW'),('ADMIN','PAYMENT_VIEW'),
            ('ADMIN','ORDER_VIEW'),('ADMIN','ORDER_MANAGE'),('ADMIN','ORDER_CREATE'),('ADMIN','PAYMENT_MANAGE'),
            ('ADMIN','WAREHOUSE_VIEW'),('ADMIN','WAREHOUSE_MANAGE'),('ADMIN','PRODUCT_VIEW'),
            ('ADMIN','PRODUCT_CREATE'),('ADMIN','PRODUCT_UPDATE'),('ADMIN','CATEGORY_VIEW'),
            ('ADMIN','CATEGORY_CREATE'),('ADMIN','CATEGORY_UPDATE'),('ADMIN','CUSTOMER_VIEW'),
            ('ADMIN','USER_MANAGE'),('ADMIN','PERMISSION_MANAGE'),('ADMIN','REVIEW_MODERATE'),
            ('ADMIN','DISCOUNT_MANAGE'),('ADMIN','FAVORITE_STATS'),('ADMIN','IMAGE_MANAGE'),('ADMIN','CHAT_SUPPORT'),
            ('MANAGER','DASHBOARD_VIEW'),('MANAGER','REPORT_VIEW'),('MANAGER','PAYMENT_VIEW'),
            ('MANAGER','ORDER_VIEW'),('MANAGER','ORDER_MANAGE'),('MANAGER','ORDER_CREATE'),('MANAGER','PAYMENT_MANAGE'),
            ('MANAGER','WAREHOUSE_VIEW'),('MANAGER','WAREHOUSE_MANAGE'),('MANAGER','PRODUCT_VIEW'),
            ('MANAGER','PRODUCT_CREATE'),('MANAGER','PRODUCT_UPDATE'),('MANAGER','CATEGORY_VIEW'),
            ('MANAGER','CATEGORY_CREATE'),('MANAGER','CATEGORY_UPDATE'),('MANAGER','CUSTOMER_VIEW'),
            ('MANAGER','REVIEW_MODERATE'),('MANAGER','DISCOUNT_MANAGE'),('MANAGER','FAVORITE_STATS'),
            ('MANAGER','IMAGE_MANAGE'),('MANAGER','CHAT_SUPPORT'),
            ('SALES','ORDER_VIEW'),('SALES','ORDER_MANAGE'),('SALES','ORDER_CREATE'),('SALES','PAYMENT_VIEW'),
            ('SALES','PAYMENT_MANAGE'),('SALES','CUSTOMER_VIEW'),
            ('CUSTOMER','ORDER_CREATE'),
            ('WAREHOUSE','ORDER_VIEW'),('WAREHOUSE','ORDER_MANAGE'),
            ('WAREHOUSE','WAREHOUSE_VIEW'),('WAREHOUSE','WAREHOUSE_MANAGE')
        ) v(role_code, permission_code)
    )
    INSERT dbo.RolePermission (role_id, permission_code, granted)
    SELECT r.id, p.permission_code, 1
    FROM permission_seed p
    JOIN dbo.Role r ON r.code = p.role_code
    WHERE NOT EXISTS (
        SELECT 1 FROM dbo.RolePermission existing
        WHERE existing.role_id = r.id AND existing.permission_code = p.permission_code
    );
    COMMIT TRANSACTION;
    PRINT 'CODE0083 role-permission storage and baseline grants are ready.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
