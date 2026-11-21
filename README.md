# Acadence

Coaching academy and test-prep management system (SDA project, Section A).

Ahmed Irfan (23I-0020) and Mudassir Yaseen (23I-0017)

Java desktop application with a JavaFX user interface and an Oracle database. It covers branches, staff
accounts, batches and timetables, student registration, attendance, tests and marks, ranking, result cards,
fee vouchers, payments, guardian calls and reports (15 use cases).

## Requirements

- JDK 21 or newer
- Docker (for Oracle Database XE 21c)

## Database

First time only:

```
docker run -d --name acadence-db -p 1521:1521 --memory=3g -v "$PWD/sql:/sql" -e ORACLE_PASSWORD=AcadenceSys26 -e APP_USER=acadence -e APP_USER_PASSWORD=acadence26 gvenzl/oracle-xe:21-slim-faststart
```

Copy `db.properties.example` to `src/main/resources/db.properties`.

Create (or reset) all tables, the ranking procedure, the audit triggers and the demo data:

```
./reset-db.sh
```

The script also starts the container if it is stopped. All demo dates are relative to the current date, so
reset the database on the morning of a demo.

## Run

```
./mvnw javafx:run
```

D4 Part 3 employee program: `./mvnw compile exec:java`

## Demo accounts

All demo accounts use the password `Acadence2026`.

| Username | Role | Branches |
|---|---|---|
| admin | Administrator | ISB, RWP |
| bm.isb | Branch Manager | ISB |
| bm.rwp | Branch Manager | RWP |
| ali.raza | Teacher | ISB, RWP |
| sana.khan | Teacher | ISB |
| fdo.isb | Front-Desk Officer | ISB |
| fdo.rwp | Front-Desk Officer | RWP |

## Structure

| Package | Layer | Contents |
|---|---|---|
| `com.acadence.ui` | User interface | JavaFX screens (one per use case), `BaseScreen`, `MainScreen`, `FindStudentDialog` |
| `com.acadence.bl.controller` | Business logic | One controller per use case; each SSD system event is a controller method with the same name |
| `com.acadence.bl.model` | Business logic | Domain classes and enums from the domain model |
| `com.acadence.bl.document` | Business logic | Printable documents and the PDF / CSV exporters |
| `com.acadence.bl.report` | Business logic | `Report` (template method) and its three report types |
| `com.acadence.bl.security` | Business logic | `UserSession`, `PasswordHasher` |
| `com.acadence.bl.util` | Business logic | `Validator`, `MarksFileImporter` |
| `com.acadence.bl.exception` | Business logic | `AcadenceException` and its subclasses |
| `com.acadence.db` | Data access | `DBConnection`, `BaseDAO`, `DAOFactory` |
| `com.acadence.db.dao` | Data access | DAO interfaces |
| `com.acadence.db.oracle` | Data access | Oracle implementations of the DAO interfaces |
| `com.acadence.employee` | D4 Part 3 | Employee, Faculty, Staff, ResearchAssistant |

SQL scripts are in `sql/`: `schema.sql`, `procedures.sql` (FINALIZE_TEST and audit triggers), `seed.sql` and
`reset.sql`. Generated PDF and CSV files are saved in `output/`.

## Marks import file

CSV with one row per student: roll number, then the correct and wrong counts for each subject of the test in
order, or `ABSENT` instead of the counts. A header row starting with `roll` is skipped.

```
roll_no,physics_correct,physics_wrong
ISB-26-00431,20,5
ISB-26-00433,ABSENT
```
