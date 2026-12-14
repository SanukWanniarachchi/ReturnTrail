# Reports service testing

Run the Reports tests from `services/reports` with JDK 21 or newer and MySQL 8.4.
Database integration tests use only a separate database whose name contains
`returntrail_reports_test`. The official migrations are owned by Database
Developer 1 and are not included in this branch. Before running the database
tests, prepare an empty test database by applying the official migrations from
`feat/database/reports-schema` (V1 through V3). The tests then validate and use
that schema without running or changing migrations. They never use
`findloop_reports`.

In PowerShell, configure a local test database connection for the current
terminal, then run the full suite:

```powershell
$env:REPORTS_TEST_DB_URL = 'jdbc:mysql://localhost:3306/returntrail_reports_test?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&createDatabaseIfNotExist=true'
$env:REPORTS_TEST_DB_USERNAME = 'root'
$securePassword = Read-Host 'MySQL test account password' -AsSecureString
$env:REPORTS_TEST_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $securePassword).Password
try {
    .\mvnw.cmd test
}
finally {
    Remove-Item Env:REPORTS_TEST_DB_URL -ErrorAction SilentlyContinue
    Remove-Item Env:REPORTS_TEST_DB_USERNAME -ErrorAction SilentlyContinue
    Remove-Item Env:REPORTS_TEST_DB_PASSWORD -ErrorAction SilentlyContinue
}
```

The MySQL test account must be able to create the named test database the first
time. If it cannot, create a new database with a name containing
`returntrail_reports_test` using local MySQL administration tools and apply the
official migrations before running the tests. Never point these variables at
a production database.

The internal Reports endpoints read their service token from
`INTERNAL_SERVICE_TOKEN`. Set that variable to a local test value only when
running the service outside the automated tests. Do not put a real token or a
database password in this file or in Git.
