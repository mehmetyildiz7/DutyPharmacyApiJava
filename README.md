# Duty Pharmacy App Java

Java/Spring Boot app that combines the API and collector into one process.
It uses a local file-backed H2 database under `./data/duty-pharmacy-db`.

## Endpoints

- `GET /province/checkhealth`
- `GET /province/getprovinces`
- `GET /province/getdutypharmacies?provinceId=34`
- `GET /province/getnearestdutypharmacies?latitude=41.0082&longitude=28.9784`
- `GET /province/getoutdatedpharmacies`
- `GET /province/setdutypharmacyborders`
- `GET /mobileapp/checkads`

The service accepts both lowercase and original PascalCase route variants for compatibility.

## Required environment variables

- `MOBILE_APP_CONFIGURATION_INTERSTITIAL_ADS_ENABLED`
- `MOBILE_APP_CONFIGURATION_BANNER_ADS_ENABLED`
- Optional collector overrides:
  - `COLLECTOR_CRON`
  - `COLLECTOR_ZONE`
  - `COLLECTOR_RUN_ON_STARTUP`
  - `COLLECTOR_SLEEP_ENABLED`
  - `COLLECTOR_SLEEP_INTERVAL`
  - `COLLECTOR_SCRAPER_API_ENABLED`
  - `COLLECTOR_REQUEST_TIMEOUT`
  - `COLLECTOR_BASE_URL_SUFFIX`
  - `COLLECTOR_WORKERS_JSON`

The database is created automatically on first run. The province reference table is seeded from `src/main/resources/provinces.csv` at startup.

## Local build

Use a Java 21 runtime:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat build
```

Run the app with `.\gradlew.bat bootRun`. The embedded database file will be created automatically.
