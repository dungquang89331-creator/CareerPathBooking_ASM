-- CAREERPATH BOOKING - SQL SERVER / SSMS - BAN GOM DUY NHAT
-- Chay TOAN BO file nay bang Execute (F5), khong boi den rieng mot doan.
-- Cai moi: tao CareerPathBooking + du lieu demo (admin/student/consultant: 123456).
-- Database cu: bo sung schema OTP va cac schema con thieu; giu mat khau, email,
-- trang thai tai khoan va du lieu nghiep vu hien co.
-- Sao luu database truoc khi nang cap. Khong DROP DATABASE; chi sua lien ket demo gan tran neu khop mau cu.
-- Chi dung cho ASM/local-demo. Khong dung mat khau demo tren production.
-- Mac dinh KHONG dat lai mat khau demo. Tuy chon sua demo nam gan cuoi file.
-- SMTP can App Password; OTP key tu tao khi local-demo. Khong dung file nay cho production.
USE master;
GO
IF DB_ID(N'CareerPathBooking_ASM_TEST') IS NULL CREATE DATABASE [CareerPathBooking_ASM_TEST];
GO
USE [CareerPathBooking_ASM_TEST];
GO
SET XACT_ABORT ON;
IF OBJECT_ID('tempdb..#CPFresh') IS NOT NULL DROP TABLE #CPFresh;
CREATE TABLE #CPFresh (Fresh BIT NOT NULL);
INSERT #CPFresh SELECT CASE WHEN OBJECT_ID(N'dbo.Accounts',N'U') IS NULL AND OBJECT_ID(N'dbo.ConsultationPackages',N'U') IS NULL THEN 1 ELSE 0 END;
GO
IF OBJECT_ID(N'dbo.ConsultationCategories',N'U') IS NULL
CREATE TABLE dbo.ConsultationCategories (
 Id NVARCHAR(20) NOT NULL PRIMARY KEY, Name NVARCHAR(100) NOT NULL UNIQUE
);
IF OBJECT_ID(N'dbo.ConsultationPackages',N'U') IS NULL
CREATE TABLE dbo.ConsultationPackages (
 Id INT IDENTITY(1,1) PRIMARY KEY, Name NVARCHAR(150) NOT NULL,
 Image NVARCHAR(255) NULL, Price FLOAT NOT NULL CHECK(Price>=0),
 Duration INT NOT NULL CHECK(Duration BETWEEN 15 AND 480), Description NVARCHAR(500) NULL,
 Active BIT NOT NULL DEFAULT 1, CategoryId NVARCHAR(20) NOT NULL,
 CONSTRAINT FK_Package_Category FOREIGN KEY(CategoryId) REFERENCES dbo.ConsultationCategories(Id)
);
IF OBJECT_ID(N'dbo.Consultants',N'U') IS NULL
CREATE TABLE dbo.Consultants (
 Id INT IDENTITY(1,1) PRIMARY KEY, FullName NVARCHAR(100) NOT NULL,
 Email NVARCHAR(100) NOT NULL UNIQUE, Specialty NVARCHAR(100) NULL, Active BIT NOT NULL DEFAULT 1
);
IF OBJECT_ID(N'dbo.Accounts',N'U') IS NULL
CREATE TABLE dbo.Accounts (
 Username NVARCHAR(50) PRIMARY KEY, [Password] NVARCHAR(100) NOT NULL,
 Fullname NVARCHAR(100) NOT NULL, Email NVARCHAR(100) NOT NULL UNIQUE,
 [Role] NVARCHAR(20) NOT NULL CHECK([Role] IN ('CUSTOMER','CONSULTANT','ADMIN')),
 Active BIT NOT NULL DEFAULT 1,
 EmailVerified BIT NOT NULL CONSTRAINT DF_Accounts_EmailVerified DEFAULT(0)
);
IF OBJECT_ID(N'dbo.Bookings',N'U') IS NULL
CREATE TABLE dbo.Bookings (
 Id BIGINT IDENTITY(1,1) PRIMARY KEY, Username NVARCHAR(50) NOT NULL,
 BookingDate DATE NOT NULL, [Status] NVARCHAR(30) NOT NULL DEFAULT 'NEW'
 CHECK([Status] IN ('NEW','CONFIRMED','DONE','CANCELLED')),
 Note NVARCHAR(255) NULL,
 CONSTRAINT FK_Booking_Account FOREIGN KEY(Username) REFERENCES dbo.Accounts(Username)
);
GO
-- Select your existing CareerPath database in SSMS before running this file.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('dbo.Accounts','U') IS NULL OR OBJECT_ID('dbo.Bookings','U') IS NULL
    THROW 51000,'Select the CareerPath database first.',1;
-- Replace the original single-column role check, including SQL Server auto-generated names.
DECLARE @drop nvarchar(max)=N'';
SELECT @drop+=N'ALTER TABLE dbo.Accounts DROP CONSTRAINT '+QUOTENAME(name)+N';'
FROM sys.check_constraints
WHERE parent_object_id=OBJECT_ID('dbo.Accounts')
AND (parent_column_id=COLUMNPROPERTY(OBJECT_ID('dbo.Accounts'),'Role','ColumnId')
 OR name='CK_CareerPath_Role')
AND (definition LIKE '%STUDENT%' OR name='CK_CareerPath_Role');
EXEC sys.sp_executesql @drop;
UPDATE dbo.Accounts SET [Role]='CUSTOMER' WHERE [Role]='STUDENT';
ALTER TABLE dbo.Accounts WITH CHECK ADD CONSTRAINT CK_CareerPath_Role CHECK ([Role] IN ('ADMIN','CONSULTANT','CUSTOMER'));
IF COL_LENGTH('dbo.Bookings','PaymentMethod') IS NULL
    ALTER TABLE dbo.Bookings ADD PaymentMethod nvarchar(16) NULL;
-- Keep password rotation and verified email status available to the owner.
EXEC sys.sp_executesql N'
CREATE OR ALTER TRIGGER dbo.CP_ProtectRoot ON dbo.Accounts
AFTER UPDATE, DELETE AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (
        SELECT Username,Fullname,Email,[Role],Active FROM deleted WHERE Username=N''admin''
        EXCEPT
        SELECT Username,Fullname,Email,[Role],Active FROM inserted WHERE Username=N''admin''
    )
        THROW 51001, ''The root administrator is protected.'', 1;
END';
COMMIT;
GO
SELECT Username,[Role],Active FROM dbo.Accounts WHERE Username IN ('admin','student');

