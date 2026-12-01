# FractionCore — poradnik testowania

Ten dokument opisuje pełną, ręczną weryfikację FractionCore `0.0.3` i aktualnych zmian w obsłudze komend, eventów, cache oraz wątków. Testuj na kopii serwera, nigdy na produkcyjnej bazie danych.

## 1. Przygotowanie środowiska

### Wymagania

- JDK 21 do zbudowania pluginu.
- Testowy Paper 1.20.6 z Java 21.
- Sterownik JDBC dla wybranej bazy dostępny na classpath serwera. Sterowniki nie są wbudowane w JAR pluginu.
- Dwa konta Minecraft lub dwie osoby testujące:
  - **Gracz A** — założyciel pierwszej gildii i operator testowy.
  - **Gracz B** — drugi gracz, później założyciel drugiej gildii.
- Możliwość wpisywania komend w konsoli serwera.
- Najlepiej trzecie konto lub pomoc dodatkowej osoby do testów osób spoza gildii.

### Bezpieczeństwo danych

1. Zatrzymaj testowany serwer.
2. Skopiuj katalog `plugins/FractionCore/` i bazę danych w inne, bezpieczne miejsce.
3. Do pierwszego pełnego testu użyj czystego katalogu pluginu albo osobnego serwera.
4. Nie testuj rozwiązywania gildii, resetu języka ani migracji na jedynej kopii danych.

### Domyślny koszt założenia gildii

Domyślna konfiguracja wymaga od Gracza A:

- 16 bloków diamentu,
- 8 bloków szmaragdu,
- 4 netherytowych sztabek.

Możesz je wydać operatorowi z konsoli:

```text
give GraczA diamond_block 16
give GraczA emerald_block 8
give GraczA netherite_ingot 4
```

Włącz tryb kreatywny lub ustaw odpowiednie uprawnienia tylko na serwerze testowym. Nie używaj konta w trybie kreatywnym jako jedynego dowodu poprawnego pobierania kosztu — wykonaj właściwy test na trybie przetrwania.

## 2. Kompilacja i testy automatyczne

W katalogu projektu uruchom:

Linux/macOS/Git Bash:

```bash
./gradlew clean build
```

Windows CMD/PowerShell:

```bat
gradlew.bat clean build
```

**Oczekiwany rezultat:**

- `BUILD SUCCESSFUL`,
- wszystkie testy JUnit zakończone bez błędów,
- plik `build/libs/FractionCore-0.0.3.jar` istnieje.

Sam test jednostkowy bez pakowania:

```bash
./gradlew test
```

Jeśli build nie przechodzi, zatrzymaj dalsze testy i zachowaj pełny błąd kompilatora lub testu. Nie instaluj na serwerze JAR z wcześniejszej kompilacji jako substytutu.

## 3. Instalacja i pierwszy start

1. Skopiuj nowy `FractionCore-0.0.3.jar` do `plugins/`.
2. Upewnij się, że w `plugins/` nie ma drugiej kopii FractionCore.
3. Uruchom Paper 1.20.6 z Java 21.
4. Obserwuj konsolę do komunikatu `Done`.

**Oczekiwane logi:**

- `Connected to SQLITE database` przy domyślnej konfiguracji,
- wykonane migracje 1–9 na nowej bazie albo poprawna wersja na istniejącej,
- `Module 'database' enabled`,
- `Module 'lang' enabled`,
- `Module 'guild' enabled`,
- `Module 'cuboid' enabled`,
- `FractionCore enabled successfully`.

**Nie powinno być:**

- `ClassNotFoundException` lub błędu braku sterownika JDBC,
- `SQLException` podczas migracji,
- `NoSuchMethodError`,
- wyjątku podczas rejestracji komend/listenerów,
- wielokrotnej rejestracji tego samego pluginu lub modułu.

Sprawdź wygenerowane pliki:

```text
plugins/FractionCore/config.yml
plugins/FractionCore/lang/pl_PL.yml
plugins/FractionCore/lang/en_US.yml
plugins/FractionCore/modules/guild.yml
plugins/FractionCore/modules/cuboid.yml
plugins/FractionCore/data/database.db
```

Nadaj uprawnienia administratora testowemu Graczowi A z konsoli:

```text
op GraczA
```

## 4. Podstawowe komendy i uprawnienia

