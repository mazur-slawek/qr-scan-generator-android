# Git Flow w QREZZY

`develop` pozwala kontynuować migrację KMP podczas stabilizacji wydania Androida. Gałąź wydania zakładamy, gdy mamy konkretną wersję do przygotowania. Funkcje i poprawki integrujemy małymi PR-ami.

## Gałęzie

| Gałąź | Punkt startowy | Dokąd trafiają zmiany |
| --- | --- | --- |
| `main` | Gałąź długotrwała | Zatwierdzony kod wydań. Opublikowaną wersję ustalamy według tagu odpowiadającego wersji w sklepie. |
| `develop` | Przy wdrożeniu workflow z `main` | Integracja zmian do następnego wydania. |
| `feature/*`, `fix/*`, `refactor/*`, `chore/*` | `develop` | Pull request do `develop`. Dotyczy też gałęzi roboczych z prefiksem `codex/`. |
| `release/X.Y.Z` | `develop` | Pull request do `main`, potem synchronizacja wydania do `develop`. Na gałęzi wydania robimy stabilizację, zmianę wersji i poprawki związane z wydaniem. |
| `hotfix/X.Y.Z` | `main` po porównaniu z tagiem produkcyjnym | Pull request do `main`, potem przeniesienie poprawki do `develop` i trwającego wydania, jeśli jest otwarte. |

## Wydanie

1. Utwórz `release/X.Y.Z` z przetestowanego commita `develop`. W `app/build.gradle.kts` ustaw `versionName` na `X.Y.Z` i wybierz `versionCode` większy niż dotychczasowe wartości użyte w Google Play. Sprawdź również aktywne ścieżki testowe.
2. Otwórz PR z gałęzi wydania do `main`. Po przejściu Android CI i sprawdzeniu zakresu wydania użyj merge commita. Jeżeli `main` zmienił się w czasie stabilizacji, zaktualizuj gałąź wydania o `main`, uzgodnij numerację wersji i ponów weryfikację.
3. Powiąż kandydata do wydania z dokładnym SHA wynikowego commita na `main`. Zbuduj z niego podpisany AAB i zweryfikuj go na ścieżce testowej Google Play. Sprawdź instalację oraz aktualizację z wersji produkcyjnej, w tym zachowanie historii QR i ustawień. Po akceptacji oznacz ten sam commit tagiem `vX.Y.Z` i promuj przetestowany artefakt do produkcji.
4. Zsynchronizuj wydanie z `develop` według procedury poniżej. Po zamknięciu wydania i synchronizacji można usunąć gałąź `release/X.Y.Z`. Jeśli wydanie wymaga kolejnej poprawki po oznaczeniu tagiem, przygotuj kolejny build z nowym `versionCode` i osobnym tagiem dla nowego wydania.

## Hotfix

1. Potwierdź wersję aktywną w Google Play i jej tag. Porównaj tag z `main`. Jeśli `main` zawiera zmiany poza zakresem pilnej poprawki, utwórz `hotfix/X.Y.Z` z tagu wersji produkcyjnej. Opublikuj gałąź, poczekaj na udany przebieg CI i zweryfikuj podpisany AAB z dokładnego SHA tak jak przy zwykłym wydaniu. Oznacz przetestowany commit tagiem, a samą poprawkę przenieś później przez PR do `main`, `develop` i ewentualnej aktywnej gałęzi wydania.
2. Gdy stan `main` jest odpowiednią bazą dla poprawki, utwórz `hotfix/X.Y.Z` z `main`. Przeprowadź PR do `main` i weryfikację podpisanego AAB tak jak przy zwykłym wydaniu.
3. Przenieś poprawkę do `develop`. Jeśli istnieje aktywna `release/*`, przenieś ją również do tej gałęzi przed jej publikacją. Przy rozwiązywaniu konfliktów zachowaj docelowy `versionName` i zweryfikuj, czy jego `versionCode` nadal jest większy niż kody użyte w Google Play.

W chwili audytu lokalne `main` zawiera commity po tagu `v2.0.1`. Przed pierwszym hotfixem potwierdź w Google Play, która wersja rzeczywiście jest na produkcji.

