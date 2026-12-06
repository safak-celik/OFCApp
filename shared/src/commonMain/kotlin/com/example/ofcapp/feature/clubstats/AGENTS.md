# ClubStats

- Dieses Feature liegt als Kotlin-Paket in `:shared`, nicht als eigenes Gradle-Modul.
- Domain-Modelle und Repository-Verträge gehören nach `domain`; Datenquellen, Adapter, Cache und externe Integrationen gehören nach `data`. Presentation darf keine Data-Typen importieren.
- EA-API-Zugriffe laufen über Ktor in `data/repository/EaClubStatsRepository.kt`. 403-Antworten sind erwartbar; bestehende Fehler- und Fallback-Semantik nicht in erfolgreiche leere Antworten umdeuten.
- Für Such- und Detailabfragen den angefragten `ClubDefinition`-Wert explizit durchreichen. ClubStats-Browsing darf den globalen `ActiveClub`-Kontext nicht wechseln.
- Die Bewertungsübersicht nutzt aktuell Poll-Domain-Typen und -UseCases. Diese Querabhängigkeit nicht ausweiten; gemeinsame Bewertungsmodelle und -regeln bei der nächsten passenden Migration in einen gemeinsamen Domain-Bereich verschieben.
- Favoriten, Verlauf und Benachrichtigungsabos bleiben über die Domain-Verträge entkoppelt von ihrer Preferences-/Firestore-Speicherung. Persistierte Modelle müssen bei Änderungen rückwärtskompatibel bleiben.
- Neue Screens und ViewModels in `application/AppNavigation.kt` bzw. `di/KoinModules.kt` registrieren, wenn sie Navigation oder DI benötigen.
- Tests liegen unter `shared/src/commonTest/kotlin/com/example/ofcapp/feature/clubstats/`; `./gradlew :shared:check` prüft auch die Layer-Grenzen.