GO
IF OBJECT_ID(N'dbo.BookingDetails',N'U') IS NULL
CREATE TABLE dbo.BookingDetails (
 Id BIGINT IDENTITY(1,1) PRIMARY KEY, BookingId BIGINT NOT NULL,
 PackageId INT NOT NULL, ConsultantId INT NOT NULL,
 Price FLOAT NOT NULL CHECK(Price>=0), PreferredDate DATE NOT NULL,
 PreferredTime NVARCHAR(20) NOT NULL, Paid BIT NOT NULL DEFAULT 0,
 CONSTRAINT FK_Detail_Booking FOREIGN KEY(BookingId) REFERENCES dbo.Bookings(Id),
 CONSTRAINT FK_Detail_Package FOREIGN KEY(PackageId) REFERENCES dbo.ConsultationPackages(Id),
 CONSTRAINT FK_Detail_Consultant FOREIGN KEY(ConsultantId) REFERENCES dbo.Consultants(Id)
);
IF OBJECT_ID(N'dbo.ConsultantAccounts',N'U') IS NULL
CREATE TABLE dbo.ConsultantAccounts (
 Username NVARCHAR(50) PRIMARY KEY, ConsultantId INT NOT NULL UNIQUE,
 CONSTRAINT FK_CA_Account FOREIGN KEY(Username) REFERENCES dbo.Accounts(Username),
 CONSTRAINT FK_CA_Consultant FOREIGN KEY(ConsultantId) REFERENCES dbo.Consultants(Id)
);
IF OBJECT_ID(N'dbo.ConsultantPackages',N'U') IS NULL
CREATE TABLE dbo.ConsultantPackages (
 Id BIGINT IDENTITY(1,1) PRIMARY KEY, ConsultantId INT NOT NULL, PackageId INT NOT NULL,
 CONSTRAINT UQ_ConsultantPackage UNIQUE(ConsultantId,PackageId),
 CONSTRAINT FK_CP_Consultant FOREIGN KEY(ConsultantId) REFERENCES dbo.Consultants(Id),
 CONSTRAINT FK_CP_Package FOREIGN KEY(PackageId) REFERENCES dbo.ConsultationPackages(Id)
);
IF OBJECT_ID(N'dbo.BookingContacts',N'U') IS NULL
CREATE TABLE dbo.BookingContacts (
 BookingId BIGINT PRIMARY KEY, FullName NVARCHAR(100) NOT NULL, Email NVARCHAR(100) NOT NULL,
 Phone NVARCHAR(15) NOT NULL, AttachmentPath NVARCHAR(255) NULL,
 CONSTRAINT FK_Contact_Booking FOREIGN KEY(BookingId) REFERENCES dbo.Bookings(Id)
);
IF OBJECT_ID(N'dbo.NotificationOutbox',N'U') IS NULL
CREATE TABLE dbo.NotificationOutbox (
 Id BIGINT IDENTITY(1,1) PRIMARY KEY, BookingId BIGINT NOT NULL,
 Channel NVARCHAR(10) NOT NULL CHECK(Channel IN ('EMAIL','ZALO')),
 EventType NVARCHAR(20) NOT NULL, Destination NVARCHAR(120) NULL,
 [Status] NVARCHAR(15) NOT NULL DEFAULT 'PENDING', Attempts INT NOT NULL DEFAULT 0,
 LastError NVARCHAR(500) NULL, CreatedAt DATETIME2 NOT NULL DEFAULT SYSDATETIME(), SentAt DATETIME2 NULL,
 CONSTRAINT FK_Notification_Booking FOREIGN KEY(BookingId) REFERENCES dbo.Bookings(Id),
 CONSTRAINT UQ_Notification UNIQUE(BookingId,Channel,EventType)
);
IF OBJECT_ID(N'dbo.PasswordResetTokens',N'U') IS NULL
CREATE TABLE dbo.PasswordResetTokens (
 Id BIGINT IDENTITY(1,1) PRIMARY KEY, Username NVARCHAR(50) NOT NULL,
 TokenHash NVARCHAR(64) NOT NULL UNIQUE, ExpiresAt DATETIME2 NOT NULL, Used BIT NOT NULL DEFAULT 0,
 CONSTRAINT FK_Reset_Account FOREIGN KEY(Username) REFERENCES dbo.Accounts(Username)
);
GO

-- Extend legacy text password column only when too short for current Entity.
IF EXISTS (SELECT 1 FROM sys.columns WHERE object_id=OBJECT_ID(N'dbo.Accounts') AND name=N'Password'
 AND ((system_type_id=231 AND max_length BETWEEN 1 AND 199) OR (system_type_id=167 AND max_length BETWEEN 1 AND 99)))
 ALTER TABLE dbo.Accounts ALTER COLUMN [Password] NVARCHAR(100) NOT NULL;
GO

-- OTP migration: fresh and existing database.
-- CareerPath Booking: non-destructive, repeatable migration for OTP recovery.
USE [CareerPathBooking_ASM_TEST];
GO
SET XACT_ABORT ON;
BEGIN TRY
 BEGIN TRANSACTION;
 IF OBJECT_ID(N'dbo.Accounts',N'U') IS NULL THROW 51000,N'Accounts missing; review preceding schema creation errors.',1;
 IF COL_LENGTH(N'dbo.Accounts',N'EmailVerified') IS NULL
  ALTER TABLE dbo.Accounts ADD EmailVerified BIT NOT NULL CONSTRAINT DF_Accounts_EmailVerified DEFAULT(0);
 IF OBJECT_ID(N'dbo.PasswordResetRequests',N'U') IS NULL
 BEGIN
  CREATE TABLE dbo.PasswordResetRequests (
   Id NVARCHAR(36) NOT NULL PRIMARY KEY, Username NVARCHAR(50) NOT NULL,
   Purpose NVARCHAR(16) NOT NULL CHECK(Purpose IN ('RESET','VERIFY')),
   OtpHash NVARCHAR(64) NOT NULL, CredentialStamp NVARCHAR(64) NOT NULL,
   CreatedAt DATETIME2 NOT NULL, ExpiresAt DATETIME2 NOT NULL,
   VerifiedAt DATETIME2 NULL, UsedAt DATETIME2 NULL,
   FailedAttempts INT NOT NULL DEFAULT(0) CHECK(FailedAttempts BETWEEN 0 AND 5),
   ResetTokenHash NVARCHAR(64) NULL, ResetTokenExpiresAt DATETIME2 NULL,
   CONSTRAINT FK_Recovery_Account FOREIGN KEY(Username) REFERENCES dbo.Accounts(Username) ON DELETE CASCADE
  );
  CREATE INDEX IX_Recovery_AccountCreated ON dbo.PasswordResetRequests(Username,CreatedAt DESC);
  CREATE INDEX IX_Recovery_Created ON dbo.PasswordResetRequests(CreatedAt);
 END;
 -- Previous link-based reset tokens are no longer accepted by the application.
 COMMIT;
