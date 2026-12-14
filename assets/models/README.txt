Własne modele 3D
================
Wrzuć tu pliki, a gra użyje ich zamiast wbudowanych klocków. Nic nie trzeba zmieniać w kodzie.

  car.glb              samochód (przód wzdłuż osi +X; skala dobierze się sama do 4,3 m)
  car_interior.glb     wnętrze samochodu widziane z fotela (przód +X, fotel kierowcy po lewej)
  person.glb           człowiek (twarzą do +Z; skala dobierze się do 1,75 m, stopy na ziemi)
  items/<nazwa>.glb    przedmioty, nazwa = nazwa przedmiotu małymi literami, np.
                       items/strings_set.glb, items/bread.glb, items/screwdrivers.glb, items/battery.glb,
                       items/feeler_gauge.glb, items/caliper.glb

Formaty:
  .g3db / .g3dj  działają od razu (konwersja np. fbx-conv).
  .glb / .gltf   wymagają biblioteki gdx-gltf: w core/build.gradle odkomentuj linię z "gdx-gltf" i zrób Sync.

Modele muszą mieć prawa do użycia w grze (licencja!). Darmowe i ładne, do sprawdzenia:
  Kenney.nl (CC0), Quaternius (CC0), Poly Pizza (CC0/CC-BY), ambientCG (CC0 — tekstury).