Wykonaj jako Gracz A:

```text
/guild
/g
/guild help
/guild help guild
/guild help admin
```

**Oczekiwany rezultat:** wszystkie formy działają, pomoc jest czytelna, nie ma surowych kluczy tłumaczeń ani wyjątków w konsoli.

Sprawdź podpowiedzi TAB dla:

```text
/guild info 
/guild join 
/guild ally 
/guild admin module reload 
```

**Oczekiwany rezultat:** tagi i nazwy modułów podpowiadają się bez zacięcia serwera. Podczas wpisywania nie mogą pojawiać się wyjątki zapytań SQL w konsoli.

Z konsoli serwera spróbuj:

```text
guild home
```

**Oczekiwany rezultat:** komunikat, że komenda jest dostępna tylko dla gracza, a nie wyjątek lub niepowodzenie komendy.

Na koncie bez `op` i bez ręcznie nadanych uprawnień spróbuj:

```text
/guild admin
/guild admin module list
```

**Oczekiwany rezultat:** brak dostępu do administracji. Zwykłe komendy gildii nadal działają zgodnie z domyślnymi uprawnieniami.

## 5. Tworzenie gildii i walidacja

Przenieś Gracza A co najmniej 200 bloków od spawnu świata, poza `world_spawn` i `world_arena`. Wykonaj:

```text
/guild create Alpha ALP
```

**Oczekiwany rezultat:** podgląd nazwy, tagu i kosztu; przedmioty nie powinny jeszcze zniknąć.

Następnie:

```text
/guild create confirm
```

**Oczekiwany rezultat:**

- koszt został pobran dokładnie raz,
- gildia istnieje, Gracz A jest liderem,
- powstał cuboid i domyślny dom gildii,
- jajko oraz pusta przestrzeń wokół niego są widoczne,
- Gracz A został przeniesiony do centrum,
- tag gildii jest widoczny na czacie i nad głową.

Sprawdź:

```text
/guild info
/guild info ALP
```

Spróbuj ponownie założyć gildę tym samym tagiem Graczem B:

```text
/guild create Beta ALP
```

**Oczekiwany rezultat:** informacja o zajętym tagu, brak pobrania kosztu i brak drugiej gildii.

Dodatkowo sprawdź osobno:

- za krótką nazwę i tag,
- niedozwolone znaki,
- brak wymaganych przedmiotów,
- lokalizację zbyt blisko spawnu,
- lokalizację zbyt blisko istniejącego cuboidu,
- ponowne założenie gildii przez gracza, który już do niej należy.

W każdym przypadku oczekiwany jest zrozumiały komunikat i brak częściowego zapisu gildii.

## 6. Zaproszenia i dołączanie

Jako Gracz A:

```text
/guild invite GraczB
```

Jako Gracz B:

```text
/guild join ALP
```

**Oczekiwany rezultat:** B otrzymał zaproszenie, dołączył z rangą rekruta i widzi tag ALP. A otrzymał informację zwrotną.

Sprawdź listę członków i rangi:

```text
/guild info ALP
```

### Odrzucenie zaproszenia

1. Usuń B z gildii przez `/guild kick GraczB` albo użyj kolejnego konta C.
2. Jako A wyślij nowe zaproszenie.
3. Jako zaproszony gracz wykonaj:

```text
/guild invite decline ALP
```

**Oczekiwany rezultat:** zaproszenie zostało usunięte, a `/guild join ALP` nie przyjmuje już tego samego zaproszenia.

### Anulowanie zaproszeń

1. Jako A wyślij zaproszenie do innego gracza.
2. Wykonaj:

```text
/guild invite cancel
```

**Oczekiwany rezultat:** oczekujące zaproszenia gildii zostały anulowane bez lagowania serwera i bez komunikatu wysłanego z wątku `fractioncore-db`.

## 7. Prośby o dołączenie

Gracz B nie może należeć do gildii i nie może mieć aktywnego cooldownu. Jako A włącz prośby:

```text
/guild flag allow-join-requests true
```

Jako B:

```text
/guild join ALP
```

Jako A:

```text
/guild requests
/guild joindecline GraczB
```

**Oczekiwany rezultat:** prośba jest widoczna z nazwą i datą, a odrzucenie usuwa ją. Ponowne `/guild requests` nie pokazuje odrzuconej prośby.

