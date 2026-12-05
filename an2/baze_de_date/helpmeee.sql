USE master;
GO

ALTER DATABASE BankManagement SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
GO

DROP DATABASE BankManagement;
GO

-- ============================================================================
-- 1. CREAREA TABELELOR INIȚIALE + TABELUL DE LEĂTURI ELIMINATE
-- ============================================================================

CREATE TABLE Branches(
    BranchID INT PRIMARY KEY IDENTITY(1, 1),
    BranchName NVARCHAR(100) NOT NULL,
    BranchCode VARCHAR(10) UNIQUE NOT NULL,
    BranchAddress NVARCHAR(255) NOT NULL,
    City NVARCHAR(100) NOT NULL,
    PhoneNumber VARCHAR(20)
);

CREATE TABLE AccountTypes(
    AccountTypeID INT PRIMARY KEY IDENTITY(1, 1),
    TypeName VARCHAR(50) UNIQUE NOT NULL,
    InterestRate DECIMAL(5, 4) DEFAULT 0.00 CHECK (InterestRate >= 0),
    MonthlyFee DECIMAL(10, 2) DEFAULT 0.00
);

CREATE TABLE Customers(
    CustomerID INT PRIMARY KEY IDENTITY(1, 1),
    FirstName NVARCHAR(100) NOT NULL,
    LastName NVARCHAR(100) NOT NULL,
    PersonalNumericCode VARCHAR(20) UNIQUE NOT NULL,
    DateOfBirth DATE NOT NULL CHECK (DateOfBirth <= GETDATE()),
    Email VARCHAR(100) UNIQUE,
    PhoneNumber VARCHAR(20) NOT NULL,
    CustomerAddress NVARCHAR(255)
);

CREATE TABLE Employees(
    EmployeeID INT IDENTITY(1,1) PRIMARY KEY,
    BranchID INT NOT NULL,
    FirstName NVARCHAR(100) NOT NULL,
    LastName NVARCHAR(100) NOT NULL,
    JobTitle VARCHAR(50) NOT NULL,
    HireDate DATE DEFAULT GETDATE(),
    Salary DECIMAL(10,2) NOT NULL CHECK (Salary > 0),
    CONSTRAINT FK_Employees_Branches FOREIGN KEY (BranchID) REFERENCES Branches(BranchID)
);

CREATE TABLE Accounts (
    AccountID INT IDENTITY(1,1) PRIMARY KEY,
    BranchID INT NOT NULL,
    AccountTypeID INT NOT NULL,
    AccountNumber VARCHAR(30) UNIQUE NOT NULL,
    Balance DECIMAL(18,2) DEFAULT 0.00,
    Currency VARCHAR(3) DEFAULT 'USD',
    AccountStatus VARCHAR(20) DEFAULT 'Active' CHECK (AccountStatus IN ('Active', 'Suspended', 'Closed')),
    OpenedDate DATETIME DEFAULT GETDATE(),
    CONSTRAINT FK_Accounts_Branches FOREIGN KEY (BranchID) REFERENCES Branches(BranchID),
    CONSTRAINT FK_Accounts_AccountTypes FOREIGN KEY (AccountTypeID) REFERENCES AccountTypes(AccountTypeID)
);

CREATE TABLE CustomerAccounts(
    CustomerID INT NOT NULL,
    AccountID INT NOT NULL,
    AccountRole VARCHAR(30) DEFAULT 'Primary' CHECK (AccountRole IN ('Primary', 'Secondary', 'Guarantor')),
    LinkDate DATETIME DEFAULT GETDATE(),
    PRIMARY KEY (CustomerID, AccountID),
    CONSTRAINT FK_CustomerAccounts_Customers FOREIGN KEY (CustomerID) REFERENCES Customers(CustomerID),
    CONSTRAINT FK_CustomerAccounts_Accounts FOREIGN KEY (AccountID) REFERENCES Accounts(AccountID)
);

CREATE TABLE Transactions (
    TransactionID INT IDENTITY(1,1) PRIMARY KEY,
    AccountID INT NOT NULL,
    TransactionType VARCHAR(20) NOT NULL CHECK (TransactionType IN ('Deposit', 'Withdrawal', 'Transfer', 'Fee')),
    Amount DECIMAL(18,2) NOT NULL CHECK (Amount > 0),
    TransactionDate DATETIME DEFAULT GETDATE(),
    Description NVARCHAR(255),
    CONSTRAINT FK_Transactions_Accounts FOREIGN KEY (AccountID) REFERENCES Accounts(AccountID)
);

