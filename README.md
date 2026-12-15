# Apex: Wspomnienia — v15: pełna siatka Michałowa i centrum Radomia

Realistyczny symulator życia, muzyki i mechaniki. Radom, osiedle **Michałów**, rok **2002**.
Mieszkasz z rodzicami na parterze wieżowca przy **Królewskiej 1**.
Java + LibGDX 1.12.1, Android Studio. Bez Unity i bez C#.

> **Build Android:** GitHub Actions automatycznie wykonuje `:core:test`, `:android:assembleDebug`
> i publikuje artefakt `ApexMemories-debug-apk` po każdym udanym pushu. Artefakty są przechowywane
> przez 14 dni. Pełny test wizualny na emulatorze lub fizycznym telefonie nadal pozostaje do wykonania.
>
> **Rozpakuj do pustego folderu.** Z `core` zniknęły klasy z poprzednich wersji
> (`HomeArea`, `StreetArea`, `AreaManager`, `Doors`) — rozpakowanie na stary folder je zostawi i kompilacja padnie.
> Kopie leżą w `arquivo/`.
>
> **Mapa v15.** Na podstawie dwóch zrzutów mapy od użytkownika i publicznego planu Michałowa powstał
> jeden wektorowy graf ulic, dróg osiedlowych i alejek. Zawiera 37 nazwanych ścieżek i 223 odcinki,
> połączone w jedną sieć, z dojazdem do centrum i Rynku. Ten sam graf zasila świat 3D, minimapę i mapę
> pełnoekranową. Zobacz szczegółowy opis i źródła w [docs/mapa-michalow.md](docs/mapa-michalow.md).
>
> **Uczciwe ograniczenie:** współrzędne są ręcznie zwektoryzowane i skompresowane, a nie zaimportowane z
> surowego GIS/Overpass. Siatka dróg jest kompletna i spójna dla aktualnego obszaru gry, ale dokładne
> georeferencje 1:1, każdy chodnik i wszystkie obrysy budynków wymagają jeszcze danych GIS oraz dalszego
> porównania z archiwalnymi zdjęciami. Wieżowiec gracza pozostaje przy Królewskiej 1. Sklepy są osadzone
> w 2002 r. (Społem, kiosk Ruchu, CPN), a nie odpowiadają dzisiejszym szyldom.


## Poprawka po crashu minimapy (logcat z 15.12.2026)

Gra zamykała się w pierwszej sekundzie z `IllegalStateException: Must call begin(ShapeType.Line)`.
Przyczyna: `Minimap.polygonRect` używał `ShapeRenderer.polygon()`, które działa tylko w trybie Line,
a HUD rysuje minimapę w trybie Filled. Przycięte wielokąty są teraz wypełniane wachlarzem trójkątów
(`Minimap.fanTriangles`), a test `MinimapTest` pilnuje, żeby nie wrócił ten błąd.

## Co poprawione w v15

**Cała siatka drogowa Michałowa i dojazd do centrum.** Stary, konkurencyjny układ prostych odcinków
został usunięty. Jedynym źródłem danych jest teraz `Michalow.ROAD_GRID`: 37 polilinii i 223 odcinki,
podzielone na arterie, ulice zbiorcze, drogi lokalne i ciągi piesze. Odtworzono główne osie:
Warszawską, Piastowską, Królowej Jadwigi, Królewską, Władysława Łokietka, Jana III Sobieskiego,
Stanisława Żółkiewskiego, Mieszka I, Jagiellońską i Józefowską. Dodano łuki i pętle podwórkowe,
łączniki do parku, pływalni, targowiska i szkół oraz połączenie do centrum: Malczewskiego, Kilińskiego,
Wałowa, 25 Czerwca, Reja, Rwańska i Rynek.

**Wspólny rendering mapy.** Świat 3D, minimapa i pełnoekranowy `MapPanel` rysują tę samą geometrię.
Drogi mają klasy nawierzchni, chodniki, pobocza i oznakowanie. Pełnoekranowa mapa pokazuje nazwy
głównych ulic, obrócone bloki, park, pływalnię Delfin, targowisko, szkoły, kościół, Rynek, samochód
i pozycję gracza. Usunięto starą siatkę prostokątnych ulic.

**Testy spójności geometrii.** Testy sprawdzają komplet głównych nazw, jedną połączoną sieć ulic,
zakres węzłów, brak dróg przecinających 40 obrysów bloków, parkingi poza budynkami i prawidłowe
obroty bloków. Szczegóły oraz źródła: [docs/mapa-michalow.md](docs/mapa-michalow.md).

## Co poprawione w v14

**Jesień 2002.** Kampania zaczyna się 23 września 2002. Zmieniono barwy roślinności, trawę, kolory drzew,
dodano animowane opadające liście i sezonowy grading GLSL w post-processingu. Efekty są zgodne z
LibGDX/OpenGL ES, nie z Unity.

**Michałów i centrum Radomia.** Poszerzono granice świata w kierunku centrum, dodano odcinki ulic
prowadzące do stylizowanego Rynku, osobny plac, pierzeje kamienic i ratusz. Rynek ma punkt występów
ulicznych i jest zaznaczony na minimapie.

**Przebudowa podwórek według dwóch nowych zrzutów mapy.** Wnętrza kwartałów nie są już wyłącznie
regularną siatką prostokątów. Dodano łamane odcinki dróg dojazdowych, skośnie ustawione długie bloki,
odrębne trawniki, alejki piesze, żywopłoty oraz parkingi z oznaczonymi stanowiskami. Te same dane
geometrii wykorzystuje minimapa. Testy sprawdzają rozpoznawanie punktów na wewnętrznych łukach dróg i
obróconych obrysów budynków.