Powtórz prośbę jako B, a następnie jako A:

```text
/guild joinaccept GraczB
```

**Oczekiwany rezultat:**

- B jest online i dołącza do ALP jako rekrut,
- prośba znika,
- tag i cache członkostwa aktualizują się,
- A i B otrzymują właściwe komunikaty.

Sprawdź również `/guild joinaccept` dla gracza bez prośby i dla celu offline. Oczekiwane są błędy domenowe, nie wyjątki.

## 8. Rangi, wyrzucanie i przekazanie lidera

Jako lider A wykonaj kolejno:

```text
/guild promote GraczB Moderator
/guild demote GraczB Rekrut
```

**Oczekiwany rezultat:** zmiana rangi jest widoczna w informacjach i literze rangi członkom gildii. Gracz o niższej randze nie może zarządzać wyższą rangą.

Przetestuj odmowy:

- rekrut próbuje wyrzucić moderatora,
- moderator próbuje wyrzucić lidera,
- gracz próbuje wyrzucić samego siebie.

Następnie jako A:

```text
/guild kick GraczB
```

**Oczekiwany rezultat:** B trafia poza gildię, traci tag, a A widzi potwierdzenie. Zwróć uwagę na cooldown ponownego dołączania opisany w `modules/guild.yml`.

Na osobnym koncie lub po ponownym dodaniu B przetestuj:

```text
/guild leader GraczB
```

**Oczekiwany rezultat:** B jest liderem, A ma poprawnie obniżoną rolę, tylko nowy lider może wykonywać operacje zarezerwowane dla lidera.

Lider nie powinien móc wykonać zwykłego `/guild leave`; powinien najpierw przekazać lidera lub rozwiązać gildię.

## 9. Bany

Jako lider:

```text
/guild ban GraczB testowa blokada
/guild banlist
```

**Oczekiwany rezultat:** lista pokazuje zbanowanego, autora bana, powód i datę bez opóźnień powodowanych zapytaniami podczas renderowania.

Jako B spróbuj ponownie dołączyć do gildii — powinno być odmówione.

Jako lider:

```text
/guild unban GraczB
/guild banlist
```

**Oczekiwany rezultat:** wpis znika, a gracz może ponownie otrzymać zaproszenie zgodnie z pozostałymi regułami.

## 10. Opis, flagi i informacje

Jako lider lub co-lider:

```text
/guild description Testowy opis gildii
/guild flag public true
/guild flag show-home true
/guild flag allow-join-requests true
```

Sprawdź jako członek i jako osoba spoza gildii:

```text
/guild info ALP
```

**Oczekiwany rezultat:** opis i flagi są poprawne, informacje o domu są widoczne tylko zgodnie z `show-home` i członkostwem. Gildia prywatna nie ujawnia informacji osobom nieuprawnionym.

Sprawdź za długi opis, nieznaną flagę i niepoprawną wartość logiczną. Oczekiwane są komunikaty walidacji.

## 11. Dom gildii i teleportacja

Jako uprawniony członek:

```text
/guild sethome
/guild home
```

**Oczekiwany rezultat:** rozpoczyna się odliczanie, animacja działa, a po pięciu sekundach gracz trafia do domu.

Powtórz `/guild home` i podczas odliczania przesuń się o pełny blok:

**Oczekiwany rezultat:** teleport jest anulowany, a gracz otrzymuje komunikat.

Sprawdź także:

- wylogowanie podczas odliczania,
- ponowną próbę podczas cooldownu,
- brak ustawionego domu,
- usunięcie lub niedostępność świata domu.

Nie powinno być teleportacji z wątku `fractiondb`/`fractioncore-db` ani zadania działającego bez końca po wyjściu gracza.

## 12. Druga gildia i relacje

Użyj Gracza B lub trzeciego konta bez gildii. Załóż drugą gildię wystarczająco daleko od ALP:

```text
/guild create Beta BET
/guild create confirm
```

Jako lider ALP:

```text
/guild ally BET
```

Jako lider BET:

```text
/guild allyaccept ALP
/guild relations
```

Jako lider ALP:

```text
/guild relations
```

**Oczekiwany rezultat:** sojusz jest widoczny po obu stronach, nazwy gildii są pobrane poprawnie, a tagi sojusznika mają kolor sojuszu.

