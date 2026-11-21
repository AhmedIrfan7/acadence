# Acadence

Coaching academy and test-prep management system (SDA project, Section A).

Ahmed Irfan (23I-0020) and Mudassir Yaseen (23I-0017)

## Requirements

- JDK 21 or newer
- Docker (for Oracle Database XE 21c)

## Database

```
docker run -d --name acadence-db -p 1521:1521 --memory=3g -v "$PWD/sql:/sql" -e ORACLE_PASSWORD=AcadenceSys26 -e APP_USER=acadence -e APP_USER_PASSWORD=acadence26 gvenzl/oracle-xe:21-slim-faststart
```

After the first run, start it with `docker start acadence-db`.

Create or reset all tables and demo data: `./reset-db.sh`

Demo accounts (password `Acadence2026`): admin, bm.isb, bm.rwp, ali.raza, sana.khan, fdo.isb, fdo.rwp

Copy `db.properties.example` to `src/main/resources/db.properties`.

## Run

```
./mvnw javafx:run
```

D4 Part 3 employee program: `./mvnw compile exec:java`