END TRY
BEGIN CATCH
 IF @@TRANCOUNT>0 ROLLBACK;
 THROW;
END CATCH;
GO

BEGIN TRY
BEGIN TRANSACTION;
IF EXISTS(SELECT 1 FROM #CPFresh WHERE Fresh=1)
BEGIN
IF NOT EXISTS(SELECT 1 FROM dbo.ConsultationCategories)
INSERT INTO dbo.ConsultationCategories(Id,Name) VALUES
(N'ACADEMIC',N'Học tập & chuyên ngành'),(N'CAREER',N'Định hướng nghề nghiệp'),
(N'SKILL',N'Kỹ năng mềm'),(N'STARTUP',N'Khởi nghiệp'),(N'WELLBEING',N'Cân bằng học tập');

IF NOT EXISTS(SELECT 1 FROM dbo.ConsultationPackages)
INSERT INTO dbo.ConsultationPackages(Name,Image,Price,Duration,Description,Active,CategoryId) VALUES
(N'Lộ trình học tập cá nhân',N'https://images.unsplash.com/photo-1523240795612-9a054b0db644?w=900&auto=format&fit=crop',149000,45,N'Xây dựng kế hoạch học tập theo năng lực và mục tiêu từng học kỳ.',1,N'ACADEMIC'),
(N'Tư vấn chọn chuyên ngành',N'https://images.unsplash.com/photo-1552664730-d307ca884978?w=900&auto=format&fit=crop',199000,60,N'So sánh các chuyên ngành và chọn hướng phát triển phù hợp.',1,N'ACADEMIC'),
(N'Định hướng nghề nghiệp 1:1',N'https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=900&auto=format&fit=crop',299000,60,N'Khám phá nghề phù hợp, thiết lập mục tiêu công việc và phát triển kỹ năng.',1,N'CAREER'),
(N'Review CV và Portfolio',N'https://images.unsplash.com/photo-1522202176988-66273c2fd55f?w=900&auto=format&fit=crop',249000,45,N'Góp ý CV và portfolio theo yêu cầu doanh nghiệp, tối ưu cách trình bày.',1,N'CAREER'),
(N'Luyện phỏng vấn thực chiến',N'https://images.unsplash.com/photo-1551836022-d5d88e9218df?w=900&auto=format&fit=crop',349000,90,N'Mô phỏng phỏng vấn, phản hồi chi tiết và lập kế hoạch cải thiện.',1,N'CAREER'),
(N'Kỹ năng giao tiếp tự tin',N'https://images.unsplash.com/photo-1521737711867-e3b97375f902?w=900&auto=format&fit=crop',199000,60,N'Rèn luyện thuyết trình, giao tiếp và quản lý sự lo lắng.',1,N'SKILL'),
(N'Quản lý thời gian hiệu quả',N'https://images.unsplash.com/photo-1521791136064-7986c2920216?w=900&auto=format&fit=crop',149000,45,N'Xác định ưu tiên, lịch biểu học tập và giảm trì hoãn.',1,N'SKILL'),
(N'Chuẩn bị thực tập và đi làm',N'https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?w=900&auto=format&fit=crop',279000,60,N'Lộ trình tìm thực tập, tối ưu hồ sơ và kỹ năng làm việc nhóm.',1,N'CAREER'),
(N'Học bổng và du học',N'https://images.unsplash.com/photo-1506784983877-45594efa4cbe?w=900&auto=format&fit=crop',399000,90,N'Đánh giá hồ sơ, kế hoạch học ngoại ngữ và lựa chọn học bổng.',1,N'ACADEMIC'),
(N'Phát triển kỹ năng lãnh đạo',N'https://images.unsplash.com/photo-1541339907198-e08756dedf3f?w=900&auto=format&fit=crop',249000,60,N'Tư duy lãnh đạo và phối hợp nhóm trong dự án sinh viên.',1,N'SKILL'),
(N'Tư vấn dự án khởi nghiệp',N'https://images.unsplash.com/photo-1517245386807-bb43f82c33c4?w=900&auto=format&fit=crop',349000,90,N'Kiểm chứng ý tưởng, lập mô hình kinh doanh và pitch deck.',1,N'STARTUP'),
(N'Cân bằng học tập và cuộc sống',N'https://images.unsplash.com/photo-1531482615713-2afd69097998?w=900&auto=format&fit=crop',179000,45,N'Sắp xếp lịch học và xây dựng thói quen bền vững.',1,N'WELLBEING');

IF NOT EXISTS(SELECT 1 FROM dbo.Consultants)
INSERT INTO dbo.Consultants(FullName,Email,Specialty,Active) VALUES
(N'Nguyễn Minh Anh',N'minhanh@careerpath.demo',N'Định hướng học tập',1),
(N'Trần Khánh Linh',N'khanhlinh@careerpath.demo',N'Tư vấn nghề nghiệp',1),
(N'Lê Quốc Bảo',N'quocbao@careerpath.demo',N'Kỹ năng & phỏng vấn',1),
(N'Phạm Ngọc Hà',N'ngocha@careerpath.demo',N'Khởi nghiệp & phát triển',1);
IF NOT EXISTS(SELECT 1 FROM dbo.Accounts WHERE Username=N'admin')
INSERT INTO dbo.Accounts(Username,[Password],Fullname,Email,[Role],Active) VALUES(N'admin',N'123456',N'Quản trị CareerPath',N'admin@careerpath.demo',N'ADMIN',1);
IF NOT EXISTS(SELECT 1 FROM dbo.Accounts WHERE Username=N'student')
INSERT INTO dbo.Accounts(Username,[Password],Fullname,Email,[Role],Active) VALUES(N'student',N'123456',N'Sinh viên Demo',N'student@careerpath.demo',N'CUSTOMER',1);
IF NOT EXISTS(SELECT 1 FROM dbo.Accounts WHERE Username=N'consultant')
INSERT INTO dbo.Accounts(Username,[Password],Fullname,Email,[Role],Active) VALUES(N'consultant',N'123456',N'Chuyên viên Demo',N'consultant@careerpath.demo',N'CONSULTANT',1);

IF NOT EXISTS(SELECT 1 FROM dbo.ConsultantAccounts WHERE Username=N'consultant')
INSERT INTO dbo.ConsultantAccounts(Username,ConsultantId)
SELECT N'consultant',Id FROM dbo.Consultants WHERE Email=N'minhanh@careerpath.demo';
-- Additional existing demo experts; their editorial team cards are separate.
INSERT dbo.Consultants(FullName,Email,Specialty,Active) VALUES
(N'Nguyễn Quang Tú',N'nguyen-quang-tu@example.invalid',N'Công nghệ & chuyển đổi số',1),
(N'Nguyễn Tuấn Nghĩa',N'nguyen-tuan-nghia@example.invalid',N'Phát triển bản thân & kỹ năng mềm',1);
END;

-- Explicit sample assignments based on the specialties in the original seed.
-- Keep all existing bookings. Only repair the original 4 x 12 blanket assignments
-- on an older demo DB; never reset a customized subset or unrelated consultant.
DECLARE @RepairLegacyDemoAssignments BIT = 1; -- set 0 to preserve all existing assignments
DECLARE @DemoMap TABLE (Email NVARCHAR(100), PackageName NVARCHAR(150), CategoryId NVARCHAR(20), PRIMARY KEY(Email,PackageName,CategoryId));
INSERT @DemoMap VALUES
(N'minhanh@careerpath.demo',N'Lộ trình học tập cá nhân',N'ACADEMIC'),
(N'minhanh@careerpath.demo',N'Tư vấn chọn chuyên ngành',N'ACADEMIC'),
(N'minhanh@careerpath.demo',N'Học bổng và du học',N'ACADEMIC'),
(N'minhanh@careerpath.demo',N'Quản lý thời gian hiệu quả',N'SKILL'),
(N'minhanh@careerpath.demo',N'Cân bằng học tập và cuộc sống',N'WELLBEING'),
(N'khanhlinh@careerpath.demo',N'Định hướng nghề nghiệp 1:1',N'CAREER'),
(N'khanhlinh@careerpath.demo',N'Review CV và Portfolio',N'CAREER'),
(N'khanhlinh@careerpath.demo',N'Chuẩn bị thực tập và đi làm',N'CAREER'),
(N'quocbao@careerpath.demo',N'Review CV và Portfolio',N'CAREER'),
(N'quocbao@careerpath.demo',N'Luyện phỏng vấn thực chiến',N'CAREER'),
(N'quocbao@careerpath.demo',N'Kỹ năng giao tiếp tự tin',N'SKILL'),
(N'quocbao@careerpath.demo',N'Chuẩn bị thực tập và đi làm',N'CAREER'),
(N'quocbao@careerpath.demo',N'Phát triển kỹ năng lãnh đạo',N'SKILL'),
(N'ngocha@careerpath.demo',N'Tư vấn dự án khởi nghiệp',N'STARTUP'),
(N'ngocha@careerpath.demo',N'Phát triển kỹ năng lãnh đạo',N'SKILL'),
(N'nguyen-quang-tu@example.invalid',N'Tư vấn chọn chuyên ngành',N'ACADEMIC'),
(N'nguyen-quang-tu@example.invalid',N'Định hướng nghề nghiệp 1:1',N'CAREER'),
(N'nguyen-quang-tu@example.invalid',N'Review CV và Portfolio',N'CAREER'),
(N'nguyen-tuan-nghia@example.invalid',N'Kỹ năng giao tiếp tự tin',N'SKILL'),
(N'nguyen-tuan-nghia@example.invalid',N'Quản lý thời gian hiệu quả',N'SKILL'),
(N'nguyen-tuan-nghia@example.invalid',N'Phát triển kỹ năng lãnh đạo',N'SKILL');
DECLARE @LegacyConsultants TABLE(Id INT PRIMARY KEY);
INSERT @LegacyConsultants SELECT Id FROM dbo.Consultants WHERE
 (Email=N'minhanh@careerpath.demo' AND FullName=N'Nguyễn Minh Anh' AND Specialty=N'Định hướng học tập') OR
 (Email=N'khanhlinh@careerpath.demo' AND FullName=N'Trần Khánh Linh' AND Specialty=N'Tư vấn nghề nghiệp') OR
 (Email=N'quocbao@careerpath.demo' AND FullName=N'Lê Quốc Bảo' AND Specialty=N'Kỹ năng & phỏng vấn') OR
 (Email=N'ngocha@careerpath.demo' AND FullName=N'Phạm Ngọc Hà' AND Specialty=N'Khởi nghiệp & phát triển');
DECLARE @DemoPackages TABLE(Id INT PRIMARY KEY);
INSERT @DemoPackages SELECT p.Id FROM dbo.ConsultationPackages p WHERE EXISTS
 (SELECT 1 FROM @DemoMap m WHERE m.PackageName=p.Name AND m.CategoryId=p.CategoryId);
IF EXISTS(SELECT 1 FROM #CPFresh WHERE Fresh=1)
BEGIN
 INSERT dbo.ConsultantPackages(ConsultantId,PackageId)
 SELECT c.Id,p.Id FROM @DemoMap m JOIN dbo.Consultants c ON c.Email=m.Email
 JOIN dbo.ConsultationPackages p ON p.Name=m.PackageName AND p.CategoryId=m.CategoryId
 WHERE NOT EXISTS(SELECT 1 FROM dbo.ConsultantPackages cp WHERE cp.ConsultantId=c.Id AND cp.PackageId=p.Id);
END
ELSE IF @RepairLegacyDemoAssignments=1 AND (SELECT COUNT(*) FROM @LegacyConsultants)=4
 AND (SELECT COUNT(*) FROM @DemoPackages)=12
 AND NOT EXISTS (SELECT m.PackageName,m.CategoryId FROM @DemoMap m GROUP BY m.PackageName,m.CategoryId
 HAVING (SELECT COUNT(*) FROM dbo.ConsultationPackages p WHERE p.Name=m.PackageName AND p.CategoryId=m.CategoryId)<>1)
 AND (SELECT COUNT(*) FROM dbo.ConsultantPackages cp JOIN @LegacyConsultants c ON c.Id=cp.ConsultantId JOIN @DemoPackages p ON p.Id=cp.PackageId)=48
BEGIN
 DELETE cp FROM dbo.ConsultantPackages cp
 JOIN @LegacyConsultants lc ON lc.Id=cp.ConsultantId
 JOIN @DemoPackages dp ON dp.Id=cp.PackageId
 JOIN dbo.Consultants c ON c.Id=cp.ConsultantId
 JOIN dbo.ConsultationPackages p ON p.Id=cp.PackageId
 WHERE NOT EXISTS (SELECT 1 FROM @DemoMap m WHERE m.Email=c.Email AND m.PackageName=p.Name AND m.CategoryId=p.CategoryId);
 PRINT N'Đã sửa các liên kết demo gán tràn; lịch đặt và tài khoản được giữ nguyên.';
END
ELSE PRINT N'Giữ nguyên phân công hiện có; kiểm tra và điều chỉnh trong trang quản trị nếu cần.';
COMMIT;
END TRY
BEGIN CATCH
IF @@TRANCOUNT>0 ROLLBACK;
THROW;
END CATCH;
GO
DROP TABLE #CPFresh;
GO
IF OBJECT_ID(N'dbo.AI_Knowledge',N'U') IS NULL
CREATE TABLE dbo.AI_Knowledge (
 Id BIGINT IDENTITY(1,1) PRIMARY KEY, Title NVARCHAR(255) NOT NULL, Content NVARCHAR(MAX) NOT NULL,
 Category NVARCHAR(100) NOT NULL DEFAULT N'', Source NVARCHAR(500) NOT NULL DEFAULT N'',
 Active BIT NOT NULL DEFAULT 1, CreatedAt DATETIME2 NOT NULL DEFAULT SYSDATETIME(), UpdatedAt DATETIME2 NOT NULL DEFAULT SYSDATETIME()
);
GO
-- Preserve existing booking rows. NULL means the duration was not recorded by V2.
IF COL_LENGTH('dbo.BookingDetails','BookedDuration') IS NULL
    ALTER TABLE dbo.BookingDetails ADD BookedDuration INT NULL
        CONSTRAINT CK_BookingDetails_BookedDuration CHECK (BookedDuration BETWEEN 15 AND 480);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name=N'IX_BookingDetails_ConsultantDate' AND object_id=OBJECT_ID(N'dbo.BookingDetails'))
    CREATE INDEX IX_BookingDetails_ConsultantDate ON dbo.BookingDetails(ConsultantId, PreferredDate) INCLUDE (BookingId, PackageId, PreferredTime, BookedDuration);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name=N'IX_Bookings_Username' AND object_id=OBJECT_ID(N'dbo.Bookings'))
    CREATE INDEX IX_Bookings_Username ON dbo.Bookings(Username, Id) INCLUDE ([Status]);