**Pływalnia i targowisko Michałowa.** Dodano bryłę krytej pływalni MOSiR Delfin przy Piastowskiej 17,
z przeszkleniami hali, niecką i sześcioma torami, oraz otwarte targowisko osiedlowe z kramami, daszkami,
skrzynkami i oświetleniem. Oba miejsca mają osobne oznaczenia na minimapie. Pływalnia istniała już
przed 2002 rokiem, więc pasuje do czasu akcji.

Mapa nadal jest skompresowana i stylizowana: nie jest jeszcze pełnym importem GIS/OSM w skali 1:1 ani
rekonstrukcją każdego budynku. Główne osie ulic zachowują uproszczone przebiegi, a nowe łuki
odwzorowują przede wszystkim układ podwórek widoczny na przekazanych zrzutach. Wieżowiec gracza
pozostaje przy Królewskiej 1.

**Gitara na Rynku.** Występ uruchamia istniejący interaktywny gryf. Po zagraniu można rozliczyć
30-minutowy koncert; datki zależą od umiejętności, stanu instrumentu, liczby strun i sławy. Wzrasta
umiejętność, nastrój i reputacja, spada energia.

**Piątkowe nocne wyścigi.** Ekipa zbiera się w piątek od 21:00 do północy przy linii startu na
Żółkiewskiego. Jest wpisowe, trzy punkty kontrolne, limit czasu oraz nagroda. Czas gracza porównywany
jest z losowanym wynikiem rywala. To obecnie wyścig na czas z benchmarkiem przeciwnika, nie pełna
symulacja kilku aut AI jadących koło w koło.

**Drzwi auta osobno.** Każde z czterech skrzydeł ma niezależny stan i zawias, a maska i bagażnik mają
własne stany otwarcia. Interakcje są umieszczone przy konkretnym elemencie. Przed zajęciem fotela
otwarte elementy zostają zamknięte.

**Szyby i wnętrze z zewnątrz.** Przednia i tylna szyba zewnętrznego modelu zostały zastąpione cienkimi
taf­lami, a w kabinie dodano widoczne fotele, kanapę i deskę. Zmniejszono krycie szkła i ograniczono
nakładające się bryły. Weryfikacja końcowa wymaga testu z różnych kątów na telefonie, bo kolejność
przezroczystych powierzchni zależy od sterownika GPU.

**Mechanika silnika.** Pod maską można osobno odkręcać mocowania, zdejmować, wymieniać i dokręcać
dziesięć grup części: filtr, świece, gaźnik, rozrząd, pompę wody, chłodnicę, alternator, rozrusznik,
pompę paliwa i filtr oleju. Części są fizycznymi przedmiotami ze sklepu AUTO-CZĘŚCI. Brak lub luźne
mocowanie krytycznego podzespołu blokuje rozruch, a stan montażu wpływa na moc. To fundament pod dalszą
symulację, nie pełny system wszystkich śrub, przewodów, płynów i zależności jak w My Summer Car.

## Co poprawione w v13

**Jazda i skrzynia automatyczna.** Symulacja fizyki pracuje w podkrokach do 1/60 s, dzięki czemu spadki FPS
mniej rozstrajają zachowanie auta. Automat ma konwerter momentu, nie gaśnie na światłach, sam zmienia biegi
i ma osobny wybór D/R na postoju. Hamulec nie przełącza się już wstecznie w gaz. Skrzynia manualna zachowuje
sprzęgło i ręczną zmianę biegów.

**Sklep i plecak.** Produkty można włożyć do koszyka albo położyć bezpośrednio na ladzie. Po zapłacie
powstaje fizyczna torba. Jej rozpakowanie jest atomowe: jeśli plecak nie mieści całego zakupu, nic nie
znika z torby. Towaru sklepowego nie da się bezpłatnie schować do plecaka zwykłą akcją.

**Kradzież i konsekwencje.** Próba wyniesienia sklepowego produktu bez koszyka ma bazową szansę wykrycia
14%, rosnącą wraz z podejrzeniem do maksymalnie 62%. Udana kradzież trafia do ekwipunku. Przy wykryciu
towar przepada, gracz odbywa tydzień kary w czasie gry, płaci grzywnę, a zapis pamięta liczbę prób i zatrzymań.
Na tym etapie policja jest zdarzeniem systemowym, bez osobnego patrolującego radiowozu i wnętrza celi.

**Królewska 1.** Dodano kolizje brakujących ścian klatki i mieszkania, poprawiono przesuwanie postaci przy
narożnikach i dodano możliwość wchodzenia po niskich stopniach. Klatka prowadzi na dwa dostępne piętra
z podstawowym wyposażeniem i czterema sąsiadami (Jadwiga, Marian, Teresa i Wacek), z którymi można rozmawiać.
To rozbudowa klatki i kilku mieszkań, a nie pełne umeblowanie wszystkich jedenastu kondygnacji.

**Testy regresyjne i automatyczna kompilacja.** Testy obejmują materiał szyb, stan auta, automat, plecak,
kradzież, kolizje ścian i wspinanie po kolejnych stopniach. CI wykonuje `:core:test` i buduje
`:android:assembleDebug`. Lokalnie: `gradle --no-daemon :core:test :android:assembleDebug`
(JDK 17, Android SDK 34).

## Co poprawione w v12

**Przednia szyba naprawdę przepuszcza obraz.** Wnętrze Poloneza miało wcześniej pełną, nieprzezroczystą
bryłę w miejscu przedniej szyby. Zastąpiłem ją osobnym panelem szkła i przeniosłem przednią, boczne
oraz tylną szyby kabiny na wspólny materiał alfa. Ten sam materiał obsługuje szyby zewnętrznego modelu
auta; krycie wynosi 0,26, więc szkło nie zasłania widoku z fotela kierowcy.

**Stan auta jest odporniejszy na błędny dystans.** `CarState.wear` ignoruje dystanse ujemne,
zerowe, nieskończone i NaN. Poziom oleju jest ograniczony do przedziału 0–1, aby wadliwe dane
nie cofały przebiegu ani nie podbijały stanu ponad maksimum.

