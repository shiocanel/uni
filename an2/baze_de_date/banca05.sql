USE BankManagement;
GO

DECLARE @i INT = 11;
WHILE @i <= 50
BEGIN
    INSERT INTO AccountTypes (TypeName, InterestRate, MonthlyFee)
    VALUES ('Promo Package ' + CAST(@i AS VARCHAR(10)), 0.0150, (@i % 20) * 1.50);
    SET @i = @i + 1;
END;
GO


DECLARE @j INT = 11;
WHILE @j <= 210
BEGIN
    INSERT INTO Accounts (BranchID, AccountNumber, Balance, Currency, AccountStatus, OpenedDate, CustomerID)
    VALUES (
        ((@j - 1) % 10) + 1,
        'RO99BANK' + RIGHT('0000000000000000' + CAST(@j AS VARCHAR(16)), 16),
        (@j * 350.75),
        CASE WHEN @j % 3 = 0 THEN 'EUR' WHEN @j % 5 = 0 THEN 'USD' ELSE 'RON' END,
        CASE WHEN @j % 7 = 0 THEN 'Suspended' WHEN @j % 11 = 0 THEN 'Closed' ELSE 'Active' END,
        DATEADD(DAY, -@j, GETDATE()),
        ((@j - 1) % 10) + 1
    );
    SET @j = @j + 1;
END;
GO


INSERT INTO AccountTypeMapping (AccountTypeID, AccountID)
SELECT ((AccountID - 1) % 50) + 1, AccountID
FROM Accounts
WHERE AccountID > 10;

INSERT INTO AccountTypeMapping (AccountTypeID, AccountID)
SELECT ((AccountID) % 50) + 1, AccountID
FROM Accounts
WHERE AccountID > 10 AND AccountID % 2 = 0
  AND NOT EXISTS (
      SELECT 1 FROM AccountTypeMapping atm
      WHERE atm.AccountTypeID = ((Accounts.AccountID) % 50) + 1
        AND atm.AccountID = Accounts.AccountID
  );
GO


--canstrangeri suplimentare pentru valid datelor
ALTER TABLE AccountTypes
ADD CONSTRAINT CK_AccountTypes_MonthlyFee CHECK (MonthlyFee >= 0 AND MonthlyFee <= 500);

ALTER TABLE Accounts
ADD CONSTRAINT CK_Accounts_Currency CHECK (Currency IN ('RON', 'EUR', 'USD', 'GBP'));

ALTER TABLE Accounts
ADD CONSTRAINT CK_Accounts_Balance CHECK (Balance >= -10000.00);
GO


-- funct de formatare
CREATE OR ALTER FUNCTION dbo.fn_FormatAccountNumber (@RawAccountNumber VARCHAR(30))
RETURNS VARCHAR(30)
AS
BEGIN
    RETURN UPPER(REPLACE(LTRIM(RTRIM(@RawAccountNumber)), ' ', ''));
END;
GO

--ivan cu ro si >= 16
CREATE OR ALTER FUNCTION dbo.fn_IsValidAccountNumber (@AccountNumber VARCHAR(30))
RETURNS BIT
AS
BEGIN
    DECLARE @Clean VARCHAR(30) = dbo.fn_FormatAccountNumber(@AccountNumber);
    IF LEN(@Clean) >= 16 AND LEFT(@Clean, 2) = 'RO'
        RETURN 1;
    RETURN 0;
END;
GO

-- dabanzi si comision
CREATE OR ALTER FUNCTION dbo.fn_IsValidAccountTypeParams (
    @TypeName VARCHAR(50),
    @InterestRate DECIMAL(5,4),
    @MonthlyFee DECIMAL(10,2)
)
RETURNS BIT
AS
BEGIN
    IF LEN(LTRIM(RTRIM(ISNULL(@TypeName, '')))) < 3
        RETURN 0;
    IF @InterestRate < 0 OR @InterestRate > 0.5000
        RETURN 0;
    IF @MonthlyFee < 0 OR @MonthlyFee > 500
        RETURN 0;
    RETURN 1;
END;
GO



