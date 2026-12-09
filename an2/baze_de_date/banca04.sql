USE BankManagement;
GO

INSERT INTO Branches (BranchName, BranchCode, BranchAddress, City, PhoneNumber) VALUES
('Timisoara Branch', 'BR005', 'Pta Victoriei 2', 'Timisoara', '0256112233'),
('Brasov Branch', 'BR006', 'Str. Republicii 4', 'Brasov', '0268123456'),
('Constanta Branch', 'BR007', 'Bd. Mamaia 50', 'Constanta', '0241654321'),
('Sibiu Branch', 'BR008', 'Pta Mare 1', 'Sibiu', '0269988776'),
('Oradea Branch', 'BR009', 'Str. Independentei 5', 'Oradea', '0259445566'),
('Craiova Branch', 'BR010', 'Craiovei 14', 'Craiova', '0251332211');

INSERT INTO AccountTypes (TypeName, InterestRate, MonthlyFee) VALUES
('Business Account', 0.0200, 25.00),
('Retirement Account', 0.0450, 0.00),
('Junior Account', 0.0150, 0.00),
('Gold Account', 0.0250, 30.00),
('Platinum Account', 0.0300, 50.00),
('Investor Account', 0.0400, 20.00);

INSERT INTO Customers (FirstName, LastName, PersonalNumericCode, DateOfBirth, Email, PhoneNumber, CustomerAddress) VALUES
('Elena', 'Dumitrescu', '2940203112233', '1994-02-03', 'elena.d@gmail.com', '0721112233', 'Str. Luncii 1, Timisoara'),
('Mihai', 'Ionescu', '1880405223344', '1988-04-05', 'mihai.i@yahoo.com', '0733445566', 'Bd. Eroilor 8, Brasov'),
('Cristina', 'Pop', '2920607334455', '1992-06-07', 'cristina.p@gmail.com', '0744556677', 'Str. Castanilor 9, Cluj-Napoca'),
('Gabriel', 'Marinescu', '1790809445566', '1979-08-09', 'gabriel.m@gmail.com', '0755667788', 'Pta Unirii 4, Iasi'),
('Andreea', 'Vasilescu', '2960910556677', '1996-09-10', 'andreea.v@gmail.com', '0766778899', 'Str. Jiului 15, Craiova'),
('Andreea', 'Vasilescu', '2960910556677', '1996-09-10', 'andreea.v@gmail.com', '0766778899', 'Str. Jiului 15, Craiova');

INSERT INTO Employees (BranchID, FirstName, LastName, JobTitle, HireDate, Salary) VALUES
(5, 'George', 'Enescu', 'Cashier', '2022-02-10', 3100.00),
(6, 'Diana', 'Spataru', 'Advisor', '2019-07-11', 3900.00),
(7, 'Paul', 'Badescu', 'Manager', '2016-04-12', 6200.00),
(8, 'Sorin', 'Oprea', 'Loan Officer', '2020-08-19', 4500.00),
(9, 'Ioan', 'Botezatu', 'Cashier', '2023-01-10', 3000.00);

INSERT INTO Accounts (BranchID, AccountTypeID, AccountNumber, Balance, Currency, AccountStatus, OpenedDate) VALUES
(5, 5, 'RO50RZBB1234567890120001', 67000.00, 'RON', 'Active', '2020-01-10'),
(6, 6, 'RO99BTRL1111222233330001', 1200.00, 'USD', 'Active', '2022-06-18'),
(7, 7, 'RO22BRDE9999888877770001', 450.00, 'RON', 'Active', '2023-11-20'),
(8, 8, 'RO33INGB4444555566660001', 99000.00, 'EUR', 'Active', '2021-12-05');

INSERT INTO CustomerAccounts (CustomerID, AccountID, AccountRole, LinkDate) VALUES
(5, 5, 'Primary', '2022-11-20');

INSERT INTO Transactions (AccountID, TransactionType, Amount, TransactionDate, Description) VALUES
(5, 'Deposit', 300.00, '2026-01-21 12:00:00', 'Gift'),
(6, 'Transfer', 2500.00, '2026-01-22 13:30:00', 'Invoice payment'),
(7, 'Deposit', 10000.00, '2026-01-23 15:00:00', 'Business revenue'),
(8, 'Withdrawal', 50.00, '2026-01-24 09:15:00', 'Coffee shop'),
(9, 'Fee', 15.00, '2026-01-25 10:00:00', 'Monthly fee');

INSERT INTO Cards (AccountID, CardNumber, CardType, ExpiryDate, CVV, IsActive) VALUES
(5, '4111222233334444', 'Credit', '2028-11-30', '555', 1),
(6, '5555444433332222', 'Debit', '2027-01-31', '666', 1),
(7, '4222333344445555', 'Credit', '2030-05-31', '777', 1),
(8, '5333222211110000', 'Debit', '2026-08-31', '888', 1),
(9, '4444555566667777', 'Debit', '2029-10-31', '999', 1),
(10, '5111000099998888', 'Credit', '2028-12-31', '101', 1);

