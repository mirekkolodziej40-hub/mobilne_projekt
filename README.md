This is a Kotlin Multiplatform project targeting Android and iOS.

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose Multiplatform, you need this entry point for your iOS app.
* [/shared](./shared/src) contains code shared across Compose Multiplatform applications (`commonMain`, `androidMain`, `iosMain`).

## Aplikacja w skrócie (stan po Etapie 7)

System alertów bezpieczeństwa dla kampusu Politechniki Lubelskiej (Android + iOS, Kotlin Multiplatform, Compose Multiplatform). Pięć zakładek na dolnym pasku:

| Zakładka | Do czego służy |
|---|---|
| **Alerty** | aktualne alerty (ntfy.sh): najpierw te, które dotyczą moich budynków, pasek stanu z godziną ostatniego sprawdzenia, tryb offline |
| **Budynki** | 15 budynków i terenów PL, wyszukiwarka, filtry, „moje budynki” (gwiazdka), alerty danego budynku |
| **Zgłoś** | anonimowe zgłoszenie incydentu (rodzaj, miejsce, liczba osób, opis, pilne) |
| **Pomoc** | telefon do Straży Akademickiej i 112 jednym dotknięciem, instrukcje „co robić” (bez internetu), na dole ostatnie trzęsienia ziemi z USGS (drugie API) |
| **Profil** | dane lokalne, powiadomienia, tryb ciemny, prywatność („Usuń moje dane”) |