GO
-- Upgrade earlier prototype table without removing user knowledge.
IF COL_LENGTH('dbo.AI_Knowledge','Active') IS NULL ALTER TABLE dbo.AI_Knowledge ADD Active BIT NOT NULL DEFAULT 1;
IF COL_LENGTH('dbo.AI_Knowledge','UpdatedAt') IS NULL ALTER TABLE dbo.AI_Knowledge ADD UpdatedAt DATETIME2 NOT NULL DEFAULT SYSDATETIME();
GO
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE name='IX_AI_Knowledge_Active' AND object_id=OBJECT_ID('dbo.AI_Knowledge')) CREATE INDEX IX_AI_Knowledge_Active ON dbo.AI_Knowledge(Active,Id);
GO
BEGIN TRY
BEGIN TRANSACTION;
DECLARE @Seed TABLE (Title nvarchar(255), Content nvarchar(max), Category nvarchar(100), Source nvarchar(500));
INSERT @Seed VALUES
(N'CareerPath Booking – giới thiệu',N'Nền tảng đặt lịch tư vấn học tập và nghề nghiệp cho sinh viên. Có danh sách gói, chi tiết gói, chuyên viên đang hoạt động, giỏ, đặt lịch, quản lý lịch và trang liên hệ. Admin quản lý dữ liệu; chuyên viên xem lịch được phân công. Thông tin giá và chuyên viên phải lấy từ dữ liệu đang hoạt động, không lấy từ bản ghi kiến thức.',N'Website',N'HomeController.java; CatalogService.java; /home/about'),
(N'Đặt lịch và hủy lịch',N'Chọn gói từ danh sách, thêm giỏ, chọn chuyên viên được phân công, ngày và giờ, cập nhật giỏ, đăng nhập sinh viên và xác nhận. Xem Lịch của tôi để theo dõi trạng thái. Chỉ hủy lịch NEW hoặc CONFIRMED của chính sinh viên khi còn ít nhất 24 giờ trước giờ tư vấn. Chatbot không thực hiện giao dịch hoặc xác nhận lịch trống.',N'Website',N'CartController.java; BookingController.java; /home/help'),
(N'Tài khoản sinh viên và bảo mật',N'Đăng ký tài khoản sinh viên, đăng nhập, xem hồ sơ, cập nhật hồ sơ, đổi mật khẩu. Quên mật khẩu qua email nếu dịch vụ email được cấu hình. Không cung cấp mật khẩu, token hoặc thông tin tài khoản người khác.',N'Website',N'AccountController.java; AuthController.java; /account/profile'),
(N'Thông báo và liên hệ',N'CareerPath hỗ trợ thông báo email và Zalo khi các dịch vụ được cấu hình; không đảm bảo gửi thành công nếu chưa bật hoặc lỗi nhà cung cấp. Xem trang liên hệ để biết các kênh hiện tại.',N'Website',N'NotificationService.java; /home/contact'),
(N'Đội ngũ CareerPath',N'Đội ngũ giới thiệu gồm Đỗ Quí Hưng, Nguyễn Quang Dũng, Nguyễn Trung Hậu, Võ Duy Minh, Nguyễn Quang Tú, Nguyễn Tuấn Nghĩa. Đây là danh sách giới thiệu, không đồng nghĩa tất cả có hồ sơ đặt lịch.',N'Website',N'TeamRoster.java; messages_vi.properties'),
(N'Java Backend',N'Java Core, OOP, collections, exception, Git, SQL, HTTP, Spring Boot MVC, Spring Data JPA, REST, validation, security và JUnit. Thực hành CRUD rồi xây dựng API đặt lịch có phân quyền và kiểm thử.',N'CNTT',N'https://dev.java/learn/ ; https://spring.io/guides'),
(N'Frontend Developer',N'Học HTML ngữ nghĩa, CSS responsive, JavaScript DOM, fetch, accessibility, Git; sau đó TypeScript và một framework như React. Làm dashboard lấy dữ liệu API, xử lý lỗi và kiểm tra mobile.',N'CNTT',N'https://developer.mozilla.org/en-US/docs/Learn_web_development'),
(N'Full-stack Developer',N'Kết hợp frontend, backend, SQL, REST API, xác thực, validation, kiểm thử và triển khai. Xây một ứng dụng CRUD hoàn chỉnh trước, sau đó thêm phân quyền và CI.',N'CNTT',N'https://developer.mozilla.org/en-US/docs/Learn_web_development ; https://spring.io/guides'),
(N'Mobile Developer',N'Chọn Android Kotlin hoặc iOS Swift; học vòng đời ứng dụng, UI, state, network, local storage và kiểm thử. Bài tập: app quản lý lịch học kết nối API.',N'CNTT',N'https://developer.android.com/courses ; https://developer.apple.com/tutorials/'),
(N'Software Tester QA Automation',N'Học quy trình kiểm thử, phân vùng tương đương, giá trị biên, test case, bug report, SQL, API testing, JUnit và Selenium. Viết test cho đăng nhập, đặt lịch và lỗi dữ liệu. Tự động hóa sau khi hiểu test thủ công.',N'CNTT',N'https://www.selenium.dev/documentation/ ; https://junit.org/junit5/docs/current/user-guide/'),
(N'Business Analyst BA',N'Thu thập yêu cầu, mô hình hóa quy trình, user story, acceptance criteria, sơ đồ và giao tiếp stakeholder. Thực hành mô tả quy trình đặt lịch, điều kiện hủy và tiêu chí nghiệm thu.',N'Nghề nghiệp',N'https://www.iiba.org/'),
(N'Data Analyst',N'Học Excel, SQL, thống kê mô tả, Python pandas và trực quan hóa. Làm sạch dữ liệu, kiểm tra chất lượng, phân tích câu hỏi kinh doanh và trình bày insight có giới hạn.',N'Dữ liệu',N'https://pandas.pydata.org/docs/ ; https://learn.microsoft.com/en-us/training/powerplatform/power-bi/'),
(N'Data Engineer',N'Học SQL, Python, mô hình dữ liệu, ETL/ELT, kiểm tra dữ liệu, orchestration, xử lý batch và quản lý schema. Xây pipeline từ CSV tới SQL có kiểm tra dữ liệu.',N'Dữ liệu',N'https://airflow.apache.org/docs/'),
(N'AI Engineer Machine Learning Deep Learning',N'Học Python, đại số tuyến tính, xác suất, dữ liệu, train/validation/test, metrics, ML cơ bản rồi neural networks. Thực hành phân loại dữ liệu, đánh giá sai lệch và theo dõi mô hình.',N'AI',N'https://scikit-learn.org/stable/user_guide.html ; https://pytorch.org/tutorials/'),
(N'NLP RAG Embedding',N'NLP xử lý ngôn ngữ; embedding biểu diễn ngữ nghĩa; RAG truy xuất đoạn phù hợp rồi đưa vào mô hình để tạo câu trả lời. Kiểm thử retrieval, câu hỏi thiếu dữ liệu, nguồn trích dẫn và prompt injection. RAG không phải huấn luyện lại mô hình.',N'AI',N'https://ai.google.dev/gemini-api/docs/embeddings'),
(N'Cybersecurity',N'Học mạng, hệ điều hành, HTTP, kiểm soát truy cập, quản lý bí mật, xác thực, logging an toàn, OWASP Top 10. Thực hành trên lab được phép, không thử trên hệ thống người khác.',N'CNTT',N'https://owasp.org/www-project-top-ten/'),
(N'Cloud Computing DevOps',N'Học Linux, Git, networking, container, CI/CD, cấu hình môi trường, giám sát và rollback. Tạo pipeline build/test ứng dụng; không đưa secret vào repo.',N'CNTT',N'https://docs.docker.com/ ; https://docs.github.com/en/actions'),
(N'UI UX Design',N'Nghiên cứu người dùng, user flow, wireframe, prototype, accessibility và usability test. Làm prototype đặt lịch, kiểm tra người dùng có hoàn thành tác vụ dễ dàng.',N'Thiết kế',N'https://www.w3.org/WAI/fundamentals/accessibility-intro/'),
(N'Graphic Design',N'Học bố cục, màu sắc, typography, hình ảnh vector, định dạng in ấn và nhận diện thương hiệu. Làm bộ nhận diện và portfolio, ghi rõ brief, phương án và kết quả.',N'Thiết kế',N'https://helpx.adobe.com/illustrator/user-guide.html'),
(N'Digital Marketing Marketing',N'Xác định khách hàng, định vị, nội dung, SEO, quảng cáo, đo chuyển đổi và thử nghiệm. Làm kế hoạch chiến dịch với mục tiêu, KPI, ngân sách giả định và đánh giá.',N'Kinh doanh',N'https://skillshop.withgoogle.com/'),
(N'Quản trị kinh doanh Khởi nghiệp',N'Học mô hình kinh doanh, khách hàng, vận hành, tài chính cơ bản, khảo sát và thử nghiệm MVP. Kiểm chứng vấn đề trước khi đầu tư; phân biệt giả định và bằng chứng.',N'Kinh doanh',N'https://www.sba.gov/business-guide'),
(N'Tài chính Kế toán',N'Học nguyên lý kế toán, báo cáo tài chính, dòng tiền, Excel, kiểm soát nội bộ. Bài tập: lập bảng thu chi và đọc báo cáo tài chính mẫu, kiểm tra số liệu.',N'Kinh doanh',N'https://www.ifrs.org/'),
(N'Logistics Chuỗi cung ứng',N'Học mua hàng, tồn kho, vận chuyển, kho bãi, dự báo nhu cầu, Excel và KPI giao hàng. Bài tập: mô phỏng điểm đặt hàng lại và theo dõi thời gian giao hàng.',N'Kinh doanh',N'https://www.ascm.org/'),
(N'Thương mại điện tử',N'Học vận hành gian hàng, danh mục sản phẩm, trải nghiệm khách hàng, thanh toán, giao nhận, đo chuyển đổi và bảo mật. Bài tập: xây catalog và luồng checkout mẫu.',N'Kinh doanh',N'https://developers.google.com/search/docs/specialty/ecommerce'),
(N'Quản trị nhân sự HR',N'Học tuyển dụng, mô tả công việc, phỏng vấn có cấu trúc, đào tạo, đánh giá hiệu suất và bảo mật thông tin nhân viên. Bài tập: lập rubric tuyển thực tập sinh.',N'Kinh doanh',N'https://www.cipd.org/'),
(N'Kỹ năng giao tiếp Làm việc nhóm',N'Lắng nghe, hỏi rõ yêu cầu, phản hồi cụ thể, phân công theo năng lực, ghi quyết định và giải quyết xung đột bằng dữ kiện. Thực hành họp 15 phút và viết biên bản nhiệm vụ.',N'Kỹ năng',N'https://www.atlassian.com/team-playbook'),
(N'Quản lý thời gian Phát triển bản thân',N'Xác định mục tiêu cụ thể, chia việc nhỏ, ưu tiên theo tác động, đặt lịch tập trung, theo dõi tiến độ hàng tuần và nghỉ hợp lý. Đánh giá điều gì hiệu quả thay vì chỉ học nhiều giờ.',N'Kỹ năng',N'https://learningcenter.unc.edu/tips-and-tools/'),
(N'Kỹ năng lãnh đạo',N'Đặt mục tiêu, phân quyền, phản hồi, minh bạch trách nhiệm, hỗ trợ thành viên, đánh giá kết quả thay vì kiểm soát mọi việc. Thực hành retrospective sau một sprint.',N'Kỹ năng',N'https://www.atlassian.com/team-playbook'),
(N'Viết CV Portfolio',N'CV nên nêu thông tin liên hệ công khai phù hợp, mục tiêu, kỹ năng, dự án và kết quả có bằng chứng. Điều chỉnh theo JD, không bịa kinh nghiệm. Portfolio gồm vấn đề, vai trò, giải pháp, công nghệ và kết quả; tránh đăng dữ liệu bí mật.',N'Nghề nghiệp',N'https://careerservices.fas.harvard.edu/'),
(N'Phỏng vấn xin việc Thực tập',N'Đọc JD, ôn kiến thức, chuẩn bị dự án, dùng STAR cho câu hỏi hành vi, luyện giải thích quyết định kỹ thuật. Tìm thực tập qua trang tuyển dụng chính thức và trường; không chuyển tiền cho lời mời thiếu minh bạch.',N'Nghề nghiệp',N'https://careerservices.fas.harvard.edu/'),
(N'Chọn ngành Lộ trình nghề nghiệp',N'Đánh giá sở thích, năng lực, điều kiện học và mục tiêu; thử dự án ngắn ở 2–3 hướng; hỏi người làm nghề và so sánh yêu cầu thực tế. Lập mục tiêu theo tháng, đánh giá lại theo kết quả. Không có nghề tốt nhất cho mọi người.',N'Nghề nghiệp',N'https://www.mynextmove.org/'),
(N'Học bổng Du học',N'Xác định ngành và trường, kiểm tra điều kiện trên trang chính thức, chuẩn bị hồ sơ, chứng chỉ ngôn ngữ, kế hoạch tài chính và hạn nộp. Không tin cam kết học bổng nếu không có nguồn xác nhận.',N'Học tập',N'https://educationusa.state.gov/');
-- V3 public learning references, reviewed 2026-12-07.
INSERT @Seed VALUES
(N'Spring Boot MVC và Validation',N'Tạo controller, service và repository theo trách nhiệm. Dùng DTO để kiểm tra dữ liệu với Jakarta Validation, BindingResult cho lỗi biểu mẫu và cấu hình theo profile. Luôn kiểm thử cả request hợp lệ lẫn request sai. Cập nhật 2026-12-07.',N'Lập trình',N'https://spring.io/guides/gs/validating-form-input'),
(N'SQL Server T-SQL và giao dịch',N'Luyện SELECT, JOIN, GROUP BY, kiểu dữ liệu Unicode và khóa ngoại. Sau đó thực hành truy vấn tham số hóa, kiểm tra execution plan và thử COMMIT hoặc ROLLBACK trên dữ liệu phát triển. Cập nhật 2026-12-07.',N'Cơ sở dữ liệu',N'https://learn.microsoft.com/sql/t-sql/language-reference'),
(N'JUnit Mockito và kiểm thử Java',N'Tách kiểm thử đơn vị của service khỏi kiểm thử tích hợp. Dùng assertions, tham số hóa ca biên, mock các dịch vụ ngoài và chạy toàn bộ suite bằng Maven. Kiểm thử SQL và template với phụ thuộc thực khi có thể. Cập nhật 2026-12-07.',N'Kiểm thử',N'https://docs.junit.org/current/user-guide/'),
(N'Khả năng tiếp cận web WCAG',N'Dùng HTML ngữ nghĩa, label biểu mẫu, điều hướng bằng phím Tab, focus rõ ràng, độ tương phản phù hợp và nội dung hiển thị khi thu hẹp màn hình. Kiểm tra bằng bàn phím và trình đọc màn hình. Cập nhật 2026-12-07.',N'UI/UX',N'https://www.w3.org/WAI/standards-guidelines/wcag/'),
(N'Machine Learning đánh giá mô hình',N'Tách dữ liệu train, validation và test trước khi huấn luyện. Xây baseline, chọn chỉ số theo bài toán và kiểm tra mất cân bằng lớp. Giữ tập test độc lập với quá trình điều chỉnh mô hình. Cập nhật 2026-12-07.',N'AI',N'https://scikit-learn.org/stable/modules/model_evaluation.html'),
(N'Deep Learning với PyTorch',N'Học tensor, dataset, mô hình, automatic differentiation và vòng lặp huấn luyện. Bắt đầu với bài phân loại nhỏ, theo dõi loss trên tập huấn luyện và kiểm tra độ tổng quát trên dữ liệu độc lập. Cập nhật 2026-12-07.',N'AI',N'https://pytorch.org/tutorials/beginner/basics/intro.html');
INSERT dbo.AI_Knowledge(Title,Content,Category,Source) SELECT s.Title,s.Content,s.Category,s.Source FROM @Seed s WHERE NOT EXISTS(SELECT 1 FROM dbo.AI_Knowledge k WHERE k.Title=s.Title AND k.Source=s.Source);
COMMIT;
END TRY
BEGIN CATCH
IF @@TRANCOUNT>0 ROLLBACK;
THROW;
END CATCH;
GO
SELECT COUNT(*) AS Packages FROM dbo.ConsultationPackages;
SELECT COUNT(*) AS Consultants FROM dbo.Consultants;
SELECT COUNT(*) AS Knowledge FROM dbo.AI_Knowledge WHERE Active=1;
GO