INSERT INTO Loans (CustomerID, BranchID, LoanAmount, InterestRate, TermInMonths, StartDate, LoanStatus) VALUES
(4, 4, 45000.00, 0.0750, 48, '2022-05-12', 'Approved'),
(5, 5, 80000.00, 0.0650, 120, '2023-01-20', 'Approved'),
(6, 6, 15000.00, 0.0800, 36, '2023-09-15', 'Approved'),
(7, 7, 200000.00, 0.0590, 360, '2020-11-01', 'Approved'),
(8, 8, 5000.00, 0.1000, 12, '2024-01-05', 'Approved'),
(9, 9, 30000.00, 0.0820, 60, '2023-04-18', 'Approved'),
(10, 10, 60000.00, 0.0700, 72, '2022-10-10', 'Approved');

INSERT INTO LoanPayments (LoanID, PaymentAmount, PaymentDate, PrincipalAmount, InterestAmount) VALUES
(4, 1050.00, '2026-01-16 11:00:00', 850.00, 200.00),
(5, 920.00, '2026-01-17 14:00:00', 700.00, 220.00),
(6, 470.00, '2026-01-18 09:30:00', 390.00, 80.00),
(7, 1200.00, '2026-01-19 16:00:00', 300.00, 900.00),
(8, 440.00, '2026-01-20 10:15:00', 390.00, 50.00),
(9, 610.00, '2026-01-21 11:45:00', 500.00, 110.00);
GO



-- 1:N -> N:1 (Branches 1:n & Employees)
ALTER TABLE Branches ADD EmployeeID INT NULL;
GO

UPDATE b
SET b.EmployeeID = e.EmployeeID
FROM Branches b
JOIN Employees e ON b.BranchID = e.BranchID;
GO

ALTER TABLE Employees DROP CONSTRAINT FK_Employees_Branches;
ALTER TABLE Employees DROP COLUMN BranchID;
ALTER TABLE Branches ADD CONSTRAINT FK_Branches_Employees FOREIGN KEY (EmployeeID) REFERENCES Employees(EmployeeID);
GO

-- 1:N -> M:N (AccountTypes 1:n & Accounts)
CREATE TABLE AccountTypeMapping (
    AccountTypeID INT NOT NULL,
    AccountID INT NOT NULL,
    PRIMARY KEY (AccountTypeID, AccountID),
    CONSTRAINT FK_ATM_AccountTypes FOREIGN KEY (AccountTypeID) REFERENCES AccountTypes(AccountTypeID),
    CONSTRAINT FK_ATM_Accounts FOREIGN KEY (AccountID) REFERENCES Accounts(AccountID)
);
GO

INSERT INTO AccountTypeMapping (AccountTypeID, AccountID)
SELECT AccountTypeID, AccountID FROM Accounts;
GO

ALTER TABLE Accounts DROP CONSTRAINT FK_Accounts_AccountTypes;
ALTER TABLE Accounts DROP COLUMN AccountTypeID;
GO

-- M:N -> 1:N (Customers & Accounts)
ALTER TABLE Accounts ADD CustomerID INT NULL;
GO

CREATE TABLE Legaturi_Eliminate (
    EliminationID INT IDENTITY(1,1) PRIMARY KEY,
    NumeTabelSt NVARCHAR(100),
    IdSt INT,
    NumeTabelDr NVARCHAR(100),
    IdDr INT,
    EliminationDate DATETIME DEFAULT GETDATE()
);
GO

INSERT INTO Legaturi_Eliminate (NumeTabelSt, IdSt, NumeTabelDr, IdDr)
SELECT 'Customers', ca.CustomerID, 'Accounts', ca.AccountID
FROM CustomerAccounts ca
JOIN (
    SELECT AccountID, MAX(CustomerID) AS MaxCustomerID
    FROM CustomerAccounts
    GROUP BY AccountID
) sub ON ca.AccountID = sub.AccountID
WHERE ca.CustomerID <> sub.MaxCustomerID;
GO

UPDATE a
SET a.CustomerID = sub.MaxCustomerID
FROM Accounts a
JOIN (
    SELECT AccountID, MAX(CustomerID) AS MaxCustomerID
    FROM CustomerAccounts
    GROUP BY AccountID
) sub ON a.AccountID = sub.AccountID;
GO

UPDATE Accounts SET CustomerID = 1 WHERE CustomerID IS NULL;
GO

ALTER TABLE Accounts ALTER COLUMN CustomerID INT NOT NULL;
ALTER TABLE Accounts ADD CONSTRAINT FK_Accounts_Customers FOREIGN KEY (CustomerID) REFERENCES Customers(CustomerID);
DROP TABLE CustomerAccounts;
GO

-- 1:N -> 1:1 (Branches 1:n & Loans)
DELETE FROM LoanPayments
WHERE LoanID NOT IN (
    SELECT MIN(LoanID)
    FROM Loans
    GROUP BY BranchID
);

DELETE FROM Loans 
WHERE LoanID NOT IN (
    SELECT MIN(LoanID) 
    FROM Loans 
    GROUP BY BranchID
);
GO

ALTER TABLE Loans ADD CONSTRAINT UQ_Loans_BranchID UNIQUE (BranchID);
GO



SELECT * FROM Branches;
SELECT * FROM Employees;

SELECT * FROM AccountTypeMapping;
SELECT * FROM AccountTypes
SELECT * FROM Accounts

SELECT * FROM Legaturi_Eliminate;
SELECT * FROM Accounts;
SELECT * FROM Customers


SELECT LoanID, BranchID, LoanAmount FROM Loans;
