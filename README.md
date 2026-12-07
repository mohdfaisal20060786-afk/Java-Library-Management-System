# Library Management System

## Project Overview
A desktop-based Library Management System developed using Java Swing and MySQL. It helps manage books, library members, and book issue/return records.

## Features
- Add, update, delete and search books
- Register library members
- Issue books to members
- Return issued books
- Track available book quantity
- Maintain issue and return history
- Store records permanently in MySQL

## Technologies Used
- Java
- Java Swing
- MySQL
- JDBC
- Object-Oriented Programming

## Database Tables
1. `books` – Stores book information and availability.
2. `members` – Stores library member details.
3. `issue_records` – Stores issue and return transactions.

## Project Structure
```text
Java-Library-Management-System/
├── src/
│   ├── DBConnection.java
│   ├── Main.java
│   └── LibraryManagementGUI.java
├── lib/
├── screenshots/
├── README.md
└── .gitignore
```

## How to Run

1. Install JDK and MySQL.
2. Create the `library_management_java` database.
3. Execute the SQL table creation queries.
4. Download MySQL Connector/J and place the JAR file inside `lib`.
5. Configure your MySQL username and password in `DBConnection.java`.
6. Compile:

```bash
javac -cp "lib\*" -d out src\*.java
```

7. Run:

```bash
java -cp "out;lib\*" Main
```

## Learning Outcomes
- Java Swing GUI development
- JDBC database connectivity
- MySQL database management
- CRUD operations
- Object-oriented programming
- Database transactions

## Author
Muhammad Faisal