-- AccountTypes
-- CREATE
CREATE OR ALTER PROCEDURE dbo.usp_AccountTypes_Create
    @TypeName VARCHAR(50),
    @InterestRate DECIMAL(5,4),
    @MonthlyFee DECIMAL(10,2),
    @NewAccountTypeID INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @TypeName = LTRIM(RTRIM(@TypeName));

    IF dbo.fn_IsValidAccountTypeParams(@TypeName, @InterestRate, @MonthlyFee) = 0
    BEGIN
        RAISERROR('Date invalide pentru AccountTypes!', 16, 1);
        RETURN;
    END

    INSERT INTO AccountTypes (TypeName, InterestRate, MonthlyFee)
    VALUES (@TypeName, @InterestRate, @MonthlyFee);

    SET @NewAccountTypeID = SCOPE_IDENTITY();
END;
GO

-- READ
CREATE OR ALTER PROCEDURE dbo.usp_AccountTypes_Read
    @AccountTypeID INT = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT AccountTypeID, TypeName, InterestRate, MonthlyFee
    FROM AccountTypes
    WHERE @AccountTypeID IS NULL OR AccountTypeID = @AccountTypeID;
END;
GO

-- UPDATE
CREATE OR ALTER PROCEDURE dbo.usp_AccountTypes_Update
    @AccountTypeID INT,
    @TypeName VARCHAR(50),
    @InterestRate DECIMAL(5,4),
    @MonthlyFee DECIMAL(10,2),
    @RowsAffected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    IF dbo.fn_IsValidAccountTypeParams(@TypeName, @InterestRate, @MonthlyFee) = 0
    BEGIN
        RAISERROR('Date invalide la actualizarea AccountTypes!', 16, 1);
        RETURN;
    END

    UPDATE AccountTypes
    SET TypeName = LTRIM(RTRIM(@TypeName)),
        InterestRate = @InterestRate,
        MonthlyFee = @MonthlyFee
    WHERE AccountTypeID = @AccountTypeID;

    SET @RowsAffected = @@ROWCOUNT;
END;
GO

-- DELETE
CREATE OR ALTER PROCEDURE dbo.usp_AccountTypes_Delete
    @AccountTypeID INT,
    @RowsAffected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    DELETE FROM AccountTypeMapping WHERE AccountTypeID = @AccountTypeID;
    DELETE FROM AccountTypes WHERE AccountTypeID = @AccountTypeID;
    SET @RowsAffected = @@ROWCOUNT;
END;
GO





SELECT 
    '  ro49 rncb 0123 4567  ' AS InputBrut,
    dbo.fn_FormatAccountNumber('  ro49 rncb 0123 4567  ') AS Formatat;

SELECT 
    dbo.fn_IsValidAccountNumber('  ro49 rncb 0123 4567  ') AS Valid_RO_Lung,
    dbo.fn_IsValidAccountNumber('de89 3704 0044 0532') AS Invalid_NuE_RO,
    dbo.fn_IsValidAccountNumber('ro123') AS Invalid_PreaScurt;

SELECT 
    dbo.fn_IsValidAccountTypeParams('Gold Package', 0.0350, 25.00) AS Valid_Parametri,
    dbo.fn_IsValidAccountTypeParams('AB', 0.0350, 25.00) AS Invalid_NumePreaScurt,
    dbo.fn_IsValidAccountTypeParams('Gold Package', 0.9000, 25.00) AS Invalid_DobandaPreaMare,
    dbo.fn_IsValidAccountTypeParams('Gold Package', 0.0350, 999.00) AS Invalid_ComisionPreaMare;





-- pentru Accounts
-- CREATE
CREATE OR ALTER PROCEDURE dbo.usp_Accounts_Create
    @BranchID INT,
    @CustomerID INT,
    @AccountNumber VARCHAR(30),
    @Balance DECIMAL(18,2),
    @Currency VARCHAR(3),
    @AccountStatus VARCHAR(20),
    @NewAccountID INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @FormattedIBAN VARCHAR(30) = dbo.fn_FormatAccountNumber(@AccountNumber);

    IF dbo.fn_IsValidAccountNumber(@FormattedIBAN) = 0
    BEGIN
        RAISERROR('Numar de cont (IBAN) invalid! Trebuie sa inceapa cu RO si sa aiba min 16 caractere.', 16, 1);
        RETURN;
    END

    INSERT INTO Accounts (BranchID, CustomerID, AccountNumber, Balance, Currency, AccountStatus, OpenedDate)
    VALUES (@BranchID, @CustomerID, @FormattedIBAN, @Balance, UPPER(@Currency), @AccountStatus, GETDATE());

    SET @NewAccountID = SCOPE_IDENTITY();
END;
GO