CREATE TABLE Cards (
    CardID INT IDENTITY(1,1) PRIMARY KEY,
    AccountID INT NOT NULL,
    CardNumber VARCHAR(16) UNIQUE NOT NULL,
    CardType VARCHAR(20) NOT NULL CHECK (CardType IN ('Debit', 'Credit')),
    ExpiryDate DATE NOT NULL,
    CVV VARCHAR(4) NOT NULL,
    IsActive BIT DEFAULT 1,
    CONSTRAINT FK_Cards_Accounts FOREIGN KEY (AccountID) REFERENCES Accounts(AccountID)
);

CREATE TABLE Loans (
    LoanID INT IDENTITY(1,1) PRIMARY KEY,
    CustomerID INT NOT NULL,
    BranchID INT NOT NULL,
    LoanAmount DECIMAL(18,2) NOT NULL CHECK (LoanAmount > 0),
    InterestRate DECIMAL(5,4) NOT NULL,
    TermInMonths INT NOT NULL CHECK (TermInMonths > 0),
    StartDate DATE DEFAULT GETDATE(),
    LoanStatus VARCHAR(20) DEFAULT 'Pending' CHECK (LoanStatus IN ('Pending', 'Approved', 'PaidOff', 'Defaulted')),
    CONSTRAINT FK_Loans_Customers FOREIGN KEY (CustomerID) REFERENCES Customers(CustomerID),
    CONSTRAINT FK_Loans_Branches FOREIGN KEY (BranchID) REFERENCES Branches(BranchID)
);

CREATE TABLE LoanPayments (
    PaymentID INT IDENTITY(1,1) PRIMARY KEY,
    LoanID INT NOT NULL,
    PaymentAmount DECIMAL(18,2) NOT NULL CHECK (PaymentAmount > 0),
    PaymentDate DATETIME DEFAULT GETDATE(),
    PrincipalAmount DECIMAL(18,2) NOT NULL,
    InterestAmount DECIMAL(18,2) NOT NULL,
    CONSTRAINT FK_LoanPayments_Loans FOREIGN KEY (LoanID) REFERENCES Loans(LoanID)
);

CREATE TABLE Legaturi_Eliminate (
    EliminationID INT IDENTITY(1,1) PRIMARY KEY,
    NumeTabelSt NVARCHAR(100),
    IdSt INT,
    NumeTabelDr NVARCHAR(100),
    IdDr INT,
    EliminationDate DATETIME DEFAULT GETDATE()
);
GO

-- ============================================================================
-- 2. POPULAREA CU DATE (10 ÎNREGISTRĂRI PER TABEL)
-- ============================================================================

INSERT INTO Branches (BranchName, BranchCode, BranchAddress, City, PhoneNumber) VALUES
('Central Branch', 'BR001', 'Str. Universitatii 10', 'Cluj-Napoca', '0264111222'),
('Unirii Branch', 'BR002', 'Bulevardul Titulescu 15', 'Bucuresti', '0213334444'),
('Copou Branch', 'BR003', 'Bulevardul Titulescu 20', 'Iasi', '0232555666'),
('Victory Square Branch', 'BR004', 'Calea Victoriei 12', 'Bucuresti', '0217778888'),
('Timisoara Branch', 'BR005', 'Pta Victoriei 2', 'Timisoara', '0256112233'),
('Brasov Branch', 'BR006', 'Str. Republicii 4', 'Brasov', '0268123456'),
('Constanta Branch', 'BR007', 'Bd. Mamaia 50', 'Constanta', '0241654321'),
('Sibiu Branch', 'BR008', 'Pta Mare 1', 'Sibiu', '0269988776'),
('Oradea Branch', 'BR009', 'Str. Independentei 5', 'Oradea', '0259445566'),
('Craiova Branch', 'BR010', 'Craiovei 14', 'Craiova', '0251332211');

INSERT INTO AccountTypes (TypeName, InterestRate, MonthlyFee) VALUES
('Standard Checking', 0.0000, 5.00),
('Savings Account', 0.0350, 0.00),
('Premium Checking', 0.0100, 15.00),
('Student Account', 0.0050, 0.00),
('Business Account', 0.0200, 25.00),
('Retirement Account', 0.0450, 0.00),
('Junior Account', 0.0150, 0.00),
('Gold Account', 0.0250, 30.00),
('Platinum Account', 0.0300, 50.00),
('Investor Account', 0.0400, 20.00);

