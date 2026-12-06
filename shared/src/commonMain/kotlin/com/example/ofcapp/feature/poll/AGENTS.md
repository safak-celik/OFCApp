# Poll und POTD

- Dieses Feature liegt als Kotlin-Paket in `:shared`, nicht als eigenes Gradle-Modul.
- Poll-/POTD-Modelle, Repository-Verträge, UseCases und fachliche Policies gehören nach `domain`; Firestore-Zugriffe gehören in `data`.
- Firebase-Implementierungen nach Technologie benennen, z. B. `FirestorePollRepository` und `FirestorePotdRepository`. Presentation greift nur über Domain-Verträge oder UseCases darauf zu.
- Teilnehmer-, Stimm- und Host-Regeln gehören in Domain-UseCases oder Policies. Host-Aktionen müssen zusätzlich mit den Firestore Rules konsistent bleiben; die Rules sind die serverseitige Autorisierung.
- Firestore-Daten bleiben club-namespaced unter `clubs/{clubId}/...`. Vor Änderungen an Collections oder Rules Legacy-Unterstützung in `MIGRATION_GUIDE.md` und `MIGRATION_QUICKSTART.md` prüfen.
- Neue Screens und ViewModels in `application/AppNavigation.kt` bzw. `di/KoinModules.kt` registrieren, wenn sie Navigation oder DI benötigen.
- Tests liegen unter `shared/src/commonTest/kotlin/com/example/ofcapp/feature/poll/`; `./gradlew :shared:check` prüft auch die Layer-Grenzen.
