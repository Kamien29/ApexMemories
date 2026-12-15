# Siatka drogowa Michałowa i dojazd do centrum Radomia

## Źródło geometrii

Mapa została zwektoryzowana ręcznie na podstawie:
- dwóch zrzutów mapy Michałowa przekazanych w rozmowie (plan całego osiedla i zbliżenie kwartałów);
- publicznego planu Michałowa: https://wazki.pl/wazki_radomia/michalow/michalow_mapa.jpg;
- informacji o układzie ulic i granicach osiedla na stronach Spółdzielni Mieszkaniowej Michałów oraz w opracowaniu historycznym:
  - https://michalow.radom.pl/o-spoldzielni/
  - https://osiedle-michalow.radom.pl/troszke-historii-michalowa/

Nie jest to bezpośredni import surowych danych Overpass/OSM ani georeferencja GIS 1:1. Współrzędne ścieżek są ręcznie przepisane i uproszczone do lokalnego układu gry. Odległości są skompresowane, a dokładne położenie części podwórek i obrysów budynków pozostaje przybliżone.

## Jedno źródło prawdy

Wszystkie drogi są zapisane w `Michalow.ROAD_GRID` jako nazwane polilinie `RoadPath`. Każda ścieżka przechowuje nazwę, szerokość, typ i uporządkowaną listę węzłów x/z. `Michalow.ESTATE_ROADS` jest generowaną z nich listą krawędzi.

Ten sam graf służy do:
- renderowania asfaltu, poboczy, chodników, alejek i oznakowania w świecie 3D;
- rysowania minimapy;
- rysowania pełnoekranowego `MapPanel`, wraz z nazwami głównych ulic i obróconymi obrysami bloków;
- wykrywania dróg przy rozmieszczaniu drzew i dekoracji.

Nie istnieje już konkurencyjna, prostokątna lista `STREETS`.

## Zakres bieżącej siatki

Bieżąca wersja zawiera **37 nazwanych ścieżek i 223 odcinki**:
- **7 arterii**;
- **11 ulic zbiorczych**;
- **11 dróg lokalnych i łączników osiedlowych**;
- **8 ciągów pieszych**.

Odtworzone główne osie i ulice obejmują Warszawską, Piastowską, Królowej Jadwigi, Królewską, Władysława Łokietka, Jana III Sobieskiego, Stanisława Żółkiewskiego, Mieszka I, Jagiellońską i Józefowską. Dojazd do centrum kontynuują Warszawska, Malczewskiego, Kilińskiego, Wałowa, 25 Czerwca, Reja, Rwańska i Rynek.

Siatka zawiera łuki i pętle dojazdowe między kwartałami, połączenia do Parku Michałów, pływalni Delfin, targowiska i szkół oraz alejki piesze. Zasięg polilinii w lokalnych współrzędnych gry wynosi około 622 × 1135 m; granice świata obejmują również dodatkowy margines terenu.

W modelu zabudowy pozostaje 40 uproszczonych obrysów bloków. Ich kąty są uwzględniane w kolizjach, rozmieszczeniu dekoracji, minimapie i pełnej mapie.

## Testy geometrii

`MichalowGeometryTest` sprawdza:
- obecność nazw głównych ulic Michałowa i centrum;
- istnienie co najmniej 35 polilinii i 200 krawędzi;
- połączenie wszystkich ulic, łączników i alejek w jeden graf;
- dodatnią szerokość ścieżek, prawidłowe węzły i zakres mapy;
- brak przecięć krawędzi dróg z 40 obrysami bloków;
- brak nakładania parkingów na bryły bloków;
- prawidłowe rozpoznawanie skośnych footprintów budynków.

## Co nadal jest przybliżeniem

To kompletna, spójna siatka drogowa dla obecnego obszaru gry, ale nie kompletna rekonstrukcja geodezyjna Michałowa i całego Radomia. Do precyzyjnego odwzorowania 1:1 potrzebny jest legalny, bezpośredni eksport danych GIS/OSM z węzłami i geometrią budynków, a następnie transformacja współrzędnych do silnika gry. Dalsza praca powinna też uzupełnić brakujące obrysy pojedynczych pawilonów, chodniki przy każdym wejściu, przejścia, zieleń i parkingi według zdjęć archiwalnych z okolic 2002 roku.