INSERT INTO Customers (FirstName, LastName, PersonalNumericCode, DateOfBirth, Email, PhoneNumber, CustomerAddress) VALUES
('Ioan', 'Risca', '2950325432109', '1995-03-25', 'risca.ioan@yahoo.com', '0722333444', 'B-dul Libertatii 22, Bucuresti'),
('Luca', 'Racoti', '1901114512388', '1990-11-14', 'luca.racoti@gmail.com', '0763444555', 'Str. Lapusna 3, Iasi'),
('Alexandra', 'Popovici', '1980512123456', '1998-05-12', 'alexandra.popovici@gmail.com', '0740111222', 'Str. Memorandumului 5, Cluj-Napoca'),
('Valeriu', 'Nistor', '2990708112233', '1999-07-08', 'valeriu.nist@gmail.com', '0751222333', 'Calea Dorobantilor 45, Bucuresti'),
('Antonio', 'Russano', '1851204223344', '1985-12-04', 'a.russ@gmail.com', '0770889900', 'Str. Horei 12, Cluj-Napoca'),
('Elena', 'Dumitrescu', '2940203112233', '1994-02-03', 'elena.d@gmail.com', '0721112233', 'Str. Luncii 1, Timisoara'),
('Mihai', 'Ionescu', '1880405223344', '1988-04-05', 'mihai.i@yahoo.com', '0733445566', 'Bd. Eroilor 8, Brasov'),
('Cristina', 'Pop', '2920607334455', '1992-06-07', 'cristina.p@gmail.com', '0744556677', 'Str. Castanilor 9, Cluj-Napoca'),
('Gabriel', 'Marinescu', '1790809445566', '1979-08-09', 'gabriel.m@gmail.com', '0755667788', 'Pta Unirii 4, Iasi'),
('Andreea', 'Vasilescu', '2960910556677', '1996-09-10', 'andreea.v@gmail.com', '0766778899', 'Str. Jiului 15, Craiova');

INSERT INTO Employees (BranchID, FirstName, LastName, JobTitle, HireDate, Salary) VALUES
(1, 'Ana', 'Munteanu', 'Branch Manager', '2015-06-01', 6500.00),
(1, 'Ioana', 'Stancu', 'Cashier', '2020-03-15', 3200.00),
(2, 'Radu', 'Constantin', 'Loan Officer', '2018-09-10', 4800.00),
(3, 'Carmen', 'Vasile', 'Customer Advisor', '2021-01-20', 3500.00),
(4, 'Mihai', 'Petrescu', 'Branch Manager', '2014-11-05', 7000.00),
(5, 'George', 'Enescu', 'Cashier', '2022-02-10', 3100.00),
(6, 'Diana', 'Spataru', 'Advisor', '2019-07-11', 3900.00),
(7, 'Paul', 'Badescu', 'Manager', '2016-04-12', 6200.00),
(8, 'Sorin', 'Oprea', 'Loan Officer', '2020-08-19', 4500.00),
(9, 'Ioan', 'Botezatu', 'Cashier', '2023-01-10', 3000.00);

INSERT INTO Accounts (BranchID, AccountTypeID, AccountNumber, Balance, Currency, AccountStatus, OpenedDate) VALUES
(1, 1, 'RO49RNCB0123456789010001', 2450.50, 'RON', 'Active', '2022-01-15'),
(1, 2, 'RO49RNCB0123456789010002', 12500.00, 'RON', 'Active', '2022-02-20'),
(2, 3, 'RO14BRDE4567891234560001', 45000.00, 'RON', 'Active', '2021-05-10'),
(3, 4, 'RO55BTRL9876543210980001', 850.30, 'RON', 'Active', '2023-10-05'),
(4, 1, 'RO88INGB1122334455660001', 3100.00, 'EUR', 'Active', '2023-03-12'),
(2, 2, 'RO14BRDE4567891234560002', 23000.00, 'RON', 'Active', '2023-08-15'),
(5, 5, 'RO50RZBB1234567890120001', 67000.00, 'RON', 'Active', '2020-01-10'),
(6, 6, 'RO99BTRL1111222233330001', 1200.00, 'USD', 'Active', '2022-06-18'),
(7, 7, 'RO22BRDE9999888877770001', 450.00, 'RON', 'Active', '2023-11-20'),
(8, 8, 'RO33INGB4444555566660001', 99000.00, 'EUR', 'Active', '2021-12-05');

