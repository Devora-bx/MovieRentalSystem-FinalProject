-- Creating tables
CREATE TABLE IF NOT EXISTS Users (
    id       INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    role     VARCHAR(50)  NOT NULL
);

CREATE TABLE IF NOT EXISTS Movies (
    ID       INT PRIMARY KEY AUTO_INCREMENT,
    Title    VARCHAR(255),
    Category VARCHAR(100),
    Stock    INT
);

CREATE TABLE IF NOT EXISTS Rentals (
    RentalID    INT PRIMARY KEY AUTO_INCREMENT,
    Username    VARCHAR(255),
    MovieID     INT,
    RentalDate  TIMESTAMP,
    isReturned  BOOLEAN DEFAULT FALSE
);

-- Inserting users
MERGE INTO Users (username, password, role) KEY(username)
    VALUES ('admin', 'admin123', 'admin');
MERGE INTO Users (username, password, role) KEY(username)
    VALUES ('israel', '1234', 'USER');
MERGE INTO Users (username, password, role) KEY(username)
    VALUES ('dana', '1234', 'USER');
MERGE INTO Users (username, password, role) KEY(username)
    VALUES ('yossi', '1234', 'USER');

-- Inserting movies
MERGE INTO Movies (Title, Category, Stock) KEY(Title)
    VALUES ('הסנדק', 'דרמה', 5);
MERGE INTO Movies (Title, Category, Stock) KEY(Title)
    VALUES ('מטריקס', 'מדע בדיוני', 3);
MERGE INTO Movies (Title, Category, Stock) KEY(Title)
    VALUES ('מהיר ועצבני', 'פעולה', 0);
MERGE INTO Movies (Title, Category, Stock) KEY(Title)
    VALUES ('בין כוכבים', 'מדע בדיוני', 2);
MERGE INTO Movies (Title, Category, Stock) KEY(Title)
    VALUES ('האביר האפל', 'פעולה', 4);
MERGE INTO Movies (Title, Category, Stock) KEY(Title)
    VALUES ('טיטניק', 'רומנטיקה', 3);
MERGE INTO Movies (Title, Category, Stock) KEY(Title)
    VALUES ('שינדלרס ליסט', 'דרמה', 2);
MERGE INTO Movies (Title, Category, Stock) KEY(Title)
    VALUES ('אבנג׳רס', 'פעולה', 6);

    -- Inserting sample rentals
MERGE INTO Rentals (RentalID, Username, MovieID, RentalDate, isReturned) KEY(RentalID)
    VALUES (1, 'israel', 1, NOW(), FALSE);
MERGE INTO Rentals (RentalID, Username, MovieID, RentalDate, isReturned) KEY(RentalID)
    VALUES (2, 'israel', 2, NOW(), FALSE);
MERGE INTO Rentals (RentalID, Username, MovieID, RentalDate, isReturned) KEY(RentalID)
    VALUES (3, 'dana', 4, NOW(), TRUE);
MERGE INTO Rentals (RentalID, Username, MovieID, RentalDate, isReturned) KEY(RentalID)
    VALUES (4, 'yossi', 5, NOW(), FALSE);