## Synchronizacja po wydaniu

Dla docelowej gałęzi (`develop` lub aktywnej `release/*`) utwórz krótką gałąź roboczą z jej aktualnego stanu. Scal do niej dokładny otagowany commit wydania, rozwiąż konflikty i otwórz PR do gałęzi docelowej. Użyj merge commita, aby zachować pochodzenie zmian. Gdy poprawka była wydana z osobnej gałęzi opartej na tagu produkcyjnym, przenieś commit poprawki bez zmian numeracji tej osobnej wersji. Obie ścieżki przechodzą CI na gałęzi docelowej.

## CI i ochrona gałęzi

W repozytorium działają dwa workflow GitHub Actions:

1. **Android CI** (`.github/workflows/android-ci.yml`) — uruchamiany na PR-ach do `main`, `develop` i `release/*` oraz po pushu na `main`, `develop` i `hotfix/*`:
   - `Build and test` (`ubuntu-latest`): uruchamia Detekt, weryfikację schematu Room dla Androida (`:shared:verifyAndroidRoomSchemas`), testy jednostkowe (`:shared:testAndroidHostTest`, `:app:testDebugUnitTest`, `:composeApp:testAndroidHostTest`) i budowę debug APK (`:app:assembleDebug`).
   - `Android instrumentation tests` (`ubuntu-latest` z emulatorem Androida API 35): uruchamia testy instrumentacyjne `QrezzyDatabaseAndroidUpgradeTest` oraz `AndroidAppGraphSmokeTest`.
   - Zmiany ograniczone do katalogu `docs/` i plików Markdown pomijają zadanie instrumentacyjne. Zadanie `Build and test` uruchamia się także dla tych zmian.
   - Oba joby korzystają z commita BrutalKit przypiętego w workflow oraz z sekretów `BRUTALKIT_DEPLOY_KEY` i `GOOGLE_SERVICES_JSON`.
2. **iOS KMP CI** (`.github/workflows/ios-kmp-ci.yml`) — uruchamiany na Apple Silicon (`macos-15`) na PR-ach migracyjnych do `main`, `develop` i `release/*` dotykających `shared/**`, `shared-test/**`, `gradle/**`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` lub pliku workflow, a także ręcznie przez `workflow_dispatch`:
   - `iOS KMP verification`: uruchamia weryfikację spójności schematów Room między Androidem i iOS (`:shared:verifyRoomSchemas`), kompilację targetu urządzeniowego (`:shared:compileKotlinIosArm64`) oraz testy na symulatorze (`:shared:iosSimulatorArm64Test`).
   - Korzysta z tego samego commita BrutalKit co Android CI oraz z sekretu `BRUTALKIT_DEPLOY_KEY`. Sekret `GOOGLE_SERVICES_JSON` jest potrzebny w Android CI.

Podpisany AAB i test aktualizacji z wersji produkcyjnej pozostają osobnym krokiem wydania. Ponieważ workflow korzystają z sekretów repozytorium (`BRUTALKIT_DEPLOY_KEY`, `GOOGLE_SERVICES_JSON`), PR z forka wymaga osobnego sprawdzenia przed przyjęciem wkładu zewnętrznego.

Nowy przebieg każdego workflow dla PR anuluje jego starszy przebieg dla tego samego PR-a. Przebiegi uruchomione po pushu na gałąź lub ręcznie mają osobne grupy.

Na `main`, `develop` i `release/*` utrzymuj wymagany PR, udany check `Build and test` (oraz opcjonalnie `Android instrumentation tests` po potwierdzeniu stabilności emulatora w GitHub Actions) i blokadę force push. Włącz merge commity, które zachowują historię wydań i synchronizacji. Codzienne PR-y trafiają do `develop`, a PR do `main` służy do wydania, hotfixu lub przeniesienia już opublikowanej poprawki z osobnej gałęzi utrzymaniowej.

## Źródła

[Oryginalny opis Git Flow](https://nvie.com/posts/a-successful-git-branching-model/), [ochrona gałęzi w GitHubie](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/about-protected-branches), [wersjonowanie aplikacji Android](https://developer.android.com/studio/publish/versioning).
