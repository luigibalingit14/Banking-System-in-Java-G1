CREATE DATABASE IF NOT EXISTS rgbc_db;
USE rgbc_db;

CREATE TABLE IF NOT EXISTS accounts (
    account_number VARCHAR(15) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    balance DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    pin VARCHAR(4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'Active'
);

INSERT INTO accounts (account_number, name, balance, pin, status) VALUES
('0123-4567-8901', 'Roel Richard', 5000.00, '1111', 'Active'),
('2345-6789-0123', 'Dorie Marie', 0.00, '2222', 'Blocked'),
('3456-7890-1234', 'Railee Darrel', 10000.00, '3333', 'Active'),
('4567-8901-2345', 'Railynne Dessirei', 2500.00, '4444', 'Active'),
('5678-9012-3456', 'Raine Dessirei', 10000.00, '5555', 'Active'),
('0000-000-0000', 'Admin', 0.00, '0000', 'Active');
