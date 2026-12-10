# Elemental Bending (Forge 1.20.1)

Mod de dominio de los 4 elementos: aire, tierra, fuego y agua. 5 habilidades por elemento, rueda de seleccion y animaciones del jugador.

## Controles (se pueden cambiar en Opciones > Controles > Elemental Bending)
- **B (mantener)**: abre la rueda. Apunta al elemento (anillo interior), luego a la habilidad (anillo exterior) y suelta la tecla (o haz clic).
- **Z**: usa la habilidad seleccionada.

## Compilar
1. Descarga el MDK oficial de Forge 1.20.1 (47.x) desde https://files.minecraftforge.net/ .
2. Borra su carpeta `src/main/java/com/example` y su `mods.toml`/lang de ejemplo.
3. Copia la carpeta `src/` de este proyecto dentro del MDK (y, si quieres, mi `gradle.properties`).
4. Ejecuta `./gradlew build` (Java 17). El jar queda en `build/libs/`.
   Para probar: `./gradlew runClient`.

## Usar en la app de CurseForge
Necesitas el `.jar` compilado (`build/libs/elementalbending-1.0.0.jar`).

**Opcion A (la mas simple):** en CurseForge crea un perfil personalizado (Create Custom Profile) con Minecraft 1.20.1 + Forge 47.3.0, pulsa los tres puntos > Open Folder, copia el jar dentro de `mods/` y lanza el perfil.

**Opcion B (importar un zip):** ejecuta `python tools/make_curseforge_zip.py`. Genera `ElementalBending-CurseForge-1.20.1.zip`; en la app usa Import (o arrastra el zip) y se crea el perfil con Forge y el mod ya dentro.

**Sin instalar nada:** sube esta carpeta a un repositorio de GitHub. La accion `.github/workflows/build.yml` compila y te deja el jar y el zip de CurseForge en Actions > Artifacts.