**Testy regresyjne i automatyczna kompilacja.** `core/src/test` sprawdza materiał szyb, blending,
zużycie auta, przebieg i obsługę błędnych dystansów. GitHub Actions uruchamia `:core:test`
oraz buduje `:android:assembleDebug` przy każdym pushu i pull requeście.
Lokalnie: `gradle --no-daemon :core:test :android:assembleDebug` (JDK 17, Android SDK 34).

## Uruchomienie
1. Rozpakuj zip do **pustego** folderu, otwórz go w Android Studio, poczekaj na synchronizację Gradle.
2. `Settings → Build Tools → Gradle → Gradle JDK: 17` (jbr-17). Gradle 8.2 nie działa z JDK 25.
3. Telefon: debugowanie USB → ▶ Run dla modułu `android`.
4. Polskie litery: wrzuć dowolny plik TTF jako `assets/fonts/main.ttf`.

## Sterowanie
**Pieszo:** lewy kciuk — ruch, prawa strona ekranu — rozglądanie, okrągły przycisk — AKCJA / WEŹ / ODŁÓŻ.
Obok: DO KOSZYKA, DO PLECAKA, ODŁÓŻ. Prawy górny róg: PLECAK, TEL, MAPA, DZIENNIK, MENU.

**W samochodzie:** lewy kciuk — kierownica (lewo/prawo), po prawej duże pedały **GAZ** i **HAMULEC**,
nad nimi ODPAL/ZGAŚ, BIEG +/−, SKRZYNIA (auto/ręczna) i RĘCZNY (hamulec ręczny, trzymasz).
W automacie przycisk **R/D** zmienia kierunek dopiero po zatrzymaniu. Okrągły przycisk — WYSIĄDŹ.
Na tablicy prawdziwe zegary: obrotomierz, prędkościomierz, paliwo, temperatura, bieg i lampki kontrolne.

**Gryf (trzymasz telefon jak gryf):** strony ekranu to gryf. Lewy kciuk dociska progi, prawy pasek szarpie struny.

## Gra na gitarze — gryf na ekranie
Stół roboczy w twoim pokoju → **GRAJ NA GITARZE**. Gryf zajmuje cały ekran: struny poziomo
(u góry cienka e, u dołu grube E), progi pionowo, zerowy po lewej, pasek szarpania po prawej, pasek
wyciszania po lewej. Każdy palec liczy się osobno, więc da się zagrać naprawdę:

| Technika | Jak |
|---|---|
| pojedyncza nuta | dociśnij próg, dotknij struny w pasku szarpania |
| akord | dociśnij chwyt, **przeciągnij** palcem po pasku szarpania (albo AKORD ∨ / ∧) |
| **hammer-on** | gdy struna brzmi, dociśnij wyższy próg — bez szarpnięcia |
| **pull-off** | gdy struna brzmi, puść palec — dźwięk spada na niższy próg albo pustą strunę |
| **slajd** | przesuń dociśnięty palec w bok po gryfie |
| **bend i vibrato** | przesuń palec w górę/dół — struna podciąga się do dwóch półtonów |
| **palm mute** | przycisk TŁUMIENIE albo pasek z lewej (wycisza strunę dotknięciem) |

Dźwięk jest **syntezowany na żywo** (`audio/LiveGuitar`): sześć niezależnych strun, model struny
szarpanej z ułamkowym opóźnieniem, dlatego wysokość da się płynnie przeciągać. Brzmienie zależy od
stanu gitary: nierówne progi brzęczą, zimne luty buczą 50 Hz, zużyte gniazdo szumi, zła intonacja fałszuje.
Przycisk PRZESTER daje crunch i distortion. Jest tryb dla leworęcznych.

**Cztery tryby:**
- **SWOBODA** — po prostu grasz; granie podnosi umiejętność szybciej niż ćwiczenie z nut, ale je czas i siły.
- **CHWYTY** — gra pokazuje chwyt (podświetla progi na gryfie), ty go układasz i brzdąkasz; seria 8 chwytów, wynik, trudność rośnie z umiejętnością.
- **RYTM** — nuty nadlatują do żółtej linii, trafiasz je właściwą struną i progiem; pentatonika a-moll, trzy tempa, liczona celność.
- **NAGRYWANIE** — zapisuje **co faktycznie zagrałeś** (czas, struna, próg, technika) jako riff. Riff można odtworzyć,
  a przy biurku zbudować z niego utwór — takie utwory są lepsze i dają bonus na koncertach.

## Co poprawione w v11

**Szyby są przezroczyste, a z fotela widać drogę.** Dwie przyczyny. Materiał szyb nie miał
`BlendingAttribute`, więc był pełny jak blacha. Druga, ważniejsza: siedząc w środku gra rysowała
także karoserię, a kamera jest w jej wnętrzu — patrzyłeś w podszewkę własnego auta. Teraz przy
jazdie karoseria nie jest rysowana (zostaje model wnętrza), a szyby mają przezroczystość 0,42
z odblaskiem.

**Dziury nad drzwiami załatane.** Ściany mają 3 m, otwór drzwiowy 2,05 m, a nadproża nikt nie
stawiał — nad każdymi drzwiami w mieszkaniu była szpara na wylot. Nadproże dokłada się teraz samo
w `doorAlongZ`/`doorAlongX`, więc nie da się dodać drzwi i zapomnieć o nim.

**Skalowanie gryfu.** Dwa osobne problemy wymagają dwóch osobnych regulacji, więc są dwie:
*STRUNY −/+* pokazuje 3 do 6 strun naraz (przy trzech odstęp jest dwa razy większy, więc palce
mieszczą się na sąsiednich strunach na jednym progu), a strzałki obok przesuwają okienko po gryfie,
żeby dosięgnąć każdej struny. Osobno działa *próg −/+* (4–9 progów) i *SCHOWAJ PASEK*, po którym
gryf dostaje cały ekran.