-- READ
CREATE OR ALTER PROCEDURE dbo.usp_Accounts_Read
    @AccountID INT = NULL,
    @AccountStatus VARCHAR(20) = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT AccountID, BranchID, CustomerID, AccountNumber, Balance, Currency, AccountStatus, OpenedDate
    FROM Accounts
    WHERE (@AccountID IS NULL OR AccountID = @AccountID)
      AND (@AccountStatus IS NULL OR AccountStatus = @AccountStatus);
END;
GO

-- UPDATE
CREATE OR ALTER PROCEDURE dbo.usp_Accounts_Update
    @AccountID INT,
    @Balance DECIMAL(18,2),
    @AccountStatus VARCHAR(20),
    @RowsAffected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE Accounts
    SET Balance = @Balance,
        AccountStatus = @AccountStatus
    WHERE AccountID = @AccountID;

    SET @RowsAffected = @@ROWCOUNT;
END;
GO

-- DELETE
CREATE OR ALTER PROCEDURE dbo.usp_Accounts_Delete
    @AccountID INT,
    @RowsAffected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    DELETE FROM AccountTypeMapping WHERE AccountID = @AccountID;
    DELETE FROM Transactions WHERE AccountID = @AccountID;
    DELETE FROM Cards WHERE AccountID = @AccountID;
    DELETE FROM Accounts WHERE AccountID = @AccountID;
    SET @RowsAffected = @@ROWCOUNT;
END;
GO

-- pentru AccountTypMappoing
-- CREATE
CREATE OR ALTER PROCEDURE dbo.usp_AccountTypeMapping_Create
    @AccountTypeID INT,
    @AccountID INT,
    @StatusMessage NVARCHAR(100) OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM AccountTypes WHERE AccountTypeID = @AccountTypeID)
       OR NOT EXISTS (SELECT 1 FROM Accounts WHERE AccountID = @AccountID)
    BEGIN
        RAISERROR('AccountTypeID sau AccountID inexistent!', 16, 1);
        RETURN;
    END

    INSERT INTO AccountTypeMapping (AccountTypeID, AccountID)
    VALUES (@AccountTypeID, @AccountID);

    SET @StatusMessage = N'Asociere M:N creata cu succes.';
END;
GO

-- READ
CREATE OR ALTER PROCEDURE dbo.usp_AccountTypeMapping_Read
    @AccountID INT = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT atm.AccountTypeID, at.TypeName, atm.AccountID, a.AccountNumber, a.Balance
    FROM AccountTypeMapping atm
    JOIN AccountTypes at ON atm.AccountTypeID = at.AccountTypeID
    JOIN Accounts a ON atm.AccountID = a.AccountID
    WHERE @AccountID IS NULL OR atm.AccountID = @AccountID;
END;
GO

-- UPDATE
CREATE OR ALTER PROCEDURE dbo.usp_AccountTypeMapping_Update
    @OldAccountTypeID INT,
    @AccountID INT,
    @NewAccountTypeID INT,
    @RowsAffected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE AccountTypeMapping
    SET AccountTypeID = @NewAccountTypeID
    WHERE AccountTypeID = @OldAccountTypeID AND AccountID = @AccountID;

    SET @RowsAffected = @@ROWCOUNT;
END;
GO

-- DELETE
CREATE OR ALTER PROCEDURE dbo.usp_AccountTypeMapping_Delete
    @AccountTypeID INT,
    @AccountID INT,
    @RowsAffected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    DELETE FROM AccountTypeMapping
    WHERE AccountTypeID = @AccountTypeID AND AccountID = @AccountID;

    SET @RowsAffected = @@ROWCOUNT;
END;
GO



-- test Accounts
DECLARE @NewAccountID INT;
DECLARE @RowsAffected INT;

EXEC dbo.usp_Accounts_Create
    @BranchID = 1,
    @CustomerID = 1,
    @AccountNumber = '  ro49 rncb 9999 8888 7777  ',
    @Balance = 15000.00,
    @Currency = 'ron',
    @AccountStatus = 'Active',
    @NewAccountID = @NewAccountID OUTPUT;

SELECT @NewAccountID AS ContNouCreat_ID;

EXEC dbo.usp_Accounts_Read @AccountID = @NewAccountID;
EXEC dbo.usp_Accounts_Read @AccountStatus = 'Active';

EXEC dbo.usp_Accounts_Update
    @AccountID = @NewAccountID,
    @Balance = 18500.50,
    @AccountStatus = 'Suspended',
    @RowsAffected = @RowsAffected OUTPUT;

SELECT @RowsAffected AS RanduriActualizate_Accounts;
EXEC dbo.usp_Accounts_Read @AccountID = @NewAccountID;