Następnie sprawdź:

```text
/guild enemy BET
/guild relations
/guild neutral BET
/guild relations
```

**Oczekiwany rezultat:** relacja i kolory zmieniają się po stronie obu gildii bez restartu. Powtórz dla odrzucenia sojuszu przez `/guild allydecline`.

## 13. Czat, nameplate i wylogowania

1. Gracze A i B należą do różnych gildii — sprawdź wzajemne tagi na czacie.
2. Dodaj gracza do tej samej gildii — litera rangi powinna być widoczna tylko dla członków tej gildii.
3. Zmień relację na sojusz, wroga i neutralną — kolory powinny się odświeżyć.
4. Wyloguj i zaloguj obu graczy.
5. Powtórz wiadomości na czacie i sprawdź tagi nad głowami.

**Oczekiwany rezultat:**

- brak zduplikowanych prefiksów,
- brak surowych znaczników MiniMessage,
- brak zapytania DAO dla każdego odbiorcy wiadomości,
- poprawne odtworzenie cache i tagów po zalogowaniu,
- brak tagów po wyjściu z gildii.

## 14. Flagi i ochrona cuboidu

Jako lider ALP:

```text
/guild cuboidflag
```

**Oczekiwany rezultat:** lista wszystkich flag i wartości bez blokowania głównego wątku.

Dla każdej zmiany sprawdź działanie jako członek, sojusznik i osoba spoza gildii:

```text
/guild cuboidflag BUILD MEMBERS
/guild cuboidflag DESTROY MEMBERS
/guild cuboidflag USE MEMBERS
/guild cuboidflag INTERACT MEMBERS
/guild cuboidflag FRIENDLY_FIRE DENY
```

Testy:

- stawianie i niszczenie bloków wewnątrz i poza cuboidem,
- otwieranie skrzyni, drzwi i używanie przycisków/dźwigni,
- atak członka tej samej gildii przy `FRIENDLY_FIRE DENY`,
- zachowanie dla `ALLOW`, `DENY`, `MEMBERS`, `ALLIES`, `LEADER`.

**Oczekiwany rezultat:** dostęp zgadza się z flagą, odmowa ma komunikat z ograniczeniem powtarzania, a brak cache nie powoduje zapytania SQL w evencie.

### TNT

Wykonaj wyłącznie na pustym terenie testowym:

1. Ustaw `/guild cuboidflag TNT ALLOW`.
2. Wywołaj kontrolowaną eksplozję w cuboidzie.
3. Spróbuj stawiać i niszczyć bloki bezpośrednio po eksplozji.

**Oczekiwany rezultat:** działa domyślny 60-sekundowy cooldown budowania/niszczenia zgodnie z `modules/guild.yml`. Po jego upływie dostęp wraca do reguł flag. Dla `TNT DENY` eksplozja powinna zostać zablokowana.

## 15. Cykl życia modułów

Najpierw zapisz listę:

```text
/guild admin module list
```

### Cuboid

```text
/guild admin module disable cuboid
```

**Oczekiwany rezultat:** ochrona cuboidu przestaje działać, moduł gildii pozostaje aktywny.

```text
/guild admin module enable cuboid
```

**Oczekiwany rezultat:** ochrona działa ponownie dokładnie raz; jedno zdarzenie nie może powodować dwóch komunikatów lub podwójnej reakcji.

### Guild

```text
/guild admin module reload guild
```

**Oczekiwany rezultat:** listenery nie są zduplikowane, tagi i czat działają, cache graczy online odbudowuje się.

```text
/guild admin module disable guild
```

**Oczekiwany rezultat:** moduł cuboid również zostaje wyłączony jako zależny, listenery gildii i cuboidu nie działają.

```text
/guild admin module enable guild
/guild admin module enable cuboid
```

**Oczekiwany rezultat:** funkcje wracają bez restartu i bez podwójnych listenerów.

### Konfiguracja i język

1. Zmień nieszkodliwą wartość, np. tekst wiadomości w kopii języka.
2. Wykonaj `/guild admin lang reload`.
3. Sprawdź nowy tekst.
4. Wykonaj `/guild admin reload` i sprawdź kolejną komendę gildii.

Nie używaj `/guild admin lang reset` na własnych tłumaczeniach bez kopii — komenda je usuwa i generuje pliki od nowa.