**Bending.** Wysokość i czas wybrzmiewania nadążają teraz za podciąganiem w każdej próbce, a nie
dopiero na końcu ruchu. Przy szybkim bendzie interpolacja linii opóźniającej gubi energię i dźwięk
siadał — pętla dostaje dopłatę proporcjonalną do prędkości podciągania (nowa struna trzyma lepiej
niż zużyta). Próg reakcji zszedł z 0,02 na 0,004 półtonu, a glide z 28 na 13 ms, więc bend jest
ciągły, nie skokowy. Zasięg liczy się od wysokości ekranu, nie od odstępu strun, i ma własną
regulację czułości (przycisk *BEND*).

**Wzmacniacz ma zapas.** Krzywa gainu jest kwadratowa: na dole gałki kanał zostaje czysty, a na
górze stopnie lampowe dochodzą do ×11 zamiast ×4,2. Końcówka mocy i wyjście też podniesione.

**Nowa mechanika: struny pękają.** Podciąganie powyżej 1,2 półtonu przeciąga strunę przez siodełko —
strój ucieka na minus, a na zużytej strunie narasta zmęczenie. Po przekroczeniu granicy struna pęka,
gra mówi która, i trzeba założyć nową na stole roboczym.

**Na start brakuje tylko struny B.** Wcześniej brakowało trzech (A, G, B). Reszta jest założona,
stara i rozstrojona.

**Wczesna jesień zamiast śniegu.** Ziemia nie była śniegiem — to trawa z barwieniem 0,86/0,93/0,80,
czyli prawie białym, więc wyglądała jak zaspa. Tekstura trawy jest przerobiona na przyschniętą,
z rudymi kępami i opadłymi liśćmi, barwienie zeszło do 0,58/0,56/0,40. Przy każdej jezdni doszło
szare, ubite pobocze, a trawa zaczyna się dalej. Data startu to 2 września 2002 (też poniedziałek,
więc dni tygodnia się nie rozjechały).

**Przycisk wysiadania nie jest już pod pedałami.** Okrągły przycisk akcji siedzi w prawym dolnym
rogu, dokładnie tam, gdzie gaz i hamulec. W aucie jest teraz wygaszony, a *WYSIĄDŹ* stoi na początku
kolumny sterowania autem, razem z resztą.

## Co poprawione w v10
Cztery osobne błędy w stawianiu samochodów, wszystkie policzone na współrzędnych bryła po bryle.

**Auto gracza startowało w wieżowcu.** Domyślna pozycja (x 26, z 7,2) wypadała w bryle Królewskiej 1,
która zajmuje x 6–30 i z 7–21 — auto stało 20 cm za elewacją. Przeniesione do zatoczki przed klatką
(x 46, z 9,6), czyli w lukę zostawioną w rzędzie zaparkowanych aut. Stare zapisy z autem w bryle
wieżowca są naprawiane przy wczytaniu.

**Auto z warsztatu lądowało w garażu.** `doorZ(GARAGE) − 4` szło od elewacji W GŁĄB budynku, bo garaż
stoi po północnej stronie Żółkiewskiego (side = −1). Nowa metoda `WorldArea.parkZ(id, dist)` liczy
odsunięcie od elewacji zawsze w stronę ulicy, niezależnie od tego, z której strony stoi budynek.

**Trzy zaparkowane auta stały w sklepach** przy Królowej Jadwigi (Rock-Pol, elektryczny, lombard).
Rząd parkował na z = −82, a elewacje tych sklepów są na z = −81. Rząd przesunięty na z = −78,5,
czyli między krawędź jezdni a elewację.

**Osiem aut na uliczce dojazdowej stało jedno w drugim.** Odstęp wynosił 3,4 m przy długości auta 4,3 m.
Teraz 5,6 m.

Dodatkowo `parkedCar()` sam odrzuca miejsce, które wchodzi w budynek, w blok albo w inne auto —
ten błąd nie wróci przy dodawaniu nowych parkingów. `nearBuilding()` liczył tylko głębokość od frontu
i mylił się dla budynków po północnej stronie ulicy; teraz bierze całą bryłę.

## Co poprawione w v9
**Wzmacniacz naprawdę gra.** Prawdziwa przyczyna ciszy: okno gry na gitarze tworzyło dźwięk raz, w konstruktorze,
a zamknięcie okna go wyłączało. Wejście w SPRZĘT zamykało okno gry, więc po powrocie gitara milczała i nie
reagowała na żadne ustawienia. Teraz dźwięk powstaje przy każdym otwarciu okna (`Panel.onOpen`), w oknach
gry, SPRZĘT i magnetofonu. Dodatkowo na pasku przy gryfie są **GAIN −/+** i **GŁOŚNOŚĆ −/+** oraz przełączniki kostek —
zmiany słychać od razu, bez wychodzenia z gry.

**Magnetofon nie blokuje drzwi.** Stolik stał w przejściu do pokoju gracza. Przesunięty pod zachodnią ścianę pokoju.

**Gryf jak wcześniej.** Wróciły proporcje: 6 widocznych progów i szeroki pasek szarpania. Trzy rzędy przycisków
zastąpił jeden wąski, przewijany pasek, więc gryf ma niemal cały ekran. Barré nie psuje już pojedynczych nut:
palec musi wyjechać wyraźnie poza swoją strunę (ponad 1,15 jej wysokości), żeby docisnąć sąsiednie. Podciąganie
(bend) mieści się w obrębie jednej struny.

## Co poprawione w v8
**Wzmacniacz gra.** Dwa błędy naraz: w starym zapisie `rig.ampId` było puste, więc gitara szła prosto
do ciszy (teraz każdy wczytany zapis dostaje stary combo), a stopnie lampowe miały wzmocnienie
rzędu ×16 — czysty kanał od razu charczał. Przedwzmacniacz jest przeliczony tak, że **czysty jest
czysty**, crunch pojawia się od połowy gałki gain, a wysoki gain dopiero na głowach z trzema stopniami.
Pasek przy gryfie pokazuje teraz, co brzmi i **przez co gra** („G barré III → przez: Bies 30”).