EXEC dbo.usp_Accounts_Delete
    @AccountID = @NewAccountID,
    @RowsAffected = @RowsAffected OUTPUT;

SELECT @RowsAffected AS RanduriSterse_Accounts;






-- test AccountypeMapping
DECLARE @CreatedAccID INT;
DECLARE @TypeID_1 INT = 1;
DECLARE @TypeID_2 INT = 2;
DECLARE @StatusMsg NVARCHAR(100);
DECLARE @RowsAffected INT;

EXEC dbo.usp_Accounts_Create
    @BranchID = 1,
    @CustomerID = 1,
    @AccountNumber = 'RO49RNCB1111222233334444',
    @Balance = 7500.00,
    @Currency = 'RON',
    @AccountStatus = 'Active',
    @NewAccountID = @CreatedAccID OUTPUT;


EXEC dbo.usp_AccountTypeMapping_Create
    @AccountTypeID = @TypeID_1,
    @AccountID = @CreatedAccID,
    @StatusMessage = @StatusMsg OUTPUT;

SELECT @StatusMsg AS RezultatCreateMapping;

EXEC dbo.usp_AccountTypeMapping_Read @AccountID = @CreatedAccID;

EXEC dbo.usp_AccountTypeMapping_Update
    @OldAccountTypeID = @TypeID_1,
    @AccountID = @CreatedAccID,
    @NewAccountTypeID = @TypeID_2,
    @RowsAffected = @RowsAffected OUTPUT;

SELECT @RowsAffected AS RanduriActualizate_Mapping;
EXEC dbo.usp_AccountTypeMapping_Read @AccountID = @CreatedAccID;

EXEC dbo.usp_AccountTypeMapping_Delete
    @AccountTypeID = @TypeID_2,
    @AccountID = @CreatedAccID,
    @RowsAffected = @RowsAffected OUTPUT;

SELECT @RowsAffected AS RanduriSterse_Mapping;

EXEC dbo.usp_Accounts_Delete
    @AccountID = @CreatedAccID,
    @RowsAffected = @RowsAffected OUTPUT;






-- Logging + Trigger pentru AccountTypes
CREATE TABLE Log_AccountTypes (
    LogID INT IDENTITY(1,1) PRIMARY KEY,
    AccountTypeID INT,
    TypeName VARCHAR(50),
    InterestRate DECIMAL(5,4),
    MonthlyFee DECIMAL(10,2),
    OperationType VARCHAR(10),
    OperationDate DATETIME DEFAULT GETDATE(),
    SqlLogin NVARCHAR(128) DEFAULT SUSER_SNAME()
);
GO

CREATE OR ALTER TRIGGER trg_AccountTypes_Audit
ON AccountTypes
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @OpType VARCHAR(10) = CASE WHEN EXISTS (SELECT 1 FROM inserted) THEN 'UPDATE' ELSE 'DELETE' END;

    INSERT INTO Log_AccountTypes (AccountTypeID, TypeName, InterestRate, MonthlyFee, OperationType, OperationDate, SqlLogin)
    SELECT d.AccountTypeID, d.TypeName, d.InterestRate, d.MonthlyFee, @OpType, GETDATE(), SUSER_SNAME()
    FROM deleted d;
END;
GO

-- Logging + Trigger pt Accounts
CREATE TABLE Log_Accounts (
    LogID INT IDENTITY(1,1) PRIMARY KEY,
    AccountID INT,
    BranchID INT,
    CustomerID INT,
    AccountNumber VARCHAR(30),
    Balance DECIMAL(18,2),
    Currency VARCHAR(3),
    AccountStatus VARCHAR(20),
    OpenedDate DATETIME,
    OperationType VARCHAR(10),
    OperationDate DATETIME DEFAULT GETDATE(),
    SqlLogin NVARCHAR(128) DEFAULT SUSER_SNAME()
);
GO

CREATE OR ALTER TRIGGER trg_Accounts_Audit
ON Accounts
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @OpType VARCHAR(10) = CASE WHEN EXISTS (SELECT 1 FROM inserted) THEN 'UPDATE' ELSE 'DELETE' END;

    INSERT INTO Log_Accounts (AccountID, BranchID, CustomerID, AccountNumber, Balance, Currency, AccountStatus, OpenedDate, OperationType, OperationDate, SqlLogin)
    SELECT d.AccountID, d.BranchID, d.CustomerID, d.AccountNumber, d.Balance, d.Currency, d.AccountStatus, d.OpenedDate, @OpType, GETDATE(), SUSER_SNAME()
    FROM deleted d;
