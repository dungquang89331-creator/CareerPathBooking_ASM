-- Run on CareerPathBooking before starting this version; preserves all existing accounts.
USE [CareerPathBooking];
GO
IF OBJECT_ID(N'dbo.ConsultantAccountActions',N'U') IS NULL
BEGIN
 CREATE TABLE dbo.ConsultantAccountActions (
 Id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
 Actor NVARCHAR(50) NOT NULL, TargetUsername NVARCHAR(50) NOT NULL,
 Reason NVARCHAR(500) NOT NULL, ActionTime DATETIME2 NOT NULL,
 BeforeActive BIT NOT NULL, AfterActive BIT NOT NULL, Outcome NVARCHAR(20) NOT NULL
 );
END;
GO

IF COL_LENGTH(N'dbo.Accounts',N'SessionVersion') IS NULL
 ALTER TABLE dbo.Accounts ADD SessionVersion BIGINT NOT NULL CONSTRAINT DF_Accounts_SessionVersion DEFAULT(0);
GO