**Ekran się nie obraca.** Gra ma na stałe orientację poziomą (`screenOrientation="landscape"`).
Kiedy przechylasz telefon, żeby trzymać go jak gryf, obraz zostaje na miejscu.

**Gryf dotyka krawędzi ekranu.** Okno gry na gitarze nie ma już ramy ani paska tytułu: struny biegną
do samego brzegu, a sterowanie zmieściło się w wąskim pasku po drugiej stronie. Przyciskiem
**GRYF: GÓRA / DÓŁ** przerzucasz gryf na tę krawędź, nad którą masz palce — domyślnie górną, bo tak
wypada, gdy telefon trzyma się jak szyjkę. Doszły przyciski **+ / −** od liczby widocznych progów
(4–9), więc pola pod palce są tak duże, jak chcesz.

**Barré jednym palcem.** Nie da się dotknąć sześciu punktów jednym palcem, więc gryf rozumie gest:
**przeciągnij palec w poprzek strun na tym samym progu**, a dociśnie je wszystkie po drodze — dokładnie
tak, jak kładzie się palec wskazujący na prawdziwej gitarze. Taki chwyt przesuwa się potem w bok
całością (slajd barré) i podciąga się razem (bend). Jest też przycisk **BARRÉ n**, który kładzie
poprzeczkę na całym progu jednym dotknięciem.

**Rozpoznawanie akordów po dźwiękach.** Gra nie porównuje już układu z listą gotowych chwytów, tylko
liczy, co faktycznie brzmi: zbiera klasy dźwięków, szuka pasującej budowy i podaje nazwę. Dzięki temu
rozpoznaje **każdy barré w dowolnym miejscu gryfu** (kształt E na III progu = G), akordy durowe, molowe,
5, 7, m7, maj7, 6, m6, sus2, sus4, dim, aug, add9 i 9, **przewroty** (nazwa z basem po ukośniku,
np. C/E) oraz dopisuje „barré III”, gdy trzymasz poprzeczkę.

**Magnetofon i prawdziwe MIDI.** Na stoliku w twoim pokoju stoi magnetofon. Zbiera wszystko, co nagrasz
na gryfie (tryb NAGRYWANIE zapisuje czas, strunę, próg i technikę), pozwala odsłuchać nagranie przez
aktualny zestaw i **zapisać je jako plik `.mid`** — prawdziwy Standard MIDI File z tempem, nutami
i długościami, który otworzysz w dowolnym programie muzycznym. Obok zapisuje się **tabulatura `.txt`**
z oznaczeniami `h` (hammer-on) i `p` (pull-off). Pliki lądują w `ApexWspomnienia/` na pamięci telefonu,
a gdy system na to nie pozwala — w katalogu gry; ścieżka pokazuje się po zapisie.

## Co poprawione w v7
**Modele zamiast klocków.** Wszystko, na co patrzysz z bliska, jest teraz złożone z brył o prawdziwych
proporcjach — skosy, walce i kule, nie prostopadłościany:
- **Polonez Caro 1.6** z wymiarów katalogowych: 4,27 × 1,65 × 1,40 m, rozstaw osi 2,51 m. Klinowa
  sylwetka, opadająca maska, mocno pochylona szyba, krótka klapa fastbacka, czarne zderzaki i listwy
  boczne, prostokątne reflektory z kierunkowskazami, wysokie lampy tylne, lusterka, klamki, wycieraczki,
  nadkola, opony jako walce z felgami. Wnętrze: deska z tunelem, zegary, fotele z zagłówkami, drążek
  z gałką, hamulec ręczny, lusterko wsteczne.
- **Ludzie**: głowa (kula), tułów, ręce i nogi z walców, buty — i **nogi chodzą**, bo kończyny są
  osobnymi węzłami modelu, które wahają się z prędkością marszu.
- **Drzewa** z pnia-walca i dwóch kul korony, **latarnie** ze słupa, wysięgnika i klosza. Modele są
  współdzielone, więc dwieście drzew kosztuje tyle co jedno.

**Zakładanie struny po ludzku.** Minigra jest przepisana: kręcisz kluczem **palcem po okręgu albo
przyciskiem KRĘĆ** (ćwierć obrotu na dotknięcie), pierwszy obrót wybiera luz, a potem struna rośnie
w strój — widać to na wskazówce stroika, nie na abstrakcyjnym „napięciu”. Struna **nie pęka od szybkiego
kręcenia**, tylko gdy przeciągniesz ją kilka półtonów ponad strój. Jest przycisk POPUŚĆ. Dwa–trzy zwoje
trzymają najlepiej, a struna zostaje tam, gdzie ją dokręciłeś.

**Wzmacniacz działa od pierwszej minuty.** W kącie pokoju stoi **stary combo po kuzynie** (Lider 15) —
masz go od początku i gitara od razu przez niego gra. Stół roboczy i gryf pokazują w nagłówku,
**przez co aktualnie grasz** („Grom Twin → przez: Bies 30”), a przycisk SPRZĘT jest i na stole, i przy gryfie.

**Mapa na żywo i nawigacja.** W rogu ekranu rysuje się mapka z ulicami, blokami, miejscami, twoim autem
i celem — z tych samych danych co świat. W planie osiedla każde miejsce ma przycisk **Prowadź**: nad mapką
pojawia się wtedy nazwa, odległość w metrach i podpowiedź „prosto / w prawo / w lewo / zawróć”
liczona względem tego, w którą stronę patrzysz.