END;
GO

--Logging + Trigger pt AccountTypeMapping
CREATE TABLE Log_AccountTypeMapping (
    LogID INT IDENTITY(1,1) PRIMARY KEY,
    AccountTypeID INT,
    AccountID INT,
    OperationType VARCHAR(10),
    OperationDate DATETIME DEFAULT GETDATE(),
    SqlLogin NVARCHAR(128) DEFAULT SUSER_SNAME()
);
GO

CREATE OR ALTER TRIGGER trg_AccountTypeMapping_Audit
ON AccountTypeMapping
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @OpType VARCHAR(10) = CASE WHEN EXISTS (SELECT 1 FROM inserted) THEN 'UPDATE' ELSE 'DELETE' END;

    INSERT INTO Log_AccountTypeMapping (AccountTypeID, AccountID, OperationType, OperationDate, SqlLogin)
    SELECT d.AccountTypeID, d.AccountID, @OpType, GETDATE(), SUSER_SNAME()
    FROM deleted d;
END;
GO




SELECT * FROM Log_AccountTypeMapping;
SELECT * FROM Log_Accounts;
SELECT * FROM Log_AccountTypes;





-- Conturi active cu sold mare
CREATE OR ALTER VIEW dbo.vw_ActiveAccountsWithPackages
AS
SELECT 
    a.AccountID,
    a.AccountNumber,
    a.Currency,
    a.Balance,
    a.AccountStatus,
    at.TypeName,
    at.InterestRate,
    at.MonthlyFee
FROM Accounts a
JOIN AccountTypeMapping atm ON a.AccountID = atm.AccountID
JOIN AccountTypes at ON atm.AccountTypeID = at.AccountTypeID
WHERE a.AccountStatus = 'Active' AND a.Balance >= 20000.00;
GO

-- Sumar statistic per tip de cont
CREATE OR ALTER VIEW dbo.vw_PackageSummary
AS
SELECT 
    at.TypeName,
    at.MonthlyFee,
    COUNT(a.AccountID) AS TotalAccounts,
    SUM(a.Balance) AS TotalBalance
FROM AccountTypes at
JOIN AccountTypeMapping atm ON at.AccountTypeID = atm.AccountTypeID
JOIN Accounts a ON atm.AccountID = a.AccountID
WHERE at.MonthlyFee > 10.00
GROUP BY at.TypeName, at.MonthlyFee;
GO

-- indecsi nonclstered
CREATE NONCLUSTERED INDEX IX_Accounts_Status_Balance
ON Accounts (AccountStatus, Balance)
INCLUDE (AccountNumber, Currency);

CREATE NONCLUSTERED INDEX IX_AccountTypes_MonthlyFee
ON AccountTypes (MonthlyFee)
INCLUDE (TypeName, InterestRate);

CREATE NONCLUSTERED INDEX IX_AccountTypeMapping_AccountID
ON AccountTypeMapping (AccountID)
INCLUDE (AccountTypeID);
GO





-- indecsi
SELECT 
    OBJECT_NAME(i.object_id) AS Tabela,
    i.name AS NumeIndex,
    i.type_desc AS TipIndex,
    STRING_AGG(c.name, ', ') WITHIN GROUP (ORDER BY ic.key_ordinal) AS ColoaneCheie
FROM sys.indexes i
JOIN sys.index_columns ic ON i.object_id = ic.object_id AND i.index_id = ic.index_id
JOIN sys.columns c ON ic.object_id = c.object_id AND ic.column_id = c.column_id
WHERE i.name IN (
    'IX_Accounts_Status_Balance',
    'IX_AccountTypes_MonthlyFee',
    'IX_AccountTypeMapping_AccountID'
)
AND ic.is_included_column = 0
GROUP BY i.object_id, i.name, i.type_desc;



-- actual excution plan
SELECT * FROM dbo.vw_ActiveAccountsWithPackages;
SELECT * FROM dbo.vw_PackageSummary;




SELECT OBJECT_NAME(s.object_id) AS TableName, i.name AS IndexName, s.user_seeks, s.user_scans
FROM sys.dm_db_index_usage_stats s
JOIN sys.indexes i ON s.object_id = i.object_id AND s.index_id = i.index_id
WHERE s.database_id = DB_ID('BankManagement') AND i.type_desc = 'NONCLUSTERED';
