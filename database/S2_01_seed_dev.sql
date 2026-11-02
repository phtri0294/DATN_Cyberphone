-- CyberPhone | Task: S2-01 | Owner theo roadmap: Gia | Chức năng: optional dev-only catalog and roles.
-- DO NOT RUN in production. Idempotent only on an isolated demo database.
USE [CyberPhoneDB];
GO
INSERT INTO dbo.[Role] (role_name, description)
SELECT s.role_name, s.description
FROM (VALUES (N'ADMIN',N'Quản trị'),(N'CUSTOMER',N'Khách hàng'),
             (N'MANAGER',N'Quản lý'),(N'SALES',N'Bán hàng'),
             (N'WAREHOUSE',N'Kho'),(N'CSKH_MARKETING',N'CSKH/Marketing')) s(role_name,description)
WHERE NOT EXISTS (SELECT 1 FROM dbo.[Role] r WHERE r.role_name=s.role_name);
GO
IF NOT EXISTS (SELECT 1 FROM dbo.[Category] WHERE category_name=N'iPhone')
    INSERT INTO dbo.[Category] (category_name, description, is_active)
    VALUES (N'iPhone',N'Danh mục demo iPhone',1);
GO
IF NOT EXISTS (SELECT 1 FROM dbo.[Product] WHERE name=N'iPhone 15 Demo')
    INSERT INTO dbo.[Product] (category_id,name,brand,description,is_active)
    SELECT TOP (1) id,N'iPhone 15 Demo',N'Apple',N'Sản phẩm thử nghiệm, giá minh họa không phải giá bán thực tế',1
    FROM dbo.[Category] WHERE category_name=N'iPhone';
GO
IF NOT EXISTS (SELECT 1 FROM dbo.[ProductVariant] WHERE sku='IP15-DEMO-128-BL')
    INSERT INTO dbo.[ProductVariant] (product_id,sku,color,storage,ram,price,img_url,status)
    SELECT TOP (1) id,'IP15-DEMO-128-BL',N'Blue',N'128GB',N'6GB',18990000,NULL,N'ACTIVE'
    FROM dbo.[Product] WHERE name=N'iPhone 15 Demo';
GO
-- NOTE: stock_quantity DEFAULT 0. Do NOT seed inventory by UPDATE;
-- Sprint 4 procedures will manage stock posting and audit later.