-- TUY CHON SUA TAI KHOAN DEMO (mac dinh tat).
-- Chi doi 0 thanh 1 neu CO CHU Y dat lai 3 tai khoan demo ve 123456,
-- sau khi xac nhan dung email/role demo. Khong bat neu dang dang nhap binh thuong.
DECLARE @ResetDemoAccounts BIT = 0;
IF @ResetDemoAccounts = 1
BEGIN
SET NOCOUNT ON;
SET XACT_ABORT ON;
IF OBJECT_ID(N'dbo.Accounts', N'U') IS NULL
    THROW 51000, 'Accounts table missing. Review earlier schema creation errors.', 1;
IF COL_LENGTH(N'dbo.Accounts',N'Password') IS NULL
    OR COL_LENGTH(N'dbo.Accounts',N'Username') IS NULL
    OR COL_LENGTH(N'dbo.Accounts',N'Email') IS NULL
    OR COL_LENGTH(N'dbo.Accounts',N'Role') IS NULL
    OR COL_LENGTH(N'dbo.Accounts',N'Fullname') IS NULL
    OR COL_LENGTH(N'dbo.Accounts',N'Active') IS NULL
    THROW 51001, 'Accounts schema incompatible; inspect before migration.', 1;
SELECT DB_NAME() AS DatabaseName, Username, Email, [Role], Active,
       LEN([Password]) AS PasswordLength,
       CASE WHEN LEFT([Password],4) IN (N'$2a$',N'$2b$',N'$2y$') THEN N'BCrypt candidate' ELSE N'Legacy/other' END AS PasswordType