**Osiedle bliżej siebie.** Świat skurczył się z 700 × 525 m do **422 × 340 m** i zrobił gęstszy.
Pawilon ze **Społem i kioskiem Ruchu stoi po drugiej stronie Królewskiej, 55 m od klatki**;
Rock-Pol 132 m, lutnik 124 m, warsztat 140 m. Tylko skup złomu jest daleko (300 m) — tam się jeździ.
Układ ulic i nazwy zostały te z planu OSM; sprawdzone skryptem: 61 obiektów, zero nachodzeń,
żaden budynek nie stoi na jezdni.

**Jazda.** Przy małej prędkości auto skręca tak, jak stoją koła (model kinematyczny zamiast poślizgowego) —
da się zaparkować i zawrócić między blokami. W automacie **przytrzymany hamulec na postoju wrzuca wsteczny**,
a gaz wraca na jedynkę; na wstecznym pedały zamieniają się rolami. Silnik gaśnie tylko wtedy, gdy naprawdę
zdusisz go hamulcem na biegu, a nie przy każdym ruszaniu. Doszedł bieg jałowy, więc auto lekko pełznie na jedynce.

**Olej i serwis.** Polonez ma teraz **olej** (na starcie czarny, 9 200 km od wymiany). Stary olej
**przyspiesza zużycie silnika nawet o 160%**, zapala lampkę na desce i jest widoczny pod maską.
Wymienisz go sam (klucze + olej z Auto-Części, 30 min) albo u Zdzisława z filtrem (65 zł, 1 h).
Narzędziami taty wychodzi o dziesięć procent gorzej — tak jak reszta roboty.

## Dźwięk gitary: cały tor sygnału
Dźwięk nie jest już jednym modelem struny z przesterem na końcu. Sygnał idzie dokładnie tak, jak idzie naprawdę,
i wszystko liczy się na żywo przy **44,1 kHz** w osobnym wątku (`audio/`):

**struna → przetwornik → potencjometry → kabel → kostki → przedwzmacniacz → wzmacniacz → kolumna**

- **Struna** (`GuitarVoice`): rozszerzony model struny szarpanej z ułamkowym opóźnieniem i filtrem w pętli,
  którego opóźnienie fazowe jest skompensowane — dlatego **strój jest czysty**, a nie „mniej więcej”.
  Słychać **miejsce uderzenia kostki** (grzebień: przy mostku ostro, nad gryfem miękko) i **zużycie struny**
  (zardzewiała jest matowa i krócej wybrzmiewa). Czas wybrzmiewania liczy się z T60, więc sustain zależy od gitary.
- **Przetwornik**: drugi odczyt struny w miejscu, w którym stoi przetwornik — stąd prawdziwa różnica między
  mostkowym a szyjkowym. Humbucker jest grubszy i ciemniejszy, single jaśniejszy i bardziej podatny na buczenie.
  Wysokość przetwornika (ustawiasz ją przy stole) to realny poziom sygnału.
- **Kostki** (`Pedals`): **GOLD DRIVE** (miękki przester, obcina dół przed lampami, podbija środek),
  **METAL BOX** (dystorsja z **parametrycznym środkiem** — ten sam pomysł co w zielonej kostce metalowej z epoki:
  gałki dystorsja / bas / góra / środek / częstotliwość środka / poziom), **CHORUS** (dwa modulowane opóźnienia),
  **DELAY** (powtórki gasną i ciemnieją jak na taśmie), **POGŁOS** (Schroeder) i **BRAMKA SZUMÓW**.
  Kolejność na podłodze ma znaczenie i można ją przestawiać.
- **Wzmacniacz** (`AmpSim`): jeden do trzech stopni lampowych z asymetrycznym obcinaniem i kondensatorami
  międzystopniowymi, bierna korekcja (bas, środek, góra, presence), końcówka mocy z **zapadaniem zasilania**
  i model kolumny. Stopnie obcinające liczą się **dwukrotnie gęściej**, żeby przester nie brudził aliasingiem
  (da się to wyłączyć na słabszym telefonie).
- **Kolumna**: filtry odpowiadające 1×12 otwartej, 2×12 i 4×12 — inny dół, inna góra, inne podbicie w okolicy 2 kHz.
- Bez wzmacniacza słychać same struny, cicho. To nie jest błąd — to gitara elektryczna bez pieca.
- Ten sam model liczy też dźwięki przy stole roboczym (strojenie, „posłuchaj”) i akordy w utworach.

## Sprzęt do kupienia (Rock-Pol, Królowej Jadwigi)
Druga lada w sklepie muzycznym. Kupujesz, a sprzęt ląduje **w kartonie na ladzie** — i to ty go niesiesz
do auta, wieziesz i rozpakowujesz w kącie ze sprzętem w swoim pokoju. Kolumna 4×12 waży 36 kg i naprawdę
spowalnia chodzenie.

| Rodzaj | Co jest na półce |
|---|---|
| Gitary | Opal Classic (450 zł), Kometa S-500 (980), Wilk Superstrat (1 650), Grom Twin (2 400), Tur Custom (4 200) |
| Przedwzmacniacze | Tubus V1 lampowy (1 300), Rack 9 do szafy (2 200) |
| Wzmacniacze | Lider 15 combo (420), Bies 30 combo (1 150), Żubr 50 głowa (2 600), Ryś 100 głowa (4 900) |
| Kolumny | 1×12 otwarta (700), 2×12 (1 400), 4×12 (2 300) |
| Kostki | GOLD DRIVE (320), METAL BOX (290), CHORUS (260), DELAY (420), POGŁOS (380), bramka (230) |

Każda gitara ma własną jasność, typ przetworników, sustain i kolor — i **własny stan techniczny**, bo każdą
ustawiasz i naprawiasz osobno. Możesz mieć kilka i przekładać je w kącie ze sprzętem.