## 16. Rozwiązanie testowej gildii

Użyj gildii utworzonej wyłącznie do tego testu. Jako jej lider:

```text
/guild disband
```

Odczekaj chwilę i sprawdź action bar, następnie:

```text
/guild disband confirm
```

**Oczekiwany rezultat:**

- gildia znika,
- członkowie tracą przynależność i tagi,
- cuboid oraz jego dane są usunięte,
- jajko jest usunięte na głównym wątku,
- komunikaty nie są zduplikowane,
- ewentualny zwrot kosztu odpowiada konfiguracji `disband.refund`.

Sprawdź osobno wygaśnięcie potwierdzenia po 60 sekundach oraz brak uprawnień gracza, który nie jest liderem.

## 17. Trwałość danych i restart

1. Utwórz gildię z opisem, domem, relacją i niestandardowymi flagami.
2. Wyloguj i zaloguj graczy.
3. Zatrzymaj serwer przez `stop`.
4. Uruchom go ponownie.
5. Sprawdź `/guild info`, `/guild relations`, `/guild cuboidflag`, czat, nameplate i ochronę.

**Oczekiwany rezultat:** dane są zachowane, migracje nie wykonują się ponownie, cache odbudowuje się, a ochrona działa od razu po zalogowaniu.

## 18. Kontrola wątków i stabilności

Podczas wszystkich testów obserwuj konsolę. Zapisz każdy przypadek:

- `SQLException`,
- `CompletionException` lub `DatabaseTaskException`,
- odwołania do Bukkit API z wątku `fractioncore-db`,
- `IllegalStateException` podczas planowania zadań,
- zduplikowane komunikaty,
- widoczne zacięcia przy TAB, czacie, wejściu gracza, zmianie tagów lub ochronie cuboidu.

Jeśli masz profiler, wykonaj dodatkowo pomiar podczas powtarzania podpowiedzi TAB, czatu i wejść/wyjść graczy. Operacje JDBC nie powinny pojawiać się na głównym wątku serwera.

## 19. Dodatkowe testy baz danych

Po pomyślnym teście SQLite wykonaj osobno dla MySQL i PostgreSQL, jeśli te silniki będą używane produkcyjnie:

1. Utwórz pustą bazę testową i konto z minimalnymi wymaganymi uprawnieniami.
2. Zmień `database.type` i dane połączenia w kopii `config.yml`.
3. Uruchom czysty serwer — migracje 1–9 powinny zakończyć się bez błędów.
4. Powtórz tworzenie gildii, dołączanie, relacje, flagi i restart.
5. Przetestuj również aktualizację istniejącej kopii bazy, po wcześniejszej kopii zapasowej.

Nie umieszczaj prawdziwych haseł w issue, zrzutach ekranu, logach ani repozytorium.

## 20. Lista kontrolna przed zatwierdzeniem

- [ ] `clean build` i testy JUnit przechodzą.
- [ ] Plugin oraz migracje startują bez wyjątków.
- [ ] `/guild` i `/g` działają, a TAB nie blokuje serwera.
- [ ] Tworzenie, zaproszenia, prośby, rangi, bany i dom działają.
- [ ] Relacje i kolory aktualizują się poprawnie.
- [ ] Czat i nameplate przeżywają relog bez duplikatów.
- [ ] Flagi cuboidu respektują członków, sojuszników i obcych.
- [ ] Disable/enable/reload nie duplikuje listenerów.
- [ ] Rozwiązanie usuwa gildię, cuboid i jajko.
- [ ] Restart zachowuje dane i odbudowuje cache.
- [ ] Konsola nie zawiera błędów JDBC ani operacji Bukkit z `fractioncore-db`.
- [ ] Testy MySQL/PostgreSQL zostały wykonane, jeśli te bazy będą używane.

## Jak zgłaszać problem

Dla każdego błędu zapisz:

1. wersję Paper, Javy i FractionCore,
2. silnik bazy danych,
3. dokładną komendę i gracza/rangę/moduł,
4. wynik oczekiwany i rzeczywisty,
5. pełny stack trace z `logs/latest.log`, bez haseł i danych poufnych,
6. informację, czy problem występuje na czystej bazie i czy powtarza się po restarcie.

Najlepszy raport pozwala powtórzyć błąd od czystego startu w kilku ponumerowanych krokach.
