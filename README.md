# RizzmeVisuals

<img src="logo.png" width="160" alt="Logo RizzmeVisuals">

Mod do Minecraft 1.21.4 (Fabric, Java 21).

## Instalacja
1. Wrzuć `rizzmevisuals-2.4.0.jar` do folderu `mods` (razem z Fabric API). Usuń starsze wersje.
2. Dźwięki (opcjonalnie): skopiuj folder `dzwieki` do `resourcepacks` i włącz go w grze.

## Okrąg w walce (domyślnie wyłączony)
- **J**: styl
- **K**: kolor

## Kod
`src/main/java/pl/rizz/memod/feature/CombatRing.java` to źródło modułu okręgu.
Jest już w jarze. Przy budowaniu z własnych źródeł dodaj w `fabric.mod.json`, w `entrypoints.client`:
`"pl.rizz.memod.feature.CombatRing"`

## Budowanie jara
Zakładka **Actions** → **Zbuduj jar** → ostatnie uruchomienie → **Artifacts**.
Action pakuje gotowe skompilowane pliki (`pl/`, `assets/`); nie kompiluje plików `.java`.
