-- READ ONLY. No DELETE, DROP or UPDATE. Run in SSMS to find old test data.
USE [CareerPathBooking_ASM_TEST];
GO
IF DB_NAME() <> N'CareerPathBooking_ASM_TEST'
    THROW 51000, 'Only the isolated ASM test database is permitted.', 1;

SELECT Username, Fullname, Email, [Role], Active
FROM dbo.Accounts
WHERE [Role] = N'CUSTOMER'
  AND Username LIKE N'qa[_]%'
  AND LEN(Username) IN (15,20)
  AND SUBSTRING(Username,4,17) COLLATE Latin1_General_100_BIN2 NOT LIKE N'%[^0-9a-f]%'
  AND Email = Username + N'@example.test'
ORDER BY Username;

SELECT Id, Name
FROM dbo.ConsultationCategories
WHERE Id LIKE N'qa[_]%'
  AND LEN(Id) IN (15,20)
  AND SUBSTRING(Id,4,17) COLLATE Latin1_General_100_BIN2 NOT LIKE N'%[^0-9a-f]%'
  AND Name IN (N'QA ' + Id, N'Updated ' + Id)
ORDER BY Id;