## Kąt ze sprzętem w twoim pokoju
W pokoju stoi wzmacniacz z kolumną i deska z kostkami. Panel **SPRZĘT** (także ze stołu roboczego i z gryfu):
- wybór wzmacniacza, kolumny i przedwzmacniacza spośród tego, co masz,
- gałki gain, bas, środek, góra, presence, master, wybór przetwornika i głośność gitary,
- kostki: dodaj na podłogę, włącz/wyłącz, **przestaw kolejność**, ustaw każdą gałkę,
- **POSŁUCHAJ** gra akord przez aktualny zestaw, żeby słyszeć, co zmieniasz,
- przy gryfie kostki są pod nogą: włączasz i wyłączasz je w trakcie grania.

Klasa toru sygnału liczy się na koncertach — pożyczony piec słychać, własny dobry zestaw też.

## Skrzynka z narzędziami taty
W domowym schowku stoi skrzynka taty (9 kg, można ją zabrać ze sobą). Są w niej wkrętaki, imbusy, klucze
płaskie, drut z opaskami, taśma, lutownica i podnośnik. Jeśli **nie masz własnego** narzędzia, gra sięga po jego —
ale **szansa na dobrą robotę spada o dziesięć procent** i gra o tym mówi za każdym razem:
przy regulacji gryfu, mostka, przetworników i intonacji, przy lutowaniu, przy wymianie kluczy, a przy aucie
o dziesięć punktów rośnie ryzyko błędu montażu. Własne narzędzia nie są ozdobą.

Na start masz też **nowy komplet strun** w plecaku — wystarczy usiąść do stołu.

## Lutnictwo — prawdziwe czynności, nie przyciski
Każda robota to osobna minigra, a jej wynik wchodzi wprost w stan gitary:

- **Zakładanie struny** — kręcisz kluczem palcem po okręgu. 2–3 zwoje trzymają; jeden zsuwa się i struna
  opada ze stroju; sześć robi kłębek. Przy napiętej strunie szybki ruch ją urywa (zużywa komplet).
- **Lutowanie** — dociskasz grot do punktu i patrzysz na temperaturę. Za zimno = matowy zimny lut,
  w zielonym okienku cyna płynie, za długo = spalona ścieżka.
- **Szlifowanie progów** — pilnik leży na najwyższych progach i tylko je zbiera. Równasz słupki do zera,
  ale każde przejście zabiera materiał: przesada = progi do wymiany.
- **Regulacja gryfu / mostka / przetworników / intonacji** — suwak to śruba, wskazówka ma stanąć na zerze.
  Ze **szczelinomierzem** i **suwmiarką** (nowe narzędzia w sklepie żelaznym) widzisz liczby; bez nich wskazówka drga.
  Przy intonacji można szarpnąć strunę i posłuchać.
- **Lakierowanie / polerowanie** — prowadzisz puszkę po korpusie równym ruchem; za szybko zostają gołe
  miejsca, postój w jednym punkcie robi zaciek.

## Fizyka jazdy i wnętrze samochodu
`vehicles/CarController` to model rowerowy z poślizgiem opon:
- krzywa momentu silnika, obroty, **pięciobiegowa skrzynia** + wsteczny, sprzęgło, hamowanie silnikiem,
  automat albo zmiana ręczna, **gaśnięcie** przy puszczonym gazie na biegu, przekręcanie silnika,
- **poślizg boczny** z kątów znoszenia (przód/tył osobno) — przy deszczu i zdartych oponach tył wychodzi,
- **przeniesienie masy** przy hamowaniu i przyspieszaniu zmienia nacisk na osie i przyczepność,
- **blokowanie kół** (w polonezie z 2002 r. nie ma ABS) — na HUD miga „KOŁA BLOKUJĄ”,
- hamulec ręczny odbiera przyczepność tyłowi, przegrzewanie silnika, zużycie opon od poślizgów,
  klocków od hamowania, sprzęgła od ruszania,
- **wnętrze z fotela kierowcy**: tablica, słupki, drzwi, fotele, drążek, lusterko i kierownica, która
  kręci się razem ze sterowaniem; kamera siedzi na lewym fotelu, a złe zawieszenie trzęsie obrazem.

## Grafika
- **Shader obrazu** (`render/PostFx`): scena idzie do bufora, a potem przez własny shader — poświata
  jasnych miejsc, barwienie pod porę dnia, winieta, ziarno, większy kontrast i połysk w deszczu.
  Gdy shader albo bufor nie wstaną na telefonie, gra rysuje normalnie i nic się nie psuje.
  Własny shader: `assets/shaders/post.frag`.
- **Cienie**: osobne przejście z punktu widzenia słońca (mapa cieni 1024×1024), wyłączane na jakości „Niska”.
- Niebo z gradientem i horyzontem, słońce wędrujące po niebie, księżyc, gwiazdy, mgła, deszcz
  (zmienia światło, niebo, dźwięk i przyczepność), miękkie cienie pod autami, ludźmi i drzewami.
- Tekstury powstają w kodzie (asfalt, chodnik z płyt, cegła, płyta bloku z oknami, witryny, deski,
  kafelki, tapety, trawa, blacha, beton, linoleum, dywan, ziemia) — **każdą podmienisz** plikiem PNG
  w `assets/textures/`. Szyldy sklepów są rysowane z napisów.
- Modele: samochód z szybami i światłami, człowiek, wnętrze auta. **Każdy podmienisz** własnym
  plikiem w `assets/models/` (patrz README tam) — `.g3db`/`.g3dj` działa od razu, `.glb` po odkomentowaniu
  jednej linii w `core/build.gradle`. Darmowe i ładne: Kenney.nl, Quaternius, Poly Pizza, ambientCG (CC0).

## Osiedle Michałów — z prawdziwego planu
Świat ~700 × 525 m, jeden ciągły, **bez ekranów ładowania**. Plan w pliku `plan-osiedla-michalow.png`.
Ulice i ich nazwy są z planu OSM, który dałeś:

- **Królewska** — twoja ulica. Biegnie ze wschodu na zachód od Władysława Łokietka i **skręca na południe**,
  dokładnie jak w rzeczywistości. Numery po obu stronach: 1 (ty), 2, 3, 4, 5, 6, 7, 8, 9.