FROM dbo.Accounts WHERE Username IN (N'admin',N'student',N'consultant');
DECLARE @Demo TABLE (Username NVARCHAR(50) PRIMARY KEY, [Role] NVARCHAR(20), Email NVARCHAR(100), Fullname NVARCHAR(100), [Password] NVARCHAR(100));
INSERT @Demo VALUES
(N'admin',N'ADMIN',N'admin@careerpath.demo',N'Quản trị CareerPath',N'123456'),
(N'student',N'CUSTOMER',N'student@careerpath.demo',N'Sinh viên Demo',N'123456'),
(N'consultant',N'CONSULTANT',N'consultant@careerpath.demo',N'Chuyên viên Demo',N'123456');
BEGIN TRY
    BEGIN TRANSACTION;
    -- Do not reset an unrelated account just because its username is admin/student/consultant.
    IF EXISTS (SELECT 1 FROM dbo.Accounts a WITH (UPDLOCK,HOLDLOCK) JOIN @Demo d ON a.Username=d.Username
               WHERE a.Email IS NULL OR a.[Role] IS NULL OR a.Email<>d.Email OR a.[Role]<>d.[Role])
        THROW 51002, 'Existing username has unexpected role/email. Verify identity and edit expected demo email if appropriate.', 1;
    IF EXISTS (SELECT 1 FROM dbo.Accounts a WITH (UPDLOCK,HOLDLOCK) JOIN @Demo d ON a.Email=d.Email WHERE a.Username<>d.Username)
        THROW 51003, 'Demo email belongs to another account; no data changed.', 1;
    -- Align older short text password columns with Account.java. No conversion of unknown types.
    IF EXISTS (SELECT 1 FROM sys.columns WHERE object_id=OBJECT_ID(N'dbo.Accounts') AND name=N'Password'
        AND system_type_id NOT IN (167,231))
        THROW 51004, 'Unexpected password column type; inspect manually.', 1;
    IF EXISTS (SELECT 1 FROM sys.columns WHERE object_id=OBJECT_ID(N'dbo.Accounts') AND name=N'Password'
        AND ((system_type_id=231 AND max_length BETWEEN 1 AND 199) OR (system_type_id=167 AND max_length BETWEEN 1 AND 99)))
        ALTER TABLE dbo.Accounts ALTER COLUMN [Password] NVARCHAR(100) NOT NULL;
    UPDATE a SET [Password]=d.[Password]
    FROM dbo.Accounts a JOIN @Demo d ON a.Username=d.Username
    WHERE CONVERT(VARBINARY(MAX),a.[Password])<>CONVERT(VARBINARY(MAX),d.[Password]);
    INSERT dbo.Accounts(Username,[Password],Fullname,Email,[Role],Active)
    SELECT d.Username,d.[Password],d.Fullname,d.Email,d.[Role],1 FROM @Demo d
    WHERE NOT EXISTS (SELECT 1 FROM dbo.Accounts a WITH (UPDLOCK,HOLDLOCK) WHERE a.Username=d.Username);
    -- Preserve existing consultant assignment; only use the known demo consultant if unassigned.
    IF OBJECT_ID(N'dbo.ConsultantAccounts',N'U') IS NULL OR OBJECT_ID(N'dbo.Consultants',N'U') IS NULL
        THROW 51005, 'Consultant schema missing; review earlier schema creation errors.', 1;
    IF NOT EXISTS (SELECT 1 FROM dbo.ConsultantAccounts WHERE Username=N'consultant')
    BEGIN
        DECLARE @ConsultantId INT;
        SELECT @ConsultantId=c.Id FROM dbo.Consultants c WITH (UPDLOCK,HOLDLOCK)
        WHERE c.Email=N'minhanh@careerpath.demo' AND c.Active=1
          AND NOT EXISTS (SELECT 1 FROM dbo.ConsultantAccounts ca WITH (UPDLOCK,HOLDLOCK) WHERE ca.ConsultantId=c.Id);
        IF @ConsultantId IS NULL
            THROW 51006, 'No free known demo consultant. Verify consultant assignment manually; transaction rolled back.', 1;
        INSERT dbo.ConsultantAccounts(Username,ConsultantId) VALUES(N'consultant',@ConsultantId);
    END;
    COMMIT TRANSACTION;
    SELECT Username, Email, [Role], Active, LEN([Password]) AS PasswordLength
    FROM dbo.Accounts WHERE Username IN (N'admin',N'student',N'consultant');
    PRINT N'Demo accounts synchronized. Website password: 123456. Not the SQL Server password.';
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
END
ELSE PRINT N'Giữ nguyên mật khẩu và trạng thái tài khoản hiện có.';
GO

