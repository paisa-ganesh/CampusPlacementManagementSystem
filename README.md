# Campus Placement Management System

A Java 21, JDBC and MySQL console project following the supplied project specification.

## Project structure

- `src/main/java/com/codegnan/app/cpms/Main.java` — all application logic; one class and one `main()` method.
- `database/schema.sql` — creates the database and normalized tables.
- `pom.xml` — Maven configuration and MySQL JDBC driver.

## Requirements

- JDK 21
- MySQL Server 8.x
- IntelliJ IDEA or Eclipse
- Maven (or import the project as a Maven project)

## Setup

1. Start MySQL Server.
2. Open `database/schema.sql` in MySQL Workbench and execute the complete script.
3. Open the project folder in IntelliJ IDEA as a Maven project.
4. In `Main.java`, update:
   `DB_PASSWORD = "YOUR_MYSQL_PASSWORD"`
   with your local MySQL password. The username is `root` by default; change `DB_USER` if needed.
5. Allow Maven to download MySQL Connector/J.
6. Run `Main.java`.

The JDBC URL expects MySQL on `localhost:3306`. If your server uses a different port, update the URL.

## Usage

- Register students from the main menu. Exactly six integer semester marks are required.
- The application calculates the arithmetic average of those six marks.
- Skills are trimmed, converted to uppercase and deduplicated.
- Use the Admin menu to add jobs, inspect records, decide pending applications and view reports.
- Students enter their generated student ID to access their own profile and applications.

The classroom specification intentionally uses role selection rather than password authentication. The admin menu is therefore a demonstration role, not a secure production login.

## Notes

- Registration inserts the student, six marks and skills in one transaction.
- PreparedStatement is used for SQL containing user input.
- Database-generated IDs are read using `getGeneratedKeys()`.
- Semester marks and skills are stored in separate child tables.
- The database unique constraint prevents duplicate applications.
- An application can move from PENDING to SELECTED or REJECTED only once.

## Sample test data

Student:
- Name: Ananya Rao
- Department: CSE
- Marks: 80, 75, 85, 70, 90, 80
- Skills: java, SQL

Expected average: 80.00%

Jobs:
- ExampleTech / Java Trainee / 70
- CitySoft / Support Trainee / 55

Ananya is eligible for both jobs.