INSERT INTO CustomerAccounts (CustomerID, AccountID, AccountRole, LinkDate) VALUES
(1, 1, 'Primary', '2022-01-15'),
(1, 2, 'Primary', '2022-02-20'),
(2, 3, 'Primary', '2021-05-10'),
(3, 4, 'Primary', '2023-10-05'),
(4, 5, 'Primary', '2023-03-12'),
(2, 6, 'Primary', '2023-08-15'),
(5, 6, 'Secondary', '2023-08-15'),
(6, 7, 'Primary', '2020-01-10'),
(7, 8, 'Primary', '2022-06-18'),
(8, 9, 'Primary', '2023-11-20');

INSERT INTO Transactions (AccountID, TransactionType, Amount, TransactionDate, Description) VALUES
(1, 'Deposit', 1000.00, '2026-01-10 10:30:00', 'Monthly Salary'),
(1, 'Withdrawal', 200.00, '2026-01-12 14:15:00', 'ATM Withdrawal'),
(2, 'Deposit', 5000.00, '2026-01-15 09:00:00', 'Savings deposit'),
(3, 'Transfer', 1500.00, '2026-01-18 16:45:00', 'Rent payment'),
(4, 'Withdrawal', 100.00, '2026-01-20 11:20:00', 'Supermarket purchase'),
(5, 'Deposit', 300.00, '2026-01-21 12:00:00', 'Gift'),
(6, 'Transfer', 2500.00, '2026-01-22 13:30:00', 'Invoice payment'),
(7, 'Deposit', 10000.00, '2026-01-23 15:00:00', 'Business revenue'),
(8, 'Withdrawal', 50.00, '2026-01-24 09:15:00', 'Coffee shop'),
(9, 'Fee', 15.00, '2026-01-25 10:00:00', 'Monthly fee');

INSERT INTO Cards (AccountID, CardNumber, CardType, ExpiryDate, CVV, IsActive) VALUES
(1, '4532781293847561', 'Debit', '2028-05-30', '123', 1),
(2, '5412758963251478', 'Credit', '2027-12-31', '456', 1),
(3, '4000123456789010', 'Debit', '2029-03-31', '789', 1),
(4, '5234567890123456', 'Debit', '2026-09-30', '321', 1),
(5, '4111222233334444', 'Credit', '2028-11-30', '555', 1),
(6, '5555444433332222', 'Debit', '2027-01-31', '666', 1),
(7, '4222333344445555', 'Credit', '2030-05-31', '777', 1),
(8, '5333222211110000', 'Debit', '2026-08-31', '888', 1),
(9, '4444555566667777', 'Debit', '2029-10-31', '999', 1),
(10, '5111000099998888', 'Credit', '2028-12-31', '101', 1);

INSERT INTO Loans (CustomerID, BranchID, LoanAmount, InterestRate, TermInMonths, StartDate, LoanStatus) VALUES
(1, 1, 25000.00, 0.0850, 60, '2023-06-01', 'Approved'),
(2, 2, 120000.00, 0.0690, 300, '2021-08-15', 'Approved'),
(3, 3, 10000.00, 0.0900, 24, '2024-02-10', 'Approved'),
(4, 4, 45000.00, 0.0750, 48, '2022-05-12', 'Approved'),
(5, 5, 80000.00, 0.0650, 120, '2023-01-20', 'Approved'),
(6, 6, 15000.00, 0.0800, 36, '2023-09-15', 'Approved'),
(7, 7, 200000.00, 0.0590, 360, '2020-11-01', 'Approved'),
(8, 8, 5000.00, 0.1000, 12, '2024-01-05', 'Approved'),
(9, 9, 30000.00, 0.0820, 60, '2023-04-18', 'Approved'),
(10, 10, 60000.00, 0.0700, 72, '2022-10-10', 'Approved');

INSERT INTO LoanPayments (LoanID, PaymentAmount, PaymentDate, PrincipalAmount, InterestAmount) VALUES
(1, 515.50, '2026-01-05 10:00:00', 390.50, 125.00),
(1, 515.50, '2026-02-05 10:00:00', 393.20, 122.30),
(2, 850.00, '2026-01-10 11:30:00', 160.00, 690.00),
(3, 456.00, '2026-01-15 12:00:00', 381.00, 75.00),
(4, 1050.00, '2026-01-16 11:00:00', 850.00, 200.00),
(5, 920.00, '2026-01-17 14:00:00', 700.00, 220.00),
(6, 470.00, '2026-01-18 09:30:00', 390.00, 80.00),
(7, 1200.00, '2026-01-19 16:00:00', 300.00, 900.00),
(8, 440.00, '2026-01-20 10:15:00', 390.00, 50.00),
(9, 610.00, '2026-01-21 11:45:00', 500.00, 110.00);
GO