-- KIEM TRA SCHEMA OTP (khong doc mat khau hay OTP).
IF COL_LENGTH(N'dbo.Accounts',N'EmailVerified') IS NULL
    THROW 51020, N'Thiếu Accounts.EmailVerified. Kiểm tra tab Messages.', 1;
IF OBJECT_ID(N'dbo.PasswordResetRequests',N'U') IS NULL
    THROW 51021, N'Thiếu bảng PasswordResetRequests. Kiểm tra tab Messages.', 1;
IF EXISTS (SELECT 1 FROM (VALUES (N'Id'),(N'Username'),(N'Purpose'),(N'OtpHash'),(N'CredentialStamp'),(N'CreatedAt'),(N'ExpiresAt'),(N'VerifiedAt'),(N'UsedAt'),(N'FailedAttempts'),(N'ResetTokenHash'),(N'ResetTokenExpiresAt')) AS RequiredColumns(ColumnName)
WHERE COL_LENGTH(N'dbo.PasswordResetRequests',RequiredColumns.ColumnName) IS NULL)
    THROW 51022, N'Bảng PasswordResetRequests thiếu cột. Kiểm tra schema hiện có.', 1;
SELECT @@SERVERNAME AS ServerName, DB_NAME() AS DatabaseName,
       COL_LENGTH(N'dbo.Accounts',N'EmailVerified') AS EmailVerifiedColumn,
       OBJECT_ID(N'dbo.PasswordResetRequests',N'U') AS OTPTable;
PRINT N'Đã tìm thấy cột EmailVerified và bảng OTP. Kiểm tra toàn bộ Messages trước khi chạy lại website.';
GO

-- Run on CareerPathBooking before starting this version; preserves all existing accounts.
USE [CareerPathBooking_ASM_TEST];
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
