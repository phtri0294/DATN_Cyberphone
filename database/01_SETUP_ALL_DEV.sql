/* CyberPhone_DATN - DEV seed data (run AFTER 00_SETUP_ALL_DEV.sql).
   Safe to re-run: rows are inserted only when their natural key is absent.
   Target guard: this script refuses to run outside Cyberphone_DATN_CODE0083.
   Demo credentials (all accounts): password Demo@123
   admin.demo / manager.demo / staff.demo / customer.demo
   These are development-only credentials; never use them outside DEV.
*/
USE [Cyberphone_DATN_CODE0083];
GO
SET NOCOUNT ON;
SET XACT_ABORT ON;
IF DB_NAME() <> N'Cyberphone_DATN_CODE0083'
    THROW 51100, 'Refusing DEV seed outside Cyberphone_DATN_CODE0083', 1;
IF OBJECT_ID(N'dbo.AppUser', N'U') IS NULL OR OBJECT_ID(N'dbo.Product', N'U') IS NULL
    THROW 51101, 'Run 00_SETUP_ALL_DEV.sql before this seed script', 1;

DECLARE @now DATETIME2(3) = SYSUTCDATETIME();
DECLARE @passwordHash VARCHAR(255) = '$2a$12$hRVpzJ4vPNnLS9k4EdFeveMN8XKSsLdsaQqV2Nae.yEld359YwypO';

