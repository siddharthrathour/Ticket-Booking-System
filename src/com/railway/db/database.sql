CREATE DATABASE IF NOT EXISTS railway_db;
USE railway_db;

-- Users Table (Stores both Users and Admins)
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL, -- 'USER' or 'ADMIN'
    emp_id VARCHAR(50), -- Only for Admins
    identity_no VARCHAR(50) -- Only for Users
);

-- Trains Table (Static info about trains)
CREATE TABLE IF NOT EXISTS trains (
    train_no INT PRIMARY KEY,
    train_name VARCHAR(100) NOT NULL,
    source VARCHAR(100) NOT NULL,
    destination VARCHAR(100) NOT NULL,
    total_sleeper_seats INT NOT NULL,
    total_ac_seats INT NOT NULL,
    departure_time VARCHAR(20) DEFAULT 'N/A',
    arrival_time VARCHAR(20) DEFAULT 'N/A'
);

-- Train Availability Table (Dynamic info per date)
CREATE TABLE IF NOT EXISTS train_availability (
    id INT AUTO_INCREMENT PRIMARY KEY,
    train_no INT NOT NULL,
    journey_date DATE NOT NULL,
    available_sleeper_seats INT NOT NULL,
    available_ac_seats INT NOT NULL,
    status VARCHAR(20) DEFAULT 'RUNNING', -- 'RUNNING' or 'CANCELLED'
    FOREIGN KEY (train_no) REFERENCES trains(train_no),
    UNIQUE(train_no, journey_date)
);

-- Bookings Table
CREATE TABLE IF NOT EXISTS bookings (
    pnr VARCHAR(20) PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    train_no INT NOT NULL,
    journey_date DATE NOT NULL,
    no_of_passengers INT NOT NULL,
    class_type VARCHAR(10) NOT NULL, -- 'SL' or 'AC'
    booking_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) DEFAULT 'CONFIRMED', -- 'CONFIRMED' or 'CANCELLED'
    FOREIGN KEY (username) REFERENCES users(username),
    FOREIGN KEY (train_no) REFERENCES trains(train_no)
);

-- Passengers Table (Optional normalization, for now storing simplified in bookings or separate)
-- Requirement said "name of passanger, age of pesanger". 
-- Since one booking can have up to 5 passengers, we should ideally have a passengers table.
CREATE TABLE IF NOT EXISTS passengers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    pnr VARCHAR(20) NOT NULL,
    name VARCHAR(100) NOT NULL,
    age INT NOT NULL,
    FOREIGN KEY (pnr) REFERENCES bookings(pnr) ON DELETE CASCADE
);
