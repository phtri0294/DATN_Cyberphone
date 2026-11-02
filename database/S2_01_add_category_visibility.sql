-- CyberPhone | Task: S2-01 / S2-07 | Owner theo roadmap: Gia / Tuấn
-- MINIMAL ADDITIVE MIGRATION: preserve 17-table original ERD and existing data.
-- First apply original CyberPhone_SQLServer_Full.sql on a dev/test database.
USE [CyberPhoneDB];
GO
IF COL_LENGTH('dbo.Category', 'is_active') IS NULL
BEGIN
    ALTER TABLE dbo.[Category]
      ADD is_active BIT NOT NULL CONSTRAINT DF_Category_IsActive DEFAULT (1) WITH VALUES;
END;
GO
-- Validation: SELECT id, category_name, is_active FROM dbo.Category;
-- Rollback / restore (manually, after backup and review):
-- ALTER TABLE dbo.Category DROP CONSTRAINT DF_Category_IsActive;
-- ALTER TABLE dbo.Category DROP COLUMN is_active;
-- Dropping this column discards hide state: prefer restoring your tested backup.