BEGIN TRY
    BEGIN TRANSACTION;

    DECLARE @nextRoleId BIGINT = COALESCE((SELECT MAX(id) FROM dbo.Role), 0);
    ;WITH role_seed AS (
        SELECT v.code, v.name, v.description,
               ROW_NUMBER() OVER (ORDER BY v.code) AS row_num
        FROM (VALUES
            ('ADMIN',    N'Quản trị viên', N'Toàn quyền quản trị hệ thống DEV'),
            ('MANAGER',  N'Quản lý',       N'Quản lý vận hành cửa hàng DEV'),
            ('SALES',    N'Nhân viên bán hàng', N'Nhân viên cửa hàng DEV'),
            ('CUSTOMER', N'Khách hàng',    N'Tài khoản khách hàng demo')
        ) v(code, name, description)
        WHERE NOT EXISTS (SELECT 1 FROM dbo.Role x WHERE x.code = v.code)
    )
    INSERT dbo.Role (id, code, name, description)
    SELECT @nextRoleId + row_num, code, name, description FROM role_seed;

    DECLARE @nextUserId BIGINT = COALESCE((SELECT MAX(id) FROM dbo.AppUser), 0);
    ;WITH user_seed AS (
        SELECT v.username, v.email, v.full_name, v.phone,
               ROW_NUMBER() OVER (ORDER BY v.username) AS row_num
        FROM (VALUES
            ('admin.demo',    'admin.demo@cyberphone.local',    N'Admin Demo',     '0900000001'),
            ('manager.demo',  'manager.demo@cyberphone.local',  N'Manager Demo',   '0900000002'),
            ('staff.demo',    'staff.demo@cyberphone.local',    N'Staff Demo',     '0900000003'),
            ('customer.demo', 'customer.demo@cyberphone.local', N'Nguyễn Minh Anh','0900000004'),
            ('customer2.demo','customer2.demo@cyberphone.local',N'Trần Gia Huy',   '0900000005')
        ) v(username, email, full_name, phone)
        WHERE NOT EXISTS (SELECT 1 FROM dbo.AppUser x WHERE x.username = v.username OR x.email = v.email)
    )
    INSERT dbo.AppUser
        (id, username, email, password_hash, full_name, phone, status, role_version, created_at, updated_at)
    SELECT @nextUserId + row_num, username, email, @passwordHash, full_name, phone, 'ACTIVE', 0, @now, @now
    FROM user_seed;

    INSERT dbo.UserRole (user_id, role_id, assigned_by, assigned_at)
    SELECT u.id, r.id, admin_user.id, @now
    FROM (VALUES
        ('admin.demo','ADMIN'),('manager.demo','MANAGER'),('staff.demo','SALES'),
        ('customer.demo','CUSTOMER'),('customer2.demo','CUSTOMER')
    ) v(username, role_code)
    JOIN dbo.AppUser u ON u.username = v.username
    JOIN dbo.Role r ON r.code = v.role_code
    CROSS JOIN (SELECT TOP (1) id FROM dbo.AppUser WHERE username='admin.demo') admin_user
    WHERE NOT EXISTS (SELECT 1 FROM dbo.UserRole ur WHERE ur.user_id=u.id AND ur.role_id=r.id);

    DECLARE @nextCustomerId BIGINT = COALESCE((SELECT MAX(id) FROM dbo.Customer), 0);
    ;WITH customer_seed AS (
        SELECT u.id AS user_id, u.full_name, u.phone, u.email,
               ROW_NUMBER() OVER (ORDER BY u.username) AS row_num
        FROM dbo.AppUser u
        WHERE u.username IN ('customer.demo','customer2.demo')
          AND NOT EXISTS (SELECT 1 FROM dbo.Customer c WHERE c.user_id=u.id)
    )
    INSERT dbo.Customer (id, user_id, full_name, phone, email, auto_tier, created_at, updated_at)
    SELECT @nextCustomerId + row_num, user_id, full_name, phone, email, 'NORMAL', @now, @now
    FROM customer_seed;

    INSERT dbo.Category (id, parent_id, name, slug, status, created_at)
    SELECT v.id, NULL, v.name, v.slug, 'ACTIVE', @now
    FROM (VALUES
        (1,N'Điện thoại', 'dien-thoai'),
        (2,N'Phụ kiện',   'phu-kien')
    ) v(id,name,slug)
    WHERE NOT EXISTS (SELECT 1 FROM dbo.Category c WHERE c.slug=v.slug);

    INSERT dbo.Product (id, category_id, name, slug, product_type, brand_name, description, status, created_at, updated_at)
    SELECT v.id, c.id, v.name, v.slug, 'STANDARD', v.brand_name, v.description, 'ACTIVE', @now, @now
    FROM (VALUES
        (1,'dien-thoai',N'iPhone 16 128GB','iphone-16-128gb',N'Apple',N'Điện thoại Apple iPhone 16 bộ nhớ 128GB, hàng demo.'),
        (2,'dien-thoai',N'Samsung Galaxy S25 256GB','samsung-galaxy-s25-256gb',N'Samsung',N'Smartphone Samsung Galaxy S25 bộ nhớ 256GB, hàng demo.'),
        (3,'dien-thoai',N'Xiaomi Redmi Note 14 256GB','xiaomi-redmi-note-14-256gb',N'Xiaomi',N'Điện thoại Xiaomi Redmi Note 14 bộ nhớ 256GB, hàng demo.'),
        (4,'phu-kien',N'Sạc nhanh USB-C 30W','sac-nhanh-usbc-30w',N'CyberPhone',N'Củ sạc nhanh USB-C 30W tương thích nhiều thiết bị.')
    ) v(id,category_slug,name,slug,brand_name,description)
    JOIN dbo.Category c ON c.slug=v.category_slug
    WHERE NOT EXISTS (SELECT 1 FROM dbo.Product p WHERE p.slug=v.slug);

    INSERT dbo.ProductVariant (id, product_id, sku_code, variant_name, variant_signature, price, sale_price, status, created_at, updated_at)
    SELECT v.id, p.id, v.sku, v.variant_name, v.signature, v.price, v.sale_price, 'ACTIVE', @now, @now
    FROM (VALUES
        (1,'iphone-16-128gb','CP-IP16-128-BLK',N'128GB - Đen','storage=128GB;color=black',21990000,21490000),
        (2,'samsung-galaxy-s25-256gb','CP-S25-256-NVY',N'256GB - Xanh navy','storage=256GB;color=navy',22990000,21990000),
        (3,'xiaomi-redmi-note-14-256gb','CP-RN14-256-BLK',N'256GB - Đen','storage=256GB;color=black',6990000,6790000),
        (4,'sac-nhanh-usbc-30w','CP-CHARGER-30W-WHT',N'Trắng - 30W','power=30W;color=white',490000,NULL)
    ) v(id,product_slug,sku,variant_name,signature,price,sale_price)
    JOIN dbo.Product p ON p.slug=v.product_slug
    WHERE NOT EXISTS (SELECT 1 FROM dbo.ProductVariant pv WHERE pv.sku_code=v.sku);

    INSERT dbo.VariantAttribute (variant_id, attribute_code, attribute_value)
    SELECT pv.id, a.attribute_code, a.attribute_value
    FROM (VALUES
        ('CP-IP16-128-BLK','STORAGE',N'128GB'),('CP-IP16-128-BLK','COLOR',N'Đen'),
        ('CP-S25-256-NVY','STORAGE',N'256GB'),('CP-S25-256-NVY','COLOR',N'Xanh navy'),
        ('CP-RN14-256-BLK','STORAGE',N'256GB'),('CP-RN14-256-BLK','COLOR',N'Đen'),
        ('CP-CHARGER-30W-WHT','POWER',N'30W'),('CP-CHARGER-30W-WHT','COLOR',N'Trắng')
    ) a(sku,attribute_code,attribute_value)
    JOIN dbo.ProductVariant pv ON pv.sku_code=a.sku
    WHERE NOT EXISTS (SELECT 1 FROM dbo.VariantAttribute x WHERE x.variant_id=pv.id AND x.attribute_code=a.attribute_code);

    INSERT dbo.ProductImage (id, product_id, variant_id, image_url, alt_text, sort_order, is_primary, created_at)
    SELECT v.id, p.id, pv.id, v.image_url, v.alt_text, 0, 1, @now
    FROM (VALUES
        (1,'iphone-16-128gb','CP-IP16-128-BLK',N'https://images.unsplash.com/photo-1727019033295-3e9945a3a6d7?auto=format&fit=crop&w=900&q=80',N'iPhone 16'),
        (2,'samsung-galaxy-s25-256gb','CP-S25-256-NVY',N'https://images.unsplash.com/photo-1598327105666-5b89351aff97?auto=format&fit=crop&w=900&q=80',N'Samsung Galaxy'),
        (3,'xiaomi-redmi-note-14-256gb','CP-RN14-256-BLK',N'https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=900&q=80',N'Xiaomi Redmi'),
        (4,'sac-nhanh-usbc-30w','CP-CHARGER-30W-WHT',N'https://images.unsplash.com/photo-1583863788434-e58a36330cf0?auto=format&fit=crop&w=900&q=80',N'Sạc nhanh USB-C')
    ) v(id,product_slug,sku,image_url,alt_text)
    JOIN dbo.Product p ON p.slug=v.product_slug
    JOIN dbo.ProductVariant pv ON pv.sku_code=v.sku
    WHERE NOT EXISTS (SELECT 1 FROM dbo.ProductImage i WHERE i.product_id=p.id AND i.variant_id=pv.id AND i.is_primary=1);

    INSERT dbo.InventoryBalance (variant_id, on_hand, reserved, version, updated_at)
    SELECT pv.id, v.on_hand, 0, 0, @now
    FROM (VALUES ('CP-IP16-128-BLK',12),('CP-S25-256-NVY',9),('CP-RN14-256-BLK',20),('CP-CHARGER-30W-WHT',35)) v(sku,on_hand)
    JOIN dbo.ProductVariant pv ON pv.sku_code=v.sku
    WHERE NOT EXISTS (SELECT 1 FROM dbo.InventoryBalance b WHERE b.variant_id=pv.id);

    INSERT dbo.Discount (id, code, name, discount_type, discount_value, max_discount, min_merchandise_amount, usage_limit, usage_count, start_at, end_at, status, version, created_at, updated_at)
    SELECT 1,'DEMO50K',N'Ưu đãi demo 50.000đ','AMOUNT',50000,50000,500000,100,0,DATEADD(day,-1,@now),DATEADD(day,30,@now),'ACTIVE',0,@now,@now
    WHERE NOT EXISTS (SELECT 1 FROM dbo.Discount WHERE code='DEMO50K');

    INSERT dbo.Supplier (id, supplier_code, name, phone, email, address, status, created_at)
    SELECT 1,'SUP-DEMO-001',N'Nhà cung cấp demo CyberPhone','02800000001','supplier@cyberphone.local',N'Địa chỉ mẫu - dữ liệu DEV','ACTIVE',@now
    WHERE NOT EXISTS (SELECT 1 FROM dbo.Supplier WHERE supplier_code='SUP-DEMO-001');

    INSERT dbo.CartItem (id, user_id, variant_id, quantity, created_at, updated_at)
    SELECT v.id, u.id, pv.id, v.quantity, @now, @now
    FROM (VALUES (1,'customer.demo','CP-IP16-128-BLK',1),(2,'customer.demo','CP-CHARGER-30W-WHT',1)) v(id,username,sku,quantity)
    JOIN dbo.AppUser u ON u.username=v.username
    JOIN dbo.ProductVariant pv ON pv.sku_code=v.sku
    WHERE NOT EXISTS (SELECT 1 FROM dbo.CartItem c WHERE c.user_id=u.id AND c.variant_id=pv.id);

    INSERT dbo.ProductFavorite (user_id, product_id, created_at)
    SELECT u.id,p.id,@now
    FROM dbo.AppUser u JOIN dbo.Product p ON p.slug='iphone-16-128gb'
    WHERE u.username='customer.demo'
      AND NOT EXISTS (SELECT 1 FROM dbo.ProductFavorite f WHERE f.user_id=u.id AND f.product_id=p.id);

    /* Seed uses explicit stable IDs; keep generated IDs above seeded/existing rows. */
    DECLARE @sequences TABLE (sequence_name SYSNAME, table_name SYSNAME);
    INSERT @sequences (sequence_name, table_name) VALUES
        (N'Seq_AppUser_Id',N'AppUser'),(N'Seq_Customer_Id',N'Customer'),
        (N'Seq_Category_Id',N'Category'),(N'Seq_Product_Id',N'Product'),
        (N'Seq_ProductVariant_Id',N'ProductVariant'),(N'Seq_ProductImage_Id',N'ProductImage'),
        (N'Seq_Discount_Id',N'Discount'),(N'Seq_Supplier_Id',N'Supplier'),
        (N'Seq_CartItem_Id',N'CartItem');
    DECLARE @sequence SYSNAME, @table SYSNAME, @current BIGINT, @next BIGINT, @sql NVARCHAR(400);
    DECLARE sequence_cursor CURSOR LOCAL FAST_FORWARD FOR
        SELECT sequence_name, table_name FROM @sequences;
    OPEN sequence_cursor;
    FETCH NEXT FROM sequence_cursor INTO @sequence, @table;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        IF OBJECT_ID(N'dbo.' + @sequence, N'SO') IS NOT NULL
        BEGIN
            SELECT @current = TRY_CONVERT(BIGINT, current_value)
            FROM sys.sequences WHERE object_id = OBJECT_ID(N'dbo.' + @sequence);
            SET @sql = N'SELECT @n = COALESCE(MAX(id),0) + 1 FROM dbo.' + QUOTENAME(@table) + N';';
            EXEC sys.sp_executesql @sql, N'@n BIGINT OUTPUT', @n=@next OUTPUT;
            IF @current IS NULL OR @current < @next - 1
            BEGIN
                SET @sql = N'ALTER SEQUENCE dbo.' + QUOTENAME(@sequence) + N' RESTART WITH ' + CONVERT(NVARCHAR(30), @next) + N';';
                EXEC sys.sp_executesql @sql;
            END;
        END;
        FETCH NEXT FROM sequence_cursor INTO @sequence, @table;
    END;
    CLOSE sequence_cursor;
    DEALLOCATE sequence_cursor;

    COMMIT TRANSACTION;
    PRINT 'CyberPhone DEV demo seed completed (safe to run again).';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