- **Królowej Jadwigi** — główna oś osiedla, z pawilonem handlowym, przystankiem, budką telefoniczną
  i dwoma **wieżowcami 25 i 27**.
- **Park Michałów** ze stawem i ławkami, na północ od Królowej Jadwigi.
- **Kościół** z wieżą między Królowej Jadwigi a Królewską.
- **PSP nr 3 im. Jana Długosza** (południe, przy zakręcie Królewskiej) i **PSP nr 30 im. Królowej Jadwigi**
  (północ), obie z boiskiem asfaltowym.
- Dalej: **Piastowska**, **Jagiellońska**, **Jana III Sobieskiego**, **Stanisława Żółkiewskiego** (dwujezdniowa),
  **Mieszka I**, **Józefowska**, **Warszawska** z **rondem**, rzeka **Mleczna** na zachodnim skraju,
  uliczki dojazdowe za blokami.
- **Królewska 1**: wieżowiec, jedenaście pięter, balkony na elewacji, numer nad wejściem. Mieszkasz na parterze:
  klatka ze skrzynkami na listy i schodami, potem mieszkanie rodziców — przedpokój, łazienka z prysznicem,
  kuchnia (lodówka = schowek), pokój dzienny z telewizorem kineskopowym, sypialnia rodziców i twój pokój
  (łóżko, biurko do pisania piosenek, stół roboczy z gitarą). Od podwórza **trzepak**, piaskownica, śmietnik, ławki.
- 36 bloków z balkonami i numerami, **blaszane garaże**, **kotłownia z kominem**, plac zabaw, zatoczki parkingowe,
  zaparkowane auta, kałuże, latarnie, ławki i kosze.
- Miejsca, do których się wchodzi (16): Społem, Kiosk Ruchu, Rock-Pol, Radiotechnika, Lombard i Dom Kultury
  przy Królowej Jadwigi; Bar Pod Kogutem przy Królewskiej; sklep żelazny i klub Rockowisko przy Jagiellońskiej;
  lutnik i ślusarz-stolarz przy Sobieskiego; Auto-Części, warsztat, hurtownia i skup złomu przy Żółkiewskiego;
  stacja **CPN** przy Żółkiewskiego od zachodu.
- Ruch uliczny na Królowej Jadwigi, Żółkiewskiego, Królewskiej i Mieszka I (hamuje przed twoim autem),
  dziesięcioro przechodniów na chodnikach.
- Wnętrza wczytują się przy podejściu (~55 m) i zwalniają z daleka (~100 m); mieszkanie jest zawsze gotowe.
- **MAPA** w grze rysuje ten sam plan z tych samych danych, z nazwami ulic — zgadza się co do metra.

## Reszta gry
Rodzice z harmonogramem (mama cały dzień, tata po 15:00; obiad 13–20, wkład 100 zł/30 dni, pożyczka od taty),
10 postaci z charakterem i gustem muzycznym, relacje, warsztaty znajomych, zespół (próby, kłótnie, odejścia),
koncerty z minigrą rytmu, fizyczne zakupy (półka → koszyk → kasa → torba → bagażnik → dom), trzy drogi
naprawy auta (druciarstwo / samodzielnie / mechanik), praca w magazynie, lombard, złomowisko,
**dziennik z 16 zadaniami** od „Pierwsze struny” po „Legendę Michałowa”, zdarzenia losowe, zapis z pozycją.

## Znane ograniczenia
- Modele są budowane w kodzie z brył: czytają się dobrze z kilku metrów, ale to nie są skanowane siatki.
  Własny `.glb` (samochód, człowiek, wnętrze, przedmioty) nadal podmienia je bez zmiany kodu.
- Brak animacji szkieletowych i nagranych sampli; wszystko, co słyszysz, liczy się w czasie rzeczywistym.
- Nazwy sprzętu i kostek są wymyślone — to modele brzmienia, nie licencjonowane produkty.
- Wyżej w bloku nie wejdziesz (schody są dekoracją), sąsiedzi nie mają mieszkań.
- Kolizje to prostopadłościany (AABB), bez Bullet; przedmioty nie układają się na sobie.
- Układ Michałowa ma prawdziwe ulice i nazwy, ale ściśniętą skalę (422 × 340 m) i wyprostowaną siatkę —
  prawdziwe osiedle leży ukośnie i jest ponad trzy razy większe.

## Struktura
```
core/src/main/java/pl/apex/memories/
  audio/      LiveGuitar (cały tor), GuitarVoice (struna), AmpSim (wzmacniacz+kolumna),
              Pedals (kostki), dsp/ (biquad, linia opóźniająca, LFO), Ambience, Synth, AudioOut
  gear/       Gear (katalog sprzętu), Rig (twój zestaw), AmpPanel, GearShopPanel
  guitar/     GuitarState, GuitarSound, Fretboard, Riff, GuitarWorkbenchPanel
  guitar/play/  FretboardActor (gryf), GuitarPlayPanel (4 tryby), NoteHighwayActor
  guitar/mini/  WindGame, SolderGame, FretLevelGame, GaugeGame, CoverageGame + rama
  vehicles/   CarController (fizyka), CarInterior, DashboardHud, panele naprawcze
  render/     PostFx (shader obrazu)
  world/      Michalow (dane ulic i bloków z planu), WorldArea, HomeBlock (Królewska 1), InteriorAreas, DoorEntity,
              Textures (tekstury w kodzie), Models, ModelLibrary (własne .glb), Vehicle, Humanoid
  band/ npc/ economy/ quest/ inventory/ ui/ player/ physics/ save/ game/ screens/
assets/       fonts/ models/ textures/ shaders/  (w każdym README.txt)
arquivo/      poprzednie wersje klas i README
```
#   A p e x M e m o r i e s 
 
 