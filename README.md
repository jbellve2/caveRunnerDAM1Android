# Cave Runner Android

![Plataforma](https://img.shields.io/badge/Plataforma-Android%2012%2B-3DDC84.svg)
![Llenguatge](https://img.shields.io/badge/Llenguatge-Java%2021-ED8B00.svg)
![SDK](https://img.shields.io/badge/Compile%20SDK-36-blue.svg)
![Min SDK](https://img.shields.io/badge/Min%20SDK-31-informational.svg)
![Llicència](https://img.shields.io/badge/Llicència-MIT-lightgrey.svg)
![R8](https://img.shields.io/badge/Optimització-R8%20Minify%20%26%20Shrink-success.svg)

Joc arcade 2D per a Android desenvolupat íntegrament en **Java 21** utilitzant el framework natiu d'Android (`SurfaceView` i `Canvas`) sense dependències pesades, amb l'objectiu d'aconseguir un rendiment fluid a 60 FPS i una APK extremadament reduïda.

## Descripció

Pilotes un helicòpter a través d'una gruta subterrània plena d'estalactites i estalagmites amb efecte de profunditat parallax. La gravetat sempre fa caure l'helicòpter poc a poc, de manera que has de controlar l'altitud i el desplaçament horitzontal mentre reculls grups de bidons de combustible per poder continuar avançant.

### Característiques principals

- **Física de vol realista i fluida**: gravetat constant cap avall, impuls vertical ascendent i descens controlat.
- **Moviment horitzontal limitat**: possibilitat d'avançar fins a la meitat de la pantalla i retrocedir cap a l'esquerra.
- **Gruta generada proceduralment**: sostre i terra rocosos continus, capes de fons parallax, estalactites amb gotes d'aigua i estalagmites facetades amb pas segur garantit.
- **Gestió del combustible**: el dipòsit es consumeix progressivament; cal recollir els grups de 2 o 3 bidons brillants per recarregar i sumar punts.
- **Dificultat progressiva**: la velocitat de desplaçament augmenta gradualment a mesura que avança la partida.
- **Gràfics vectorials natius**: helicòpter animat amb focus de llum frontal, hèlixs giratòries, partícules d'escapament, guspires de recollida i explosió amb tremolor de pantalla.
- **Efectes sonors sintetitzats**: àudio generat en temps real amb `AudioTrack` sense fitxers multimèdia externs.
- **Persistència local**: guarda automàticament el rècord de puntuació i la preferència de so mitjançant `SharedPreferences`.
- **Controls multitàctils i de teclat**: botons direccionals semitransparents en pantalla i suport per a tecles de direcció (`WASD` o fletxes), `P` (pausa) i `R` (reprendre).
- **APK optimitzada**: compilació en mode `release` amb `isMinifyEnabled = true`, `isShrinkResources = true` i sense llibreries pesades de tercers.

## Captures de pantalla

Col·loca les captures de pantalla dins de la carpeta `images/` amb els noms següents:

### Pantalla principal d'inici

![Pantalla principal d'inici](images/01-menu.png)

### Pantalla de joc

![Pantalla de joc](images/02-joc.png)

## Controls

| Acció | Tàctil (pantalla) | Teclat físic |
| :--- | :--- | :--- |
| Retrocedir / Frenar | Botó esquerre (inferior esquerra) | Fletxa esquerra / `A` |
| Avançar (fins a mitja pantalla) | Botó dret (inferior esquerra) | Fletxa dreta / `D` |
| Pujar (impuls) | Botó superior (inferior dreta) | Fletxa amunt / `W` |
| Baixar ràpid | Botó inferior (inferior dreta) | Fletxa avall / `S` |
| Pausar / Reprendre | Botó de pausa (superior dreta) | `P` / `R` |

## Estructura del projecte

```text
caveRunnerAndroid2/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/vicent/bellver/caverunnerandroid/
│   │   │   │   ├── MainActivity.java     # Activitat principal immersiva en horitzontal
│   │   │   │   ├── GameView.java         # SurfaceView amb bucle de joc i entrada multitàctil
│   │   │   │   ├── GameEngine.java       # Motor de física, generació procedural i col·lisions
│   │   │   │   ├── GameRenderer.java     # Renderitzat gràfic 2D de la gruta, helicòpter i HUD
│   │   │   │   ├── GameState.java        # Enumeració dels estats del joc
│   │   │   │   ├── Helicopter.java       # Entitat del jugador
│   │   │   │   ├── Obstacle.java         # Estalactites i estalagmites
│   │   │   │   ├── FuelCan.java          # Bidons de combustible
│   │   │   │   ├── Particle.java         # Partícules de fum, guspires i explosió
│   │   │   │   ├── FloatingText.java     # Textos flotants de bonificació
│   │   │   │   └── SoundManager.java     # Efectes sonors sintetitzats sense fitxers externs
│   │   │   └── res/                      # Icones vectorials adaptatives i temes
│   │   └── test/
│   │       └── java/vicent/bellver/caverunnerandroid/
│   │           └── HelicopterTest.java   # Proves unitàries de física i combustible
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── images/                               # Captures de pantalla (inici.png, joc.png)
├── releases/
│   └── cave-runner.apk                   # APK reduïda compilada en mode release
├── build.gradle.kts
├── settings.gradle.kts
├── LICENSE
└── README.md
```

## Compilació i instal·lació

### Requisits

- JDK 21
- Android SDK (API 36)
- Android Studio o Gradle 9.2+

### Generar l'APK reduïda

```bash
gradle assembleRelease
```

L'APK optimitzada es genera a:

```text
app/build/outputs/apk/release/app-release.apk
```

I també es troba copiada a `releases/cave-runner.apk` per facilitar-ne la instal·lació directa.

### Executar les proves unitàries

```bash
gradle testDebugUnitTest
```

## Llicència

Aquest projecte està llicenciat sota la **Llicència MIT**. Consulta el fitxer [LICENSE](LICENSE) per a més detalls.

Copyright (c) 2026 Josep Vicent Bellver Castelló.