Opisy etapów poniżej pokazują, jak aplikacja powstawała. Zrzuty ekranu są z aktualnej wersji; tam, gdzie od tamtej pory coś się zmieniło, jest dopisek **„Stan po Etapie 7”**. Szczegóły przebudowy – sekcja [Etap 7](#etap-7---doskonalenie-przebudowa-pod-realne-użycie).

---

## Etap 1 - Interfejs użytkownika i nawigacja

W ramach pierwszego etapu projektu zaimplementowano podstawę aplikacji mobilnej:
1. **Start projektu i temat**: Uruchomienie projektu Kotlin Multiplatform z Compose Multiplatform, opierającego się na systemie zarządzania bezpieczeństwem i ewakuacją.
2. **Motyw i biblioteka komponentów**: Wykorzystanie nowoczesnego systemu stylów Material 3 (`MaterialTheme`).
3. **Pięć ekranów**: Stworzenie dedykowanych widoków: Start, Szukaj, Powiadomienia, Ulubione oraz Profil.
4. **Dolna nawigacja**: Implementacja paska nawigacji (`NavigationBar` i `NavigationBarItem`) do przełączania między ekranami.
5. **Układ responsywny**: Wykorzystanie `BoxWithConstraints` w celu dynamicznej zmiany nawigacji na boczny pasek (`NavigationRail`) na szerszych ekranach (tablety, komputery / macOS).

### Uzupełnienie etapu 1 – szkice, formularz, statystyki i ustawienia

6. **Szkice ekranów i dolnego paska nawigacji** (katalog [`docs/`](./docs)): szkic wszystkich pięciu ekranów (Start, Szukaj, Powiadomienia, Ulubione, Profil) z zaznaczonym paskiem tytułu, głównymi elementami i dolnym paskiem nawigacji (`NavigationBar`). Na szkicu ekranu Szukaj zaznaczono pole wyszukiwania i filtry (`FilterChip`). Dodano także szkic tabletu: boczny `NavigationRail` oraz lista i panel szczegółów obok siebie.

   ![Szkice ekranów](docs/szkice-ekranow.svg)

   *Rys. 1. Szkice pięciu ekranów, dolnego paska nawigacji i widoku tabletu (lista + szczegóły).*

7. **Formularz z walidacją** (ekran Profil, `EkranProfil` w `Ekrany.kt`):
   - pola tekstowe: *Imię i nazwisko \** oraz *E-mail kontaktowy \** (klawiatura e-mail),
   - pole liczbowe: *Liczba osób w grupie* (klawiatura numeryczna),
   - lista rozwijana (`DropdownMenu`): *Typ zgłoszenia* (pożarowe, chemiczne, awaria zasilania, inne),
   - przełącznik (`Switch`): *Pilne wezwanie pomocy*,
   - pola wymagane oznaczone gwiazdką; po próbie zapisu z pustym polem pod nim pojawia się komunikat „Pole wymagane!” (`isError` + tekst błędu w kolorze `error`), a błąd znika po rozpoczęciu poprawiania pola,
   - po poprawnym zapisie wyświetlany jest komunikat „Zgłoszenie wysłane pomyślnie!”,
   - treść ekranu jest przewijalna (`verticalScroll`), dzięki czemu pola nie giną pod klawiaturą,
   - stan formularza jest zachowywany przez `rememberSaveable`.

8. **Ekran statystyk i ekran ustawień**:
   - **Statystyki** (zakładka *Ulubione*, `EkranUlubione`): trzy wartości wyliczane z listy `przykladoweElementy` (`Model.kt`): liczba wszystkich elementów, liczba w poszczególnych kategoriach (budynki, punkty zbiórki, schrony) wyświetlane na kartach oraz pasek postępu (`LinearProgressIndicator`) z odsetkiem elementów o statusie „Gotowy”.
   - **Ustawienia** (zakładka *Powiadomienia*, `EkranPowiadomienia`): trzy przełączniki (`Switch`): *Powiadomienia alarmowe*, *Tryb ciemny*, *Praca offline*; ich stan jest zachowywany przy obrocie ekranu.

**Stan po Etapie 7:**
- Pięć ekranów to teraz **Alerty, Budynki, Zgłoś, Pomoc, Profil** (`Screen` w `Model.kt`). Dolny pasek i `NavigationRail` na szerokim ekranie zostały bez zmian.
- Wyszukiwarka z filtrami `FilterChip` jest w zakładce **Budynki** (Wszystkie / Wydziały / Akademiki / Inne / Moje).
- Formularz z walidacją jest w zakładce **Zgłoś**. Pola: rodzaj zagrożenia i miejsce (listy rozwijane), liczba osób (klawiatura numeryczna, 1–999), opis (licznik 200 znaków), przełącznik „Pilne”. Błędy pokazują się pod polami. Imię i e-mail zostały przeniesione do Profilu i nie są wysyłane.
- Statystyki (ostatnie 12 h / dotyczą Ciebie / pilne) są liczone z prawdziwych alertów na górze zakładki **Alerty**. Przykładowe dane `przykladoweElementy` usunięto.
- Ustawienia (powiadomienia, tryb ciemny) są w **Profilu**. Przełącznik „Praca offline” usunięto, bo aplikacja zawsze działa offline-first.

---

## Etap 2 - Cykl życia aplikacji i zachowanie stanu

W ramach drugiego etapu projektu (zgodnie z wymaganiami Laboratorium 3) zaimplementowano:
1. **Obserwację zdarzeń cyklu życia (`LifecycleEventEffect`)**:
   - W kodzie wspólnym (`commonMain`) dodano komponent `ObserwatorCyklu`, który monitoruje zdarzenia `ON_START`, `ON_RESUME`, `ON_PAUSE` oraz `ON_STOP` niezależnie na platformie Android oraz iOS za pomocą biblioteki `lifecycle-runtime-compose`.
2. **Zachowanie stanu ekranów (`rememberSaveable`)**:
   - Zachowywanie wybranej zakładki dolnej/bocznej nawigacji (`selectedRoute`).
   - Zachowywanie wpisanej frazy w wyszukiwarce (`searchQuery`).
   - Zachowywanie danych formularza profilu (`profileName`, `profileEmail`).
   - Zachowywanie stanu przełącznika powiadomień (`notificationsEnabled`).
   - Stan ten nie ulega utracie podczas obrotu urządzenia (zmiana konfiguracji) ani przy wstrzymaniu aplikacji.

### Uzupełnienie etapu 2 – logi cyklu życia, `ObserwatorCyklu`, zabicie procesu

3. **Logi w `MainActivity`** (przykład 3.1): w każdej metodzie cyklu życia (`onCreate`, `onStart`, `onResume`, `onPause`, `onStop`, `onRestart`, `onDestroy`) dodano wpis `Log.d("CYKL", ...)`; `onCreate` loguje, czy odtworzono zapisany stan, a `onDestroy` – wartości `isFinishing` i `isChangingConfigurations`. Filtr w Logcat: `tag:CYKL`.

   | Test | Zaobserwowana kolejność wpisów | Wnioski |
   |---|---|---|
   | Uruchomienie aplikacji | `onCreate` (stan zapisany: false) → `onStart` → `onResume` | Aktywność przechodzi do stanu widocznego i aktywnego (interaktywnego). |
   | Przycisk Home i powrót z ikony | `onPause` → `onStop`; po powrocie `onRestart` → `onStart` → `onResume` | Aktywność jest tylko zatrzymana, a nie zniszczona – bez `onCreate`, stan w pamięci pozostaje. |
   | Przycisk Wstecz (zamknięcie) | `onPause` → `onStop` → `onDestroy` (isFinishing=true) | Zamknięcie przez użytkownika niszczy aktywność. |
   | Obrót ekranu | `onPause` → `onStop` → `onDestroy` (isChangingConfigurations=true) → `onCreate` (stan zapisany: true) → `onStart` → `onResume` | Zmiana konfiguracji odtwarza aktywność; stan trzeba zachować (`rememberSaveable`). |
   | (a) Lista ostatnich aplikacji (Overview) i powrót | `onPause` → `onStop`; po powrocie `onRestart` → `onStart` → `onResume` | Aplikacja przestaje być widoczna, ale proces i aktywność nadal żyją. |
   | (b) Symulowane połączenie / powiadomienie (Extended controls → Phone) | Połączenie na pełnym ekranie: `onPause` → `onStop`; po zakończeniu `onRestart` → `onStart` → `onResume`. Zwykłe powiadomienie typu heads-up: bez wpisów | Pełnoekranowy ekran połączenia zasłania aplikację i zatrzymuje ją; powiadomienie, które jej nie zasłania, nie zmienia stanu cyklu życia. |
   | (c) Włączenie/wyłączenie trybu ciemnego w systemie | `onPause` → `onStop` → `onDestroy` (isChangingConfigurations=true) → `onCreate` (stan zapisany: true) → `onStart` → `onResume` | Zmiana motywu systemu to zmiana konfiguracji (`uiMode`) – aktywność jest odtwarzana jak przy obrocie. |

   ![Logcat – obrót ekranu](docs/logcat-obrot.png)

   *Rys. Logcat (filtr `tag:CYKL`) dla testu obrotu ekranu na emulatorze Medium_Phone_API_37.0: po `onDestroy` z `isChangingConfigurations=true` aktywność jest tworzona ponownie z zapisanym stanem (`stan zapisany: true`). Obraz wygenerowano z wyjścia `adb logcat -s CYKL`.*

4. **`ObserwatorCyklu`** (przykład 3.2, plik `Komponenty.kt`): funkcja `@Composable ObserwatorCyklu(nazwa)` loguje (`println("CYKL [nazwa]: ...")`) dodanie i usunięcie kompozycji (`DisposableEffect`) oraz zdarzenia `ON_START`, `ON_RESUME`, `ON_PAUSE`, `ON_STOP` (`LifecycleEventEffect`). Użyto jej z różnymi nazwami w ekranach: `Ekran_Start`, `Ekran_Szukaj`, `Ekran_Powiadomienia`, `Ekran_Ulubione`, `Ekran_Profil` oraz w korzeniu aplikacji (`AppRoot`).

   **Wnioski z obserwacji:**
   1. Przejście między zakładkami usuwa kompozycję dotychczasowego ekranu („kompozycja usunięta”) i dodaje kompozycję nowego („kompozycja dodana”) – w danej chwili istnieje tylko wybrany ekran; zdarzenia cyklu życia przy tym nie występują.
   2. Obrót ekranu odtwarza aktywność, więc usuwane i dodawane są kompozycje wszystkich ekranów łącznie z `AppRoot`, a zdarzenia `ON_PAUSE`/`ON_STOP` i potem `ON_START`/`ON_RESUME` pojawiają się dla każdego obserwatora.

   **Dlaczego `ON_START` i `ON_STOP` są wspólne dla wszystkich ekranów, a „kompozycja dodana” nie?** Zdarzenia `ON_START`/`ON_STOP` pochodzą z cyklu życia aktywności (`LifecycleOwner`), który jest jeden dla całej aplikacji – wszystkie obserwatory nasłuchują tego samego źródła, więc dostają zdarzenie jednocześnie. Dodanie i usunięcie kompozycji zależy natomiast od drzewa interfejsu: każdy ekran wchodzi do kompozycji i z niej wychodzi niezależnie, gdy `when` wybierze inną zakładkę.

5. **Test zabicia procesu** – metoda „Don't keep activities” (Opcje programisty) oraz `adb shell am kill pl.uczelnia.projekt` po wyjściu z aplikacji przyciskiem Home. Stan zachowują wartości w `rememberSaveable`, zapisywane do `Bundle`:

   | Ekran | Stan wprowadzony przed testem | Stan po powrocie | Uwagi |
   |---|---|---|---|
   | Start | brak pól do wprowadzania; wybrana zakładka Start | Zakładka Start wybrana, treść bez zmian | Wybór zakładki (`selectedRoute`) jest w `rememberSaveable`. |
   | Szukaj | fraza w polu wyszukiwania, wybrany filtr (np. Budynki) | Fraza i filtr zachowane | `searchQuery` i `filterCategory` w `rememberSaveable`. |
   | Powiadomienia | zmienione przełączniki ustawień | Stan trzech przełączników zachowany | Wartości `settingNotifications`, `settingDarkMode`, `settingOfflineMode`. |
   | Ulubione | brak pól do wprowadzania; wybrana zakładka Ulubione | Zakładka wybrana, statystyki widoczne | Ekran nie przechowuje własnego stanu. |
   | Profil | wypełnione pola formularza, przełącznik „Pilne” | Pola, przełącznik i komunikat o wysłaniu zachowane | `formName`, `formEmail`, `formCount`, `formIsUrgent`, `formSubmitted`, `formError`. |

   **Stan po Etapie 7:** w `rememberSaveable` w `App()` są teraz:
   - wybrana zakładka,
   - fraza i filtr w zakładce Budynki,
   - pola formularza Zgłoś (`kategoria`, `kodBudynku`, `liczbaOsob`, `pilne`, `opis`, `pokazBledy`),
   - kopia robocza pól Profilu. Nie ginie przy obrocie ani przy zmianie zakładki, dopóki nie zostanie zapisana w DataStore.

   `ObserwatorCyklu` ma w ekranach nazwy `Ekran_Alerty`, `Ekran_Budynki`, `Ekran_Zglos`, `Ekran_Pomoc` i `Ekran_Profil`.

---

## Etap 3 - Architektura warstwowa, nawigacja i CRUD

> Uwaga: warstwa ViewModel / repozytorium / ekrany CRUD (`viewmodel/`, `data/`, `ui/IncydentScreens.kt`) jest w repozytorium, ale aktualny `App()` używa pięciu ekranów z `Ekrany.kt` i nie jest z nią połączony. Od Etapu 4 `App()` korzysta z `AlertyViewModel` (→ `AlertyApi` → Ktor), a od Etapu 7 również z Room i DataStore przez ten sam ViewModel. Diagram poniżej pokazuje stan po Etapie 7.

1. **Podział na warstwy** (`shared/src/commonMain/.../projekt`):
   - **UI** – `App.kt`, `ui/IncydentScreens.kt` (lista, formularz; Compose, bez logiki biznesowej),
   - **ViewModel** – `viewmodel/IncydentViewModel.kt` (logika prezentacji, walidacja, stan jako `StateFlow`),
   - **Repozytorium / dane** – `data/IncydentRepository.kt` (interfejs + `InMemoryIncydentRepository`), model `data/Incydent.kt`.
2. **Nawigacja**: dolny pasek / boczny `NavigationRail` między 5 zakładkami oraz ekran formularza (dodawanie/edycja) ze strzałką wstecz w nagłówku; stan nawigacji zachowywany przy obrocie.
3. **CRUD** na liście zgłoszeń (zakładka Start): dodawanie (przycisk ＋), edycja, usuwanie z potwierdzeniem, oznaczanie jako ulubione (lista w zakładce Ulubione), wyszukiwanie w zakładce Szukaj.

4. **Diagram warstw aplikacji** (katalog [`docs/`](./docs), zaktualizowany w Etapie 7). Pokazuje nazwy klas w każdej warstwie:
   - **UI:** `App`, ekrany z `Ekrany.kt`, `KartaAlertu`, funkcje `expect`/`actual`,
   - **stan:** `AlertyViewModel`, `StanEkranu`, model kampusu i kategorii,
   - **dane:** Ktor/ntfy, Room, DataStore, powiadomienia.

   Strzałki pokazują kierunek przepływu. Stan płynie w dół (ViewModel → `App()` → ekrany jako parametry), a zdarzenia użytkownika wracają w górę przez callbacki.

   ![Diagram warstw](docs/diagram-warstw.svg)

   *Rys. 2. Diagram warstw aplikacji po Etapie 7. Stan przepływa z ViewModelu przez `App()` do ekranów, zdarzenia (kliknięcia, zmiany pól) wracają w górę, a dane pochodzą z ntfy.sh, Room i DataStore.*

---

## Zmiany poza etapami - warstwa wizualna (bez zmian w działaniu)

1. **Własny motyw** (`ui/theme/Theme.kt`): stonowany granat z pomarańczowym akcentem, wersja jasna i ciemna, własne zaokrąglenia (`Shapes`) i typografia (`Typography`).
2. **Przełącznik trybu ciemnego** w ustawieniach (zakładka Powiadomienia) steruje motywem `ProjektTheme`; domyślnie zgodny z ustawieniem systemu, wybór zachowywany przy obrocie ekranu (`rememberSaveable`). Tło motywu obejmuje cały ekran (także w poziomie), a kolor ikon pasków systemowych dopasowuje `PaskiSystemowe`.
3. **Ikony Material zamiast emoji** (zależność `material-icons-core`) w nawigacji, na kartach i w formularzu.
4. **Karta zgłoszenia**: pogrubiony tytuł, plakietka priorytetu (czerwona / żółta / zielona), lokalizacja z ikoną pinezki, opis do 2 linii, akcje (ulubione, edycja, usuwanie) jako ikony.
5. **Nagłówki ekranów** (`TopAppBar`), zakładka „Start” przemianowana na „Zgłoszenia”; formularz z nagłówkiem i strzałką wstecz, przyciski Zapisz/Anuluj na całą szerokość; chipy priorytetu w kolorach plakietek.
6. **Stany puste** (ikona + tekst) oraz ekrany Alerty i Profil ułożone w karty.
7. **Obsługa klawiatury w formularzu** (`imePadding`, przewijana treść, akcje IME Next/Done, chowanie klawiatury po dotknięciu tła), chipy priorytetu w układzie zawijanym (`FlowRow`), w poziomie przycisk „+” obok listy zamiast nad kartami, ciemne warianty plakietek priorytetu, jednoliniowe pola profilu i czytelne podsumowanie przy pustych danych; w wyszukiwarce i na Profilu klawiaturę chowa klawisz Search/Done oraz dotknięcie tła (naprawa błędu na iOS, gdzie klawiatura zasłaniała dolną nawigację).
8. Logika, ViewModel, repozytorium i nawigacja pozostały bez zmian.

**Stan po Etapie 7:**
- Przełącznik trybu ciemnego jest w Profilu (karta „Wygląd”).
- Karta alertu ma nowy układ, opisany w Etapie 7. Treść nie jest już ucinana do 2 linii.
- Dolny pasek ma `consumeWindowInsets`, więc na iOS klawiatura nie zostawia nad sobą pustego pasa.

---

## Etap 4 - integracja z API

W czwartym etapie (Laboratorium 5) aplikacja pobiera i wysyła dane przez sieć. Warstwa sieci leży w `shared/src/commonMain/.../projekt/network/`, więc działa tak samo na Androidzie (silnik OkHttp) i iOS (silnik Darwin). Przepływ danych: **UI (ekrany, bezstanowe) ← `StateFlow` ← ViewModel ← interfejs API ← implementacja Ktor ← `HttpClient`**.

### 5.1 Punkt wyjścia

Stan po Etapie 3 oznaczono w repozytorium tagiem `etap-3` (`git checkout etap-3` przywraca wersję sprzed integracji z API).

### 5.2 Wybrane API

| | **ntfy.sh** (alerty ewakuacyjne – odczyt i zapis) | **USGS Earthquake API** (trzęsienia ziemi – odczyt) |
|---|---|---|
| Adres bazowy | `https://ntfy.sh` | `https://earthquake.usgs.gov` |
| Uwierzytelnienie | brak (publiczne tematy; opcjonalnie konto/token na własnym serwerze) | brak |
| Limity | publiczna instancja: ok. 250 wiadomości dziennie na adres IP, seria ok. 60 żądań, potem limitowanie; wiadomości przechowywane ok. 12 h | brak sztywnego limitu, zalecane rozsądne użycie; maks. 20 000 zdarzeń w jednym zapytaniu |
| Licencja | oprogramowanie open source (Apache 2.0 / GPLv2) | dane w domenie publicznej (agencja rządu USA) |
| Endpointy | `GET /{temat}/json?poll=1&since=12h` – lista wiadomości (NDJSON)<br>`POST /` – publikacja wiadomości w formacie JSON | `GET /fdsnws/event/1/query?format=geojson&minmagnitude=4.5&orderby=time&limit=20` |

Temat alertów to stała `KtorAlertyApi.TEMAT_ALERTOW = "ewakuacja-pollub-alerty"` – nie jest sekretem, ale każdy, kto zna nazwę, może go czytać i do niego pisać.

**Przykład odpowiedzi ntfy** (odpowiedź to NDJSON – jeden obiekt JSON w każdej linii; pierwsza linia to rzeczywista odpowiedź `curl` z publicznego tematu testowego, druga – przykład wiadomości publikowanej przez aplikację; pola `title`, `priority`, `tags` są opcjonalne):

```json
{"id":"dcSeQWCqF0Pk","time":1796002239,"expires":1796045439,"event":"message","topic":"mytopic","message":"triggered"}
{"id":"m1","time":1796000100,"expires":1796043300,"event":"message","topic":"ewakuacja-pollub-alerty","title":"Zagrożenie pożarowe","message":"Zgłaszający: Jan Kowalski\nLiczba osób w grupie: 4\nPILNE wezwanie pomocy","priority":5,"tags":["rotating_light","zgloszenie"]}
```

**Przykład odpowiedzi USGS** (skrócony, `curl` z 30.11.2026):

```json
{
  "type": "FeatureCollection",
  "metadata": { "title": "USGS Earthquakes", "status": 200, "api": "2.8.4", "limit": 2 },
  "features": [
    {
      "type": "Feature",
      "properties": {
        "mag": 5.3, "place": "northern Mid-Atlantic Ridge", "time": 1796034839363,
        "url": "https://earthquake.usgs.gov/earthquakes/eventpage/us6000uehk",
        "alert": null, "tsunami": 0, "status": "reviewed", "type": "earthquake",
        "title": "M 5.3 - northern Mid-Atlantic Ridge"
      },
      "geometry": { "type": "Point", "coordinates": [-46.3452, 23.8036, 10] },
      "id": "us6000uehk"
    }
  ]
}
```

**Uzasadnienie wyboru:** ntfy.sh pozwala bez klucza i rejestracji zarówno odczytywać, jak i publikować komunikaty, więc pasuje do rozsyłania alertów ewakuacyjnych i do wysyłania zgłoszeń z formularza (zapis przez API). USGS dostarcza wiarygodne, aktualne dane o zagrożeniach sejsmicznych w prostym formacie GeoJSON i w domenie publicznej, co uzupełnia temat bezpieczeństwa o zagrożenia naturalne. Oba API są darmowe, działają przez HTTPS i nie wymagają przechowywania sekretów w aplikacji mobilnej.

### 5.3 Zależności i konfiguracja klienta HTTP

Wersje w `gradle/libs.versions.toml` (zgodne z Kotlin 2.4.21, AGP 9.1.1, Compose Multiplatform 1.12.2):

| Biblioteka | Wersja | Zestaw źródeł |
|---|---|---|
| `io.ktor:ktor-client-core`, `ktor-client-content-negotiation`, `ktor-serialization-kotlinx-json` | 3.6.2 | `commonMain` |
| `io.ktor:ktor-client-okhttp` | 3.6.2 | `androidMain` |
| `io.ktor:ktor-client-darwin` | 3.6.2 | `iosMain` |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` + wtyczka `org.jetbrains.kotlin.plugin.serialization` | 1.13.0 / 2.4.21 | `commonMain` |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.11.0 | `commonMain` |
| `org.jetbrains.kotlinx:kotlinx-datetime` (formatowanie dat na obu platformach) | 0.7.1 | `commonMain` |
| `kotlinx-coroutines-test`, `io.ktor:ktor-client-mock` | 1.11.0 / 3.6.2 | `commonTest` |

W `androidApp/src/main/AndroidManifest.xml` dodano uprawnienie `android.permission.INTERNET`. Na iOS nie są potrzebne zmiany (oba API używają HTTPS, więc App Transport Security ich nie blokuje).

Klient HTTP jest tworzony w **jednym miejscu** – `network/HttpClientFactory.kt` (`konfigurujKlienta()`, `utworzKlientaHttp()`), a w aplikacji istnieje jedna jego instancja (`network/ZaleznosciSieci.kt`). Konfiguracja:

- `expectSuccess = true` – odpowiedzi 4xx/5xx zamieniają się w wyjątki (`ClientRequestException`, `ServerResponseException`), obsługiwane w jednym miejscu (`opiszBlad`),
- `ContentNegotiation` z `Json { ignoreUnknownKeys = true; explicitNulls = false; isLenient = true; coerceInputValues = true; encodeDefaults = true }` – nowe pola dodane przez dostawcę API nie psują aplikacji, brakujące pola dostają wartości domyślne,
- `UserAgent` (identyfikacja aplikacji – zalecane przez USGS) i `defaultRequest` z nagłówkiem `Accept: application/json`,
- `HttpTimeout`:

| Limit | Wartość | Uzasadnienie |
|---|---|---|
| `connectTimeoutMillis` | 10 s | Nawiązanie połączenia TCP + TLS trwa zwykle poniżej 1 s; 10 s wystarcza także w słabej sieci komórkowej, a przy braku trasy do serwera użytkownik szybko dostaje komunikat. |
| `socketTimeoutMillis` | 15 s | Maksymalna przerwa między pakietami – chroni przed „zawieszonym” połączeniem. |
| `requestTimeoutMillis` | 15 s | Całe żądanie; odpowiedzi są małe (do 20 elementów), więc dłuższe czekanie oznacza problem, a w aplikacji bezpieczeństwa lepiej szybko pokazać błąd z przyciskiem „Spróbuj ponownie” niż nieskończone ładowanie. |

### 5.4 DTO i mapowanie na model aplikacji

- **DTO** (`network/dto/`): `NtfyWiadomoscDto`, `NtfyPublikacjaDto` (`NtfyDto.kt`) oraz `UsgsOdpowiedzDto`, `UsgsZdarzenieDto`, `UsgsWlasciwosciDto`, `UsgsGeometriaDto` (`UsgsDto.kt`). Odwzorowują tylko potrzebne pola; pola opcjonalne są `nullable` albo mają wartości domyślne.
- **Model aplikacji** (`model/`): `Alert(id, tytul, tresc, czas, priorytet: PriorytetAlertu, tagi)`, `NowyAlert` (dane do wysłania), `TrzesienieZiemi(id, miejsce, magnituda, czas, glebokoscKm, poziomAlarmu, ostrzezenieTsunami, adres)`; enum `PriorytetAlertu` (1–5: minimalny, niski, normalny, wysoki, pilny).
- **Mapery** (`network/Mapery.kt`): `NtfyWiadomoscDto.naModel()`, `NowyAlert.naDto(temat)`, `UsgsZdarzenieDto.naModel()`:
  - czas: ntfy podaje sekundy, USGS milisekundy – oba formatowane funkcją `formatujDate()` (`model/FormatDaty.kt`, kotlinx-datetime) do postaci `dd.MM.yyyy HH:mm` w strefie czasowej urządzenia,
  - brak tytułu → „Alert bez tytułu”, brak priorytetu → „normalny”, brak magnitudy → „M ?”, brak miejsca → „Nieznana lokalizacja”,
  - magnituda jako tekst „M 5.3” (zaokrąglenie do 0,1), głębokość z `geometry.coordinates[2]`, poziom alarmu PAGER po polsku (zielony / żółty / pomarańczowy / czerwony / brak oceny).
- UI nie zna DTO – dzięki temu zmiana formatu API wymaga zmiany tylko DTO i maperów.

### 5.5 Interfejsy API i implementacje

Interfejsy `AlertyApi` i `TrzesieniaApi` (`network/AlertyApi.kt`, `network/TrzesieniaApi.kt`) są jedyną zależnością ViewModeli. Implementacje `KtorAlertyApi` i `KtorTrzesieniaApi` przyjmują `HttpClient` w konstruktorze, więc w testach podaje się klienta z `MockEngine`, a w testach ViewModeli – fałszywe implementacje interfejsów.

| Funkcja interfejsu | Metoda i endpoint | Wynik |
|---|---|---|
| `AlertyApi.pobierzAlerty()` | `GET https://ntfy.sh/ewakuacja-pollub-alerty/json?poll=1&since=12h` | `List<Alert>` – tylko zdarzenia `event == "message"`, od najnowszego (NDJSON czytany linia po linii) |
| `AlertyApi.wyslijAlert(alert: NowyAlert)` | `POST https://ntfy.sh/` z treścią JSON `{"topic","title","message","priority","tags"}` | `Alert` zapisany przez serwer |
| `TrzesieniaApi.pobierzTrzesienia()` | `GET https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&minmagnitude=4.5&orderby=time&limit=20` | `List<TrzesienieZiemi>` |

### 5.6 ViewModele i stan ekranu

- `viewmodel/StanEkranu.kt` – `sealed interface StanEkranu<T>`: `Ladowanie`, `Dane(elementy, odswiezanie)`, `Blad(komunikat)`, `Pusto`.
- `viewmodel/ViewModelListy.kt` – wspólna klasa bazowa: `stan: StateFlow<StanEkranu<T>>`, `odswiez()` / `ponow()`. Poprzednie żądanie jest anulowane przy nowym odświeżeniu; `CancellationException` jest przekazywany dalej (`throw e`), a pozostałe wyjątki zamieniane na `StanEkranu.Blad(opiszBlad(e))`. Przy odświeżaniu lista zostaje widoczna (`odswiezanie = true`, wskaźnik w nagłówku sekcji).
- `TrzesieniaViewModel(api: TrzesieniaApi)` – ekran Start.
- `AlertyViewModel(api: AlertyApi)` – zakładka Alerty i wysyłka z Profilu: dodatkowo `wysylanie: StateFlow<Boolean>` oraz `komunikat: StateFlow<KomunikatWysylki?>` (`Sukces` / `Blad`), czyszczony metodą `wyczyscKomunikat()` po edycji pól formularza. Flaga `wysylanie` jest ustawiana od razu po kliknięciu, więc podwójne kliknięcie nie wysyła dwóch alertów.
- Oba ViewModele tworzy `App()` przez `viewModel { ... }` (lifecycle-viewmodel-compose), a stan zbiera `collectAsStateWithLifecycle()`. Ekrany są bezstanowe – dostają stan i callbacki jako parametry (jak w poprzednich etapach).

### 5.7 Ekrany z czterema stanami

| Ekran | Zawartość z API | Stany |
|---|---|---|
| **Start** (`EkranStartowy`) | karta systemu + sekcja „Ostatnie trzęsienia ziemi (USGS)” – karty z magnitudą (kolor wg siły), miejscem, datą, głębokością, poziomem alarmu i oznaczeniem tsunami | ładowanie (`CircularProgressIndicator` + „Pobieranie danych…”), dane, błąd (karta w kolorze `errorContainer` z komunikatem i przyciskiem **„Spróbuj ponownie”**), brak danych (tekst + przycisk **„Odśwież”**) |
| **Alerty** (`EkranPowiadomienia`) | dotychczasowe przełączniki ustawień (zachowane), karta trybu deweloperskiego, sekcja „Alerty ewakuacyjne (ntfy.sh)” – tytuł, treść, data i plakietka priorytetu | jw. |

**Stan po Etapie 7:**
- Cztery stany ma zakładka **Alerty** (`EkranAlerty`): ładowanie, dane, błąd z przyciskami 112 i Straży oraz brak alertów. Nad nimi jest pasek stanu z godziną ostatniego udanego sprawdzenia, a od Etapu 7 również piąty stan: dane z pamięci (offline).
- Trzęsienia ziemi z USGS (drugie API) są teraz na dole zakładki **Pomoc**, w sekcji „Trzęsienia ziemi na świecie (USGS)”. Mają te same cztery stany co wcześniej, przycisk odświeżania i obsługę symulacji błędów. `TrzesieniaViewModel` tworzy `App()`, tak jak w Etapie 4.

![Trzęsienia ziemi z USGS w zakładce Pomoc](docs/etap4-trzesienia.png)

*Rys. 4a. Sekcja „Trzęsienia ziemi na świecie (USGS)” w zakładce Pomoc – stan danych. [Stan błędu (404)](docs/etap4-trzesienia-blad.png).*
- Zrzuty poniżej pochodzą z aktualnej wersji.

W nagłówku każdej sekcji jest przycisk odświeżania (ikona), zastępowany wskaźnikiem postępu w trakcie pobierania. Wspólny bezstanowy komponent: `SekcjaDanychZSieci` (`ui/EkranySieci.kt`). Podglądy `@Preview` każdego stanu obu ekranów: `ui/PodgladyEkranow.kt` (`PodgladStartLadowanie/Dane/Blad/Pusto`, `PodgladAlertyLadowanie/Dane/Blad/Pusto`). Od Etapu 7: `PodgladAlertyLadowanie/Dane/DaneCiemny/Offline/Blad/Pusto` oraz `PodgladPomoc` i `PodgladPomocTrzesieniaBlad` (sekcja USGS).

![Stan ładowania](docs/etap4-ladowanie.png)

*Rys. 3. Stan ładowania zakładki Alerty (symulacja „Wolna sieć”, zrzut z emulatora).*

![Stan błędu](docs/etap4-blad.png)

*Rys. 4. Stan błędu (symulacja 404) z komunikatem, przyciskiem „Spróbuj ponownie” i telefonami alarmowymi (zrzut z emulatora).*

### 5.8 Obsługa błędów

Funkcja `opiszBlad(Throwable): String` (`network/OpisBledu.kt`) zamienia wyjątek na komunikat po polsku:

| Wyjątek | Komunikat |
|---|---|
| `HttpRequestTimeoutException`, `ConnectTimeoutException`, `SocketTimeoutException` | „Przekroczono czas oczekiwania na odpowiedź serwera…” |
| `ClientRequestException` 404 | „Nie znaleziono zasobu (błąd 404)…” |
| `ClientRequestException` 429 | „Zbyt wiele zapytań (błąd 429). Odczekaj chwilę…” |
| `ClientRequestException` inne 4xx (401/403 osobno) | „Błędne zapytanie do serwera (błąd 4xx).” / „Brak dostępu do usługi…” |
| `ServerResponseException` (5xx) | „Serwer jest chwilowo niedostępny (błąd 5xx)…” |
| `SerializationException`, `ContentConvertException`, `NoTransformationFoundException` (np. odpowiedź 200 z HTML zamiast JSON) | „Otrzymano dane w nieoczekiwanym formacie…” |
| `kotlinx.io.IOException` (np. `UnknownHostException`, brak sieci) i błędy połączenia platformy | „Brak połączenia z internetem lub serwer jest nieosiągalny…” |
| inne | „Wystąpił nieoczekiwany błąd: …” |

**Tryb deweloperski – symulacja błędów.** W zakładce **Alerty** pod przełącznikami jest karta „Tryb deweloperski: symuluj błąd sieci” (widoczna, gdy stała `TRYB_DEWELOPERSKI = true` w `network/SymulacjaBledow.kt`). Wybór opcji od razu odświeża obie listy i dotyczy też wysyłki z Profilu.

**Stan po Etapie 7:** karta jest na dole **Profilu** i jest widoczna tylko w wersji debug (`TrybDeweloperski.wlaczony`: `FLAG_DEBUGGABLE` na Androidzie, `Platform.isDebugBinary` na iOS). Symulacja dotyczy listy alertów i wysyłki z zakładki **Zgłoś**.

| Opcja | Co robi |
|---|---|
| Brak (normalne działanie) | prawdziwe adresy API |
| Błędny endpoint (404) | `https://ntfy.sh/v1/nieistniejacy/endpoint` (404 dla GET i POST) i `https://earthquake.usgs.gov/nieistniejacy-endpoint` (404). Uwaga: USGS pod `/fdsnws/event/1/<cokolwiek>` zwraca 200 ze stroną HTML, a ntfy dla POST na `/v1/nieistniejacy-endpoint` – 400 („invalid topic”), dlatego wybrano te ścieżki (sprawdzone na emulatorze) |
| Nieistniejący host | `https://nieistniejacy-serwer-ewakuacji.invalid` (domena zarezerwowana, nie rozwiązuje się w DNS) |
| Przekroczenie czasu | prawdziwy adres, ale limit czasu żądania 1 ms → `HttpRequestTimeoutException` |
| Wolna sieć (opóźnienie 5 s) | 5 s opóźnienia przed żądaniem, bez błędu – do obejrzenia stanu ładowania i testu obrotu w trakcie pobierania |

Tryb samolotowy testuje się bez symulacji (włączenie w systemie, potem „Spróbuj ponownie” / odświeżenie).

| Scenariusz | Oczekiwane zachowanie | Zaobserwowane |
|---|---|---|
| Normalne działanie (Brak) | Start (od Etapu 7: Pomoc): lista trzęsień; Alerty: lista alertów lub stan pusty | Start: 20 kart trzęsień z USGS (magnituda, miejsce, data, głębokość, alarm, oznaczenie TSUNAMI). Alerty: przy pustym temacie stan pusty „Brak alertów z ostatnich 12 godzin…” z przyciskiem „Odśwież” ([zrzut](docs/etap4-pusto.png)); po wysyłce – karta alertu |
| Wolna sieć (opóźnienie 5 s) | stan ładowania, potem dane | przez ok. 5 s wskaźnik postępu „Pobieranie danych…” (ikona odświeżania w nagłówku zastąpiona kółkiem postępu), potem lista ([Rys. 3](docs/etap4-ladowanie.png)); przy odświeżaniu istniejącej listy lista zostaje widoczna, a kręci się tylko wskaźnik w nagłówku |
| Tryb samolotowy (brak sieci) | stan błędu: „Brak połączenia z internetem lub serwer jest nieosiągalny…”, przycisk „Spróbuj ponownie”; po wyłączeniu trybu i ponowieniu – lista. **Po Etapie 5/7:** gdy w bazie są zapisane alerty, zamiast błędu widać je z paskiem „Brak połączenia. Pokazuję zapisane alerty z …” (zrzut) | zgodnie z oczekiwaniem (`UnknownHostException` dla `ntfy.sh` w logu) – [zrzut](docs/etap4-tryb-samolotowy.png). Po wyłączeniu trybu samolotowego i „Spróbuj ponownie” lista wraca. Uwaga: nieudane odświeżenie listy, która była już wyświetlona (Start), zastępuje ją kartą błędu – dane nie są cache'owane |
| Błędny endpoint (404) | stan błędu: „Nie znaleziono zasobu (błąd 404)…” | „Nie znaleziono zasobu (błąd 404). Adres usługi mógł się zmienić.” na obu ekranach ([Rys. 4](docs/etap4-blad.png)). „Spróbuj ponownie” wysyła nowe zapytanie (nowy wpis `SIEC [...]` w Logcat) i – przy włączonej symulacji – pokazuje ten sam błąd. W pierwszej wersji ekran Start pokazywał tu surowy komunikat `NoTransformationFoundException` (USGS zwracał 200 z HTML) – poprawione |
| Nieistniejący host | stan błędu: „Brak połączenia z internetem lub serwer jest nieosiągalny…” (błąd DNS to `IOException`) | zgodnie z oczekiwaniem (`UnknownHostException: Unable to resolve host "nieistniejacy-serwer-ewakuacji.invalid"`) – [zrzut](docs/etap4-blad-host.png) |
| Przekroczenie czasu (timeout) | stan błędu: „Przekroczono czas oczekiwania na odpowiedź serwera…” | zgodnie z oczekiwaniem (`HttpRequestTimeoutException … request_timeout=1 ms`) – [zrzut](docs/etap4-blad-timeout.png) |
| Wysyłka z Profilu przy symulacji 404 | komunikat niepowodzenia pod przyciskiem | „Nie wysłano zgłoszenia. Nie znaleziono zasobu (błąd 404). Adres usługi mógł się zmienić.” – [zrzut](docs/etap4-wysylanie-blad.png); alert nie został opublikowany |
| Obrót ekranu w stanie błędu | błąd zostaje, bez nowego zapytania | karta błędu 404 widoczna w poziomie i po powrocie do pionu, brak nowych wpisów `SIEC` w Logcat – [zrzut](docs/etap4-obrot-blad.png) |

### 5.9 Zapis danych przez API

> **Stan po Etapie 7:** zgłoszenie wysyła się z zakładki **Zgłoś**. Jest anonimowe: zawiera kategorię, miejsce, liczbę osób, opcjonalny opis i informację „pilne”, a nie zawiera imienia ani e-maila. Tytuł ma postać „<Kategoria> – <Miejsce>”, a tagi to `kat:<KATEGORIA>` i `bud:<KOD>`. Opis z Etapu 4 poniżej dotyczy pierwszej wersji formularza w Profilu. Zrzuty pokazują nowy formularz.

Formularz w zakładce **Profil** (`EkranProfil`) po walidacji (imię i e-mail wymagane – jak w Etapie 1) wysyła zgłoszenie jako alert (`POST https://ntfy.sh/`):

- tytuł = typ zgłoszenia (np. „Zagrożenie pożarowe”),
- treść = imię i nazwisko, liczba osób w grupie, informacja „PILNE wezwanie pomocy” / „Zgłoszenie zwykłe (niepilne)” (funkcja `alertZeZgloszenia()` w `model/Alert.kt`); **adres e-mail nie jest wysyłany**, bo temat ntfy jest publiczny,
- priorytet 5 (pilny), gdy włączono „Pilne wezwanie pomocy”, w przeciwnym razie 3 (normalny); tagi `rotating_light`/`warning` + `zgloszenie`.

W trakcie wysyłania przycisk jest zablokowany i pokazuje `CircularProgressIndicator` z napisem „Wysyłanie…”. Po sukcesie pod przyciskiem pojawia się komunikat „Zgłoszenie wysłane jako alert „…”” (a flaga `formSubmitted` w `rememberSaveable` zostaje ustawiona jak dotąd), a lista w zakładce Alerty jest automatycznie odświeżana i zawiera nowy alert. Przy błędzie wyświetlany jest komunikat „Nie wysłano zgłoszenia. …” z opisem z `opiszBlad`; znika po poprawieniu pól.

**Sprawdzone na emulatorze** (dane testowe: „Test Testowy”, `test@example.com`, symulacja „Wolna sieć”): przez ok. 5 s przycisk był nieaktywny (`enabled=false` w `uiautomator dump`) z napisem „Wysyłanie…”; drugie dotknięcie w trakcie nie wysłało drugiego alertu (w temacie ntfy pojawił się dokładnie jeden). Potem komunikat „Zgłoszenie wysłane jako alert „Zagrożenie pożarowe”.”, a w zakładce Alerty karta z treścią „Zgłaszający: Test Testowy / Liczba osób w grupie: 1 / Zgłoszenie zwykłe (niepilne)” i priorytetem „normalny”; e-mail nie trafił do treści alertu.

![Wysyłanie](docs/etap4-wysylanie.png)

*Rys. 5. Przycisk zablokowany w trakcie wysyłania (zakładka Zgłoś, symulacja „Wolna sieć”).*

![Komunikat sukcesu](docs/etap4-zapis-komunikat.png)

*Rys. 6. Komunikat po udanej wysyłce; formularz wraca do stanu początkowego.*

![Nowy alert na liście](docs/etap4-zapis-sukces.png)

*Rys. 7. Wysłane zgłoszenie widoczne w zakładce Alerty (sekcja „Dotyczą Ciebie”, bo budynek jest na liście moich budynków).*

### 5.10 Zachowanie po obrocie ekranu i po zabiciu procesu

- **Obrót ekranu (Android):** aktywność jest odtwarzana, ale `ViewModelStore` jest zachowywany przy zmianie konfiguracji, więc `viewModel { ... }` zwraca te same instancje `AlertyViewModel` i `TrzesieniaViewModel`. Ich `init` (pobranie danych) nie wykonuje się ponownie – **brak nowego zapytania**, lista pojawia się od razu z `StateFlow`. Żądanie trwające w chwili obrotu (np. w trybie „Wolna sieć”) nie jest przerywane, bo działa w `viewModelScope`, a nie w kompozycji. Stan formularza i ustawień nadal zachowuje `rememberSaveable`.
- **Zabicie procesu** (`adb shell am kill pl.uczelnia.projekt` po wyjściu przyciskiem Home lub „Don't keep activities”): ViewModele giną razem z procesem. Po powrocie powstają nowe instancje, które **ponownie pobierają dane** (najpierw widoczny jest stan ładowania). Pola formularza Profil, przełączniki, wybrana zakładka i flaga `formSubmitted` wracają z `rememberSaveable` (`Bundle`); nie wracają: lista danych z sieci (pobierana od nowa), komunikat wysyłki z ViewModelu ani wybrany tryb symulacji błędów (wraca do „Brak”). Wysyłka przerwana zabiciem procesu nie jest ponawiana automatycznie.
- **Sprawdzone na emulatorze:** (1) obrót z wczytaną listą w trybie „Wolna sieć” – lista widoczna od razu w poziomie i w pionie, bez wskaźnika ładowania (nowe zapytanie trwałoby ≥ 5 s); (2) obrót w trakcie odświeżania (Wolna sieć) – pobieranie zakończyło się ok. 5–7 s po kliknięciu, czyli nie zostało uruchomione od nowa; (3) obrót w stanie błędu 404 – błąd zostaje, brak nowych wpisów `SIEC` w Logcat; (4) obrót na Profilu – pola i komunikat sukcesu zostają; (5) Home + `am kill` + powrót z listy ostatnich (`onCreate, stan zapisany: true`, nowy PID) – wraca zakładka Profil z polami „Test Testowy” / `test@example.com`; zamiast szczegółowego komunikatu „Zgłoszenie wysłane jako alert „…”” widać ogólny „Zgłoszenie wysłane pomyślnie!” (z zachowanej flagi `formSubmitted`, bo komunikat z ViewModelu zginął); tryb symulacji wrócił do „Brak”, a listy (alerty, trzęsienia) zostały pobrane od nowa.
- **iOS:** obrót nie odtwarza kontrolera widoku, więc ViewModele i dane po prostu pozostają w pamięci.

### 5.11 Bezpieczeństwo i klucze API

- Wybrane API **nie wymagają klucza**. Sprawdzono historię repozytorium (`git log -p | grep -iE "api[_-]?key|token|password|secret"`) i bieżące źródła – brak sekretów. `local.properties` jest w `.gitignore`.
- **Gdyby API wymagało klucza:** klucz zapisuje się lokalnie w `local.properties` (nie trafia do repozytorium), np. `USGS_API_KEY=...`; skrypt Gradle odczytuje go (`Properties().load(rootProject.file("local.properties").inputStream())`) i generuje stałą – na Androidzie `buildConfigField("String", "API_KEY", "\"$klucz\"")` (`BuildConfig.API_KEY`), w KMP np. wtyczką BuildKonfig albo zadaniem generującym plik `.kt` do `build/generated`. Klucz dodaje się w jednym miejscu – w `defaultRequest { header("X-Api-Key", ...) }` w `HttpClientFactory.kt`. W CI klucz pochodzi ze zmiennej środowiskowej / sekretu repozytorium.
- **Ryzyko klucza w aplikacji mobilnej:** plik APK/IPA trafia do użytkownika, więc każdy klucz wbudowany w aplikację można odczytać – dekompilacja (jadx, apktool), `strings` na pliku binarnym, podgląd ruchu przez proxy MITM z własnym certyfikatem na urządzeniu z rootem/jailbreakiem. Obfuskacja (R8) tylko utrudnia ten proces. Bezpieczniej jest trzymać klucz na **własnym serwerze pośredniczącym (proxy / backend)**, który dodaje klucz do zapytań, a aplikację uwierzytelniać tokenami użytkownika o krótkiej ważności; dodatkowo ograniczyć klucz u dostawcy (limity, zakres uprawnień, ograniczenie do pakietu/podpisu aplikacji) i móc go szybko unieważnić.
- Temat ntfy jest publiczny – w wersji produkcyjnej należałoby użyć własnej instancji ntfy z kontrolą dostępu (konto + token), dlatego aplikacja nie wysyła adresu e-mail. Od Etapu 7 nie wysyła też imienia (zgłoszenie jest anonimowe), a każdy alert jest oznaczony jako „niezweryfikowany”.

### Testy jednostkowe (Etap 4)

Testy w `shared/src/commonTest` (uruchamiane na Androidzie-JVM i na symulatorze iOS):

| Plik | Co sprawdza |
|---|---|
| `model/MaperyTest.kt` | mapowanie DTO → model (pełne i z brakującymi polami), format daty, priorytety, poziomy alarmu, budowa alertu ze zgłoszenia |
| `network/OpisBleduTest.kt` | `opiszBlad` dla: brak połączenia, timeout, 404, 429, inne 4xx, 5xx, zły format, inny błąd |
| `network/KtorApiTest.kt` | `KtorAlertyApi` / `KtorTrzesieniaApi` z `MockEngine`: GET ntfy (NDJSON), GET USGS, POST (treść JSON), 404, 500, zły JSON, odpowiedź HTML zamiast JSON, symulacja 404 i wolnej sieci |
| `viewmodel/ViewModeleTest.kt` | ViewModele z fałszywym API (`Dispatchers.setMain` + `StandardTestDispatcher`): sukces, pusto, błąd i ponowienie, odświeżanie z widocznymi danymi, wysyłka (sukces, błąd, blokada podwójnego kliknięcia) |

Wynik: `./gradlew :shared:allTests` – 39 testów na Androidzie (host) i 39 na iOS (symulator), wszystkie zaliczone.

---

## Etap 5 - dane trwałe

W ramach piątego etapu projektu (zgodnie z wymaganiami Laboratorium 6) zaimplementowano trwałe przechowywanie danych oraz ustawień użytkownika:
1. **Relacyjna baza danych Room (SQLite)**:
   - Zdefiniowano encje `BudynekEntity` oraz `IncydentEntity` powiązane relacją jeden do wielu (klucz obcy `budynekId`).
   - Przygotowano interfejsy DAO (`BudynekDao`, `IncydentDao`) udostępniające strumienie `Flow` dla interfejsu użytkownika oraz zapytania sortujące i filtrujące po stronie bazy danych (Zadania 6.2, 6.4, 6.5).
   - Skonfigurowano repozytorium `DbIncydentRepository` działające w architekturze *offline-first* (Zadanie 6.6, 6.8).
2. **Ustawienia w DataStore**:
   - Zaimplementowano klasę `UstawieniaDataStore` zachowującą preferencje użytkownika (tryb ciemny oraz powiadomienia) trwale w pliku wariantu Preferences (Zadanie 6.9).
3. **Migracja schematu**:
   - Zwiększono wersję bazy z 1 na 2, dodając pole `rozwiazany: Boolean` do encji incydentu oraz generując pliki schematów w katalogu `shared/schemas/` (Zadanie 6.10).
4. **Prywatność i usuwanie danych**:
   - Umożliwiono czyszczenie danych użytkownika z poziomu repozytorium/bazy danych oraz DataStore (Zadanie 6.11).

**Stan po Etapie 7:**
- **Alerty offline-first:** każde udane pobranie zastępuje zawartość tabeli `alerty` w jednej transakcji (`AlertDao.zastap`), co jest jednocześnie retencją (okno 12 h). Bez sieci lista pochodzi z bazy, a pasek stanu informuje, z której godziny są dane.
- **DataStore przechowuje teraz:**
  - tryb ciemny,
  - powiadomienia,
  - **moje budynki** (zbiór kodów),
  - **czas ostatniej synchronizacji**,
  - **profil** (imię i e-mail, tylko lokalnie).
- **„Usuń moje dane”** (Profil, z potwierdzeniem) przerywa trwające odświeżanie. Potem czyści profil, moje budynki, czas synchronizacji i tabelę alertów.
- **Kopie zapasowe na Androidzie:** `allowBackup="false"` oraz reguły `dataExtractionRules` – dane nie trafiają do kopii w chmurze ani na nowe urządzenie.

---

## Etap 6 - powiadomienia

Szósty etap (Laboratorium 7): aplikacja informuje użytkownika także poza własnym oknem, za pomocą **powiadomień lokalnych**. Stan wyjściowy to commit „Etap 5” (`a434746`), od którego zaczęto prace nad tym etapem (zadanie 7.1).

### 7.2 Wybrane zdarzenia

> **Stan po Etapie 7:**
> - Zgłoszenie wysyła się z zakładki **Zgłoś**.
> - Powiadomienie o pilnym alercie pojawia się tylko wtedy, gdy alert dotyczy **moich budynków** albo całego kampusu. Gdy nie wybrano żadnego budynku, powiadamia o wszystkich.
> - Tytuł powiadomienia pochodzi z kategorii, np. „Pilny alert: Pożar”. Treść zawiera nazwę budynku z wbudowanej listy („Dotyczy: Wydział Elektrotechniki i Informatyki.”), nigdy tekst z publicznego tematu.
> - Przełącznik powiadomień jest w **Profilu**.

| Zdarzenie | Co wywołuje powiadomienie | Treść | Kiedy jest wyświetlane | Widoczne na ekranie blokady? |
|---|---|---|---|---|
| Wysłanie zgłoszenia | udana wysyłka formularza z zakładki **Profil** (`AlertyViewModel.wyslij`, odpowiedź 200 z ntfy.sh) | tytuł „Zgłoszenie wysłane”, treść „Zgłoszenie „<typ zgłoszenia>” zostało przekazane.” | ok. 5 s po wysłaniu, gdy przełącznik jest włączony i system pozwala na powiadomienia | tak – zawiera tylko typ zgłoszenia (np. „Zagrożenie pożarowe”), bez imienia, e-maila i liczby osób |
| Nowy pilny alert ewakuacyjny | odświeżenie listy alertów, w której pojawił się **nowy** alert o priorytecie 5 (pilny), wysłany z innego urządzenia | tytuł „Pilny alert ewakuacyjny”, stała treść „Nowy pilny alert w okolicy. Otwórz aplikację, aby zobaczyć szczegóły.” (przy kilku: „Nowe pilne alerty w okolicy: N…”) | ok. 1 s po odświeżeniu; nie przy pierwszym pobraniu po starcie (bez zalewu powiadomień o starych alertach) i nie dla alertów wysłanych z tego urządzenia | tak – stały tekst; tytuł i treść alertu (dane zgłaszającego) są widoczne dopiero w aplikacji |

*Tabela 6.1. Zdarzenia, które wywołują powiadomienia lokalne w aplikacji.*

**Prywatność (wymaganie 7).** Treść alertu z ntfy.sh zawiera imię i nazwisko zgłaszającego oraz liczbę osób w grupie. Powiadomienie może być odczytane z ekranu blokady przez osobę postronną, dlatego do powiadomienia o własnym zgłoszeniu trafia wyłącznie wybrany typ zgłoszenia (z listy w formularzu), a powiadomienie o pilnym alercie ma stały tekst. Tytuł alertu z publicznego tematu ntfy może wpisać każdy, także z danymi osobowymi. Szczegóły są widoczne dopiero po odblokowaniu telefonu i otwarciu aplikacji. Dzięki temu na Androidzie powiadomienia mają widoczność `VISIBILITY_PUBLIC` – nie ma w nich nic, co trzeba ukrywać.

### 7.3 Interfejs powiadomień i ustawienie

- [`Powiadomienia.kt`](shared/src/commonMain/kotlin/pl/uczelnia/projekt/Powiadomienia.kt) – interfejs `Powiadomienia` z jedną funkcją `pokaz(tytul, tresc, rodzaj, opoznienieSek)`, typ `RodzajPowiadomienia` (alert ewakuacyjny / potwierdzenie zgłoszenia) oraz funkcje `expect`: `rememberProsbaOPowiadomienia(poWyniku)` (okno zgody) i `rememberOtworzUstawieniaPowiadomien()` (przejście do ustawień systemu po odmowie). Wspólny kod nie zna żadnych klas Androida ani iOS.
- [`UstawieniaDataStore.kt`](shared/src/commonMain/kotlin/pl/uczelnia/projekt/data/UstawieniaDataStore.kt) – interfejs `Ustawienia` (`powiadomieniaWlaczone: Flow<Boolean>`, `ustawPowiadomienia()`), zaimplementowany przez `UstawieniaDataStore` (klucz `powiadomienia` w DataStore). Domyślnie **wyłączone** – wcześniej przełącznik był domyślnie włączony, co nie miało sensu bez zgody systemu.
- `Zaleznosci` ma nowe pole `powiadomienia`; `zaleznosciAndroid()` przekazuje `PowiadomieniaAndroid`, a `zaleznosciIos()` – `PowiadomieniaIos`.
- Przy okazji usunięto błąd z poprzedniego etapu: w `App()` druga zmienna `settingNotifications` przesłaniała tę wczytaną z DataStore, więc zapisany stan przełącznika nie był pokazywany.

### 7.4 Android

- `AndroidManifest.xml`: `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />`.
- [`PowiadomieniaAndroid.kt`](shared/src/androidMain/kotlin/pl/uczelnia/projekt/PowiadomieniaAndroid.kt): dwa kanały tworzone w `init` – **„Alerty ewakuacyjne”** i **„Potwierdzenia zgłoszeń”**. Przed każdym wyświetleniem `areNotificationsEnabled()` sprawdza, czy zgoda nie została wycofana. `PendingIntent` (z `FLAG_IMMUTABLE`) otwiera aplikację po dotknięciu powiadomienia. Na Androidzie 12 i starszym nie ma okna zgody, więc prośba od razu zwraca bieżący stan `areNotificationsEnabled()` (użytkownik mógł wyłączyć powiadomienia w ustawieniach).
- Biblioteki w `shared/androidMain`: `androidx.activity:activity-compose` (`rememberLauncherForActivityResult`) i `androidx.core:core-ktx` (`NotificationCompat`).

**Ważność kanałów.** Kanał „Alerty ewakuacyjne” ma `IMPORTANCE_HIGH` (dźwięk i baner na górze ekranu): pilny alert dotyczy bezpieczeństwa ludzi i ma dotrzeć do użytkownika od razu, a takich alertów jest mało. Kanał „Potwierdzenia zgłoszeń” ma `IMPORTANCE_DEFAULT` (dźwięk, bez banera): to tylko potwierdzenie akcji, którą użytkownik sam wykonał, więc nie powinno przerywać mu pracy. Osobne kanały pozwalają wyciszyć potwierdzenia bez utraty pilnych alertów.

### 7.5 iOS

[`PowiadomieniaIos.kt`](shared/src/iosMain/kotlin/pl/uczelnia/projekt/PowiadomieniaIos.kt): `UNUserNotificationCenter` z wyzwalaczem czasowym (`UNTimeIntervalNotificationTrigger`, minimum 1 s), prośba o zgodę `requestAuthorizationWithOptions(Alert | Sound)` z powrotem wyniku do głównego wątku przez `dispatch_async`, a po odmowie otwarcie ustawień aplikacji (`UIApplicationOpenSettingsURLString`). `MainViewController` wywołuje teraz `App(zaleznosciIos())` – wcześniej iOS uruchamiał `App()` bez zależności (bez bazy i DataStore).

Delegat `UNUserNotificationCenterDelegate` (metoda `willPresentNotification` zwraca baner, listę i dźwięk) pozwala pokazać powiadomienie także wtedy, gdy aplikacja jest na pierwszym planie. Bez niego iOS pokazuje powiadomienia tylko aplikacjom w tle, a oba zdarzenia zachodzą przy otwartej aplikacji. Funkcja `sprawdzZgode()` odczytuje `authorizationStatus` przez `getNotificationSettingsWithCompletionHandler`.

**Poprawka z Etapu 5 potrzebna do zbudowania iOS.** Moduł `shared` nie kompilował się dla iOS, bo Room na platformach innych niż Android wymaga adnotacji `@ConstructedBy`. Dodano `@ConstructedBy(AppDatabaseConstructor::class)` oraz `expect object AppDatabaseConstructor` w `AppDatabase.kt`, a w `iosMain/.../DatabaseBuilder.kt` usunięto nieistniejące już `instantiateImpl()`.

**Sprawdzone na symulatorze iPhone 18 Pro (iOS 27, Xcode 27.1):** (zrzut z wersji po Etapie 7 – przełącznik w Profilu) aplikacja buduje się (`xcodebuild`, schemat `iosApp`), uruchamia bez awarii i działa z bazą Room i DataStore. Po włączeniu przełącznika pojawia się wyjaśnienie, a po **Dalej** okno systemowe „Projekt_mobilne Would Like to Send You Notifications”. Po **Allow** status to `Authorized`, a przełącznik pozostaje włączony ([zrzut](docs/etap6-ios-start.png)). Na iOS **nie sprawdzono** samego dostarczenia powiadomienia, ścieżki odmowy ani otwierania ustawień.

### 7.6 Połączenie ze zdarzeniami aplikacji

Decyzja o powiadomieniu zapada w warstwie stanu – w [`AlertyViewModel`](shared/src/commonMain/kotlin/pl/uczelnia/projekt/viewmodel/AlertyViewModel.kt), a nie w funkcji komponowalnej:
- `wyslij()` – po udanej wysyłce sprawdza `ustawienia.powiadomieniaWlaczone.first()` i wywołuje `powiadomienia.pokaz(...)`; zapamiętuje też identyfikator wysłanego alertu,
- `pobierz()` – porównuje identyfikatory z poprzednim pobraniem i powiadamia o nowych alertach pilnych, z pominięciem własnych. Najpierw odczytuje ustawienie, a dopiero potem aktualizuje zbiór znanych alertów. Między tymi krokami nie ma zawieszenia, więc anulowane odświeżanie nie „gubi” alertu,
- `ustawPowiadomienia(wlaczone)` – zapis przełącznika w DataStore, `powiadomieniaWlaczone: StateFlow<Boolean>` – stan dla ekranu.

### 7.7 Prośba o zgodę w kontekście

Przełącznik **Powiadomienia alarmowe** jest w zakładce **Profil** (karta „Powiadomienia”; w Etapie 6 była to zakładka Alerty), a pod nim widnieje opis, do czego służą powiadomienia. Aplikacja nie pyta o zgodę przy starcie. Dopiero po włączeniu przełącznika `App()` pokazuje okno `AlertDialog` „Włączyć powiadomienia?” z wyjaśnieniem (pilne alerty, potwierdzenia zgłoszeń, brak danych osobowych w treści). Przycisk **Dalej** uruchamia okno systemowe, a **Nie teraz** zamyka wyjaśnienie bez pytania systemu. Ekran tylko zgłasza zmianę przełącznika; prośbę uruchamia `App()`, a zapis wykonuje ViewModel.

![Wyjaśnienie przed oknem zgody](docs/etap6-wyjasnienie.png)

*Rys. 8. Wyjaśnienie wyświetlane przed systemowym oknem zgody.*

### 7.8 Obsługa odmowy

Po odmowie przełącznik zostaje wyłączony, a pod nim pojawia się czerwony komunikat „Brak zgody systemu – powiadomienia nie będą wyświetlane. Włącz je dla tej aplikacji w ustawieniach urządzenia (przycisk poniżej).” oraz przycisk **Otwórz ustawienia powiadomień**. Przycisk otwiera ekran powiadomień aplikacji w ustawieniach systemu (Android: `ACTION_APP_NOTIFICATION_SETTINGS`, iOS: `UIApplicationOpenSettingsURLString`). Reszta aplikacji (lista alertów, wysyłanie zgłoszeń) działa bez zmian.

Aplikacja sprawdza też zgodę systemu przy każdym powrocie na pierwszy plan (`LifecycleEventEffect(ON_RESUME)` + `Powiadomienia.sprawdzZgode`). Gdy przełącznik jest włączony, a zgodę wycofano w ustawieniach systemu, pod przełącznikiem pojawia się ten sam komunikat. Gdy użytkownik włączy powiadomienia w ustawieniach i wróci do aplikacji, komunikat znika.

![Komunikat po odmowie](docs/etap6-odmowa.png)

*Rys. 9. Karta „Powiadomienia” w Profilu po odmowie zgody.*

![Powiadomienie po wysłaniu zgłoszenia](docs/etap6-powiadomienie.png)

*Rys. 10. Panel powiadomień z powiadomieniem „Zgłoszenie wysłane”.*

![Pilny alert ewakuacyjny](docs/etap6-pilny-alert.png)

*Rys. 11. Powiadomienie o nowym pilnym alercie dla jednego z moich budynków (kanał „Alerty ewakuacyjne”). Tytuł pochodzi z kategorii, a treść zawiera tylko nazwę budynku z wbudowanej listy.*

Pozostałe zrzuty: [okno zgody systemu](docs/etap6-zgoda-systemowa.png), [przełącznik włączony po ponownym uruchomieniu](docs/etap6-przelaczniki.png), [iOS](docs/etap6-ios-start.png).

### 7.9 Scenariusze

Wyniki zaobserwowane na emulatorze Medium Phone (Android 17, API 37). Dla każdego scenariusza wysłano zgłoszenie z zakładki Profil i przeniesiono aplikację do tła. Po każdym scenariuszu sprawdzono Logcat: brak `FATAL EXCEPTION` i ANR aplikacji.

| Scenariusz | Przełącznik w aplikacji | Uprawnienie systemowe | Wynik po wysłaniu zgłoszenia |
|---|---|---|---|
| Przyznanie zgody | włączony (wyjaśnienie → Dalej → Allow); po zamknięciu i ponownym uruchomieniu nadal włączony | przyznane | po ok. 5 s powiadomienie „Zgłoszenie wysłane” w kanale „Potwierdzenia zgłoszeń”; dotknięcie otwiera aplikację i usuwa powiadomienie |
| Odmowa zgody | wyłączony | odmówione | brak powiadomienia, czerwony komunikat o braku zgody i przycisk do ustawień; zgłoszenie wysłane poprawnie |
| Wycofanie zgody w ustawieniach systemu | włączony | wycofane | brak powiadomienia, pod przełącznikiem komunikat o braku zgody, aplikacja działa poprawnie |
| Wyłączenie przełącznika w aplikacji | wyłączony | przyznane | brak powiadomienia |
| Nowy pilny alert (priorytet 5) z innego urządzenia, odświeżenie listy | włączony | przyznane | powiadomienie „Pilny alert ewakuacyjny” w kanale „Alerty ewakuacyjne” (wysoka ważność); kolejne odświeżenie bez nowych alertów nie powtarza powiadomienia |

*Tabela 6.2. Zachowanie aplikacji w zależności od zgody użytkownika (Android, emulator API 37).*

Kanały w systemie (`dumpsys notification`): „Potwierdzenia zgłoszeń” – ważność 3 (default), „Alerty ewakuacyjne” – ważność 4 (high).

### 7.10 Czy projekt potrzebuje powiadomień push?

**Tak, w wersji produkcyjnej.** Najważniejsze zdarzenie – nowy pilny alert ewakuacyjny – powstaje na innym urządzeniu. Powiadomienie lokalne pojawia się tylko wtedy, gdy aplikacja sama odświeży listę, czyli gdy jest uruchomiona. Użytkownik z zamkniętą aplikacją nie dowie się o ewakuacji, a do tego potrzebne są powiadomienia push. Potwierdzenie wysłania zgłoszenia może zostać lokalne, bo jest skutkiem akcji na tym samym urządzeniu. W ramach laboratorium zrealizowano oba zdarzenia lokalnie (bez konta dewelopera Apple i projektu Firebase).

```mermaid
sequenceDiagram
    participant A as Aplikacja (telefon)
    participant U as FCM / APNs
    participant S as Serwer aplikacji
    participant N as Zgłaszający (inny telefon)
    A->>U: 1. prośba o token urządzenia
    U-->>A: 2. token
    A->>S: 3. rejestracja tokenu (+ obszar / budynek)
    N->>S: 4. nowe pilne zgłoszenie
    S->>U: 5. wiadomość push: token + typ zagrożenia
    U-->>A: 6. dostarczenie, system wyświetla powiadomienie
    A->>S: 7. po dotknięciu: pobranie szczegółów alertu
```

*Rys. 12. Droga powiadomienia push od serwera do urządzenia.*

Co byłoby potrzebne do integracji:
- **Android:** projekt w konsoli Firebase, plik `google-services.json` w `androidApp`, wtyczka `com.google.gms.google-services` i biblioteka `firebase-messaging`, usługa `FirebaseMessagingService` (odbiór wiadomości i odświeżanie tokenu `onNewToken`).
- **iOS:** płatne konto Apple Developer Program, klucz APNs (`.p8`) z identyfikatorem zespołu, włączona funkcja *Push Notifications* w Xcode, rejestracja `registerForRemoteNotifications` i przekazanie tokenu (albo wysyłanie przez FCM, które obsługuje też APNs – wtedy plik `GoogleService-Info.plist`).
- **Serwer wysyłający:** własny backend (np. Ktor) z bazą tokenów urządzeń, który po przyjęciu pilnego zgłoszenia wywołuje FCM HTTP v1 API (konto serwisowe Google) lub APNs. Obecne ntfy.sh nie zna tokenów FCM/APNs aplikacji – trzeba by użyć ich własnej aplikacji albo postawić własny serwer ntfy z obsługą Firebase.

Jakie dane przetwarza dostawca usługi (Google/Apple): token urządzenia, identyfikator aplikacji, adres IP i czas dostarczenia oraz **treść wiadomości**, jeśli jest wysyłana w powiadomieniu. Dlatego wiadomość push zawierałaby tylko typ zagrożenia i identyfikator alertu, a szczegóły (dane zgłaszającego) aplikacja pobierałaby z serwera po otwarciu – tak jak w powiadomieniach lokalnych tego etapu.

### Testy (Etap 6)

Nowy plik [`PowiadomieniaTest.kt`](shared/src/commonTest/kotlin/pl/uczelnia/projekt/viewmodel/PowiadomieniaTest.kt) zawiera 6 testów logiki w `AlertyViewModel`. Używa fałszywych implementacji `Powiadomienia` i `Ustawienia` i sprawdza:
- potwierdzenie po wysyłce, bez danych osobowych w treści i bez drugiego powiadomienia o własnym alercie,
- brak powiadomienia przy wyłączonym przełączniku,
- powiadomienie o nowym pilnym alercie po odświeżeniu (nie przy pierwszym pobraniu i nie dwa razy),
- brak powiadomienia o alercie niepilnym,
- zapis i respektowanie przełącznika,
- domyślnie wyłączone powiadomienia.

Wynik: `./gradlew :shared:allTests` – 45 testów na Androidzie (host) i 45 na iOS (symulator), wszystkie zaliczone.

## Etap 7 - doskonalenie (przebudowa pod realne użycie)

Cel: aplikacja ma działać jak system alertów kampusowych Politechniki Lubelskiej, a nie jak zbiór ekranów z laboratoriów. Wymóg z Etapu 1 (pięć zakładek na dolnym pasku) został zachowany, ale zakładki dostały nowe role.

### Nowe zakładki

| Zakładka | Rola | Najważniejsze elementy |
|---|---|---|
| **Alerty** (start) | Czy coś mi grozi? | Pasek stanu („Sprawdzono: …”, tryb offline, błąd z telefonami), statystyki z danych, sekcje „Dotyczą Ciebie” i „Pozostałe budynki”. |
| **Budynki** | Gdzie? | 15 budynków i terenów PL z adresami, wyszukiwarka, filtry `FilterChip` (Wydziały / Akademiki / Inne / Moje), gwiazdka „moje budynki”, alerty budynku po rozwinięciu. |
| **Zgłoś** | Zgłoszenie incydentu | Najpierw 112 i Straż PL, potem formularz: rodzaj zagrożenia, miejsce (wszystkie budynki + „Cały kampus”), liczba osób, opis (200 znaków), „pilne”. **Zgłoszenie jest anonimowe.** |
| **Pomoc** | Telefon i instrukcje | Duże przyciski 112 i Straż Akademicka PL (797 477 743, dyżur całodobowy), instrukcje „co robić” dla każdej kategorii – działają bez internetu. Na dole informacyjna sekcja trzęsień ziemi z USGS (API z Etapu 4). |
| **Profil** | Ustawienia | Dane użytkownika (tylko lokalnie), powiadomienia (z Etapu 6), tryb ciemny, prywatność i „Usuń moje dane”. Karta symulacji błędów tylko w wersji debug. |

*Tabela 7.1. Zakładki po przebudowie.*

Formularz zgłoszenia nie jest już częścią Profilu. Imię i e-mail zostają na urządzeniu (DataStore) i nie są dołączane do zgłoszeń, które trafiają do publicznego tematu ntfy.

### Kierowanie alertów do budynków

- Model kampusu: [`Kampus.kt`](shared/src/commonMain/kotlin/pl/uczelnia/projekt/model/Kampus.kt) (budynki, kody, adresy, kontakty alarmowe) i [`KategoriaAlertu.kt`](shared/src/commonMain/kotlin/pl/uczelnia/projekt/model/KategoriaAlertu.kt) (kategoria, krótka akcja „Co robić” i instrukcja krok po kroku).
- Zgłoszenie dostaje tagi ntfy `kat:<KATEGORIA>` i `bud:<KOD>` (np. `kat:POZAR`, `bud:WEII`, `bud:KAMPUS`). Alert bez tagu budynku traktujemy jako alert dla całego kampusu.
- „Moje budynki” są zapisywane w DataStore. Alerty dla nich i dla całego kampusu są na górze listy, a powiadomienie o pilnym alercie przychodzi tylko wtedy, gdy alert ich dotyczy. Bez wybranych budynków użytkownik dostaje wszystko.
- Treść powiadomienia zawiera tylko nazwy budynków z wbudowanej listy, nigdy tekst z publicznego tematu.

### Uczciwe stany ekranu

- Usunięto przykładowe alerty wpisane na stałe – pusta lista nie może wyglądać jak alert ani jak „wszystko w porządku” bez pokrycia.
- Pasek stanu pokazuje godzinę ostatniego udanego sprawdzenia. Bez sieci: „Brak połączenia. Pokazuję zapisane alerty z … – mogą być nieaktualne.” Przy błędzie: przyciski 112 i Straży.
- Pilne alerty są na górze każdej sekcji. Tytuł powiadomienia pochodzi z kategorii (np. „Pilny alert: Pożar”).
- Karta alertu: ikona **i** nazwa kategorii, poziom jako tekst (nie tylko kolor), pełny tytuł i treść bez ucinania, „Co robić”, miejsce, czas i źródło „zgłoszenie użytkownika (niezweryfikowane)”, przy pilnym – przycisk „Zadzwoń do Straży Akademickiej”.

### Dostępność (WCAG 2.2 AA – podstawy)

- Karta alertu jest jednym elementem dla TalkBack/VoiceOver z pełnym opisem („Pilny alert. Pożar. … Co robić: …”).
- Nagłówki sekcji oznaczone `semantics { heading() }`, pasek stanu i komunikaty formularza jako `liveRegion`.
- Etykiety pod ikonami nawigacji, opisy przycisków-ikon (gwiazdka „Mój budynek: …” – stan pokazany kształtem pełna/pusta, nie tylko kolorem), listy rozwijane w formularzu z nazwą pola, wartością i błędem dla czytnika, cele dotyku ≥ 48 dp, przyciski telefonów ≥ 64 dp.
- Tekst skaluje się z ustawieniem rozmiaru czcionki (sprawdzone przy 200%).

### Higiena i prywatność

- Dzwonienie przez `expect`/`actual` ([`Telefon.kt`](shared/src/commonMain/kotlin/pl/uczelnia/projekt/Telefon.kt)): Android `ACTION_DIAL` (bez uprawnienia `CALL_PHONE`, użytkownik sam zatwierdza połączenie), iOS `tel:`.
- Tryb deweloperski (symulacja błędów sieci) tylko w wersji debug: `FLAG_DEBUGGABLE` na Androidzie, `Platform.isDebugBinary` na iOS.
- `android:allowBackup="false"` i reguły `dataExtractionRules` ([`reguly_kopii.xml`](androidApp/src/main/res/xml/reguly_kopii.xml)) – dane nie trafiają do kopii w chmurze ani przy przenoszeniu na nowy telefon. Na iOS dane leżą w katalogu dokumentów aplikacji (objętym kopią iCloud) – do poprawy w kolejnym etapie.
- Retencja: po każdym udanym pobraniu baza zawiera tylko alerty z ostatnich 12 godzin (podmiana w jednej transakcji Room, `AlertDao.zastap`). „Usuń moje dane” czyści profil, moje budynki, czas synchronizacji i zapisane alerty.
- Aplikacja nie używa lokalizacji.

### Ograniczenia (świadomie zostawione na kolejny etap)

Temat ntfy jest publiczny, więc każdy może opublikować „alert” – stąd oznaczenie „niezweryfikowane”. Plan na kolejny etap: własny serwer (Ktor) z kontem dyspozytora, alerty podpisane kluczem (ECDSA P-256) i weryfikowane w aplikacji, cykl życia alertu (aktywny → zakończony) i powiadomienia push.

### Testy (Etap 7)

- [`KampusTest.kt`](shared/src/commonTest/kotlin/pl/uczelnia/projekt/model/KampusTest.kt): unikalne kody budynków, kierowanie (`dotyczy`), kategoria z tagu i z tytułu, walidacja zgłoszenia, anonimowe zgłoszenie z tagami, filtr budynków, odmiana „alert/alerty/alertów”, numer Straży, walidacja e-maila.
- [`PowiadomieniaTest.kt`](shared/src/commonTest/kotlin/pl/uczelnia/projekt/viewmodel/PowiadomieniaTest.kt): powiadomienie tylko dla moich budynków i całego kampusu, brak tekstu z tematu w treści powiadomienia, tytuł z kategorii („Pilny alert: Awaria”, nie zawsze „ewakuacja”), zapis czasu synchronizacji i moich budynków, „Usuń moje dane”.

Wynik: 56 testów na Androidzie (host) i 56 na iOS (symulator), wszystkie zaliczone.

### Zrzuty ekranu (Etap 7)

| Alerty | Budynki | Zgłoś (walidacja) |
|---|---|---|
| ![Alerty](docs/etap7-alerty.png) | ![Budynki](docs/etap7-budynki.png) | ![Zgłoś](docs/etap7-zglos.png) |
| **Pomoc** | **Profil** | **Tryb offline** |
| ![Pomoc](docs/etap7-pomoc.png) | ![Profil](docs/etap7-profil.png) | ![Offline](docs/etap7-offline.png) |

*Rys. 13. Pięć zakładek po przebudowie oraz tryb offline (Android, emulator API 37).*

| Powiadomienie dla mojego budynku | Tryb ciemny | Czcionka 200% |
|---|---|---|
| ![Powiadomienie](docs/etap7-powiadomienie-budynek.png) | ![Ciemny](docs/etap7-ciemny.png) | ![Czcionka 200%](docs/etap7-czcionka-200.png) |

*Rys. 14. Powiadomienie o pilnym alercie dla wybranego budynku, karta alertu w trybie ciemnym i układ przy czcionce 200%.*

| iOS – Alerty | iOS – Pomoc | iOS – Budynki z klawiaturą |
|---|---|---|
| ![iOS Alerty](docs/etap7-ios-alerty.png) | ![iOS Pomoc](docs/etap7-ios-pomoc.png) | ![iOS Budynki](docs/etap7-ios-budynki.png) |

*Rys. 15. Ta sama aplikacja na iOS (symulator iPhone 18 Pro, iOS 27).*

### Weryfikacja (Etap 7)

- **Przegląd kodu (agent).** Znalezione i poprawione:
  - wyścig przy „Usuń moje dane”: odświeżanie zapisywało dane z powrotem,
  - nieatomowa retencja: anulowanie mogło wyczyścić pamięć offline,
  - utrata niezapisanych pól Profilu przy obrocie,
  - tytuł „ewakuacja” przy pilnej awarii,
  - stan gwiazdki pokazywany tylko kolorem,
  - nieopisane listy rozwijane i przełączniki dla czytnika ekranu,
  - nieprecyzyjne teksty o prywatności.
- **Emulator Android (agent):** wszystkie 10 scenariuszy zaliczone:
  - 5 zakładek, filtr i gwiazdki budynków (także po ponownym uruchomieniu), walidacja i wysyłka zgłoszenia,
  - kierowanie powiadomień: alert dla innego budynku nie wywołuje powiadomienia, alert dla mojego budynku wywołuje,
  - tryb offline, telefon (otwiera się dialer z numerem), Profil i „Usuń moje dane”,
  - czcionka 200%, tryb ciemny, obrót z wypełnionym formularzem.
  
  Brak `FATAL EXCEPTION`.
- **Symulator iOS (agent):** zbudowany i uruchomiony. Sprawdzone wszystkie zakładki, walidacja, dialog zgody i odmowa, karta deweloperska w wersji debug. Na symulatorze nie da się zadzwonić, więc przycisk telefonu nic nie robi i aplikacja się nie zamyka.


---

### Uruchamianie aplikacji

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: Otwórz katalog [/iosApp](./iosApp) w programie Xcode i uruchom stamtąd.

### Uruchamianie testów

- Android tests: `./gradlew :shared:testAndroidHostTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`
- Wszystkie testy (Android + iOS): `./gradlew :shared:allTests`
