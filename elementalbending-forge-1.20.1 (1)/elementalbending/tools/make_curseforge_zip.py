#!/usr/bin/env python3
"""Crea un modpack importable en la app de CurseForge a partir del jar del mod.
Uso: python tools/make_curseforge_zip.py [ruta/al/jar] [forge_version]
"""
import glob, json, sys, zipfile, os

jar = sys.argv[1] if len(sys.argv) > 1 else next(
    (j for j in glob.glob("build/libs/*.jar") if not j.endswith(("-sources.jar", "-slim.jar"))), None)
forge = sys.argv[2] if len(sys.argv) > 2 else "47.3.0"
if not jar or not os.path.exists(jar):
    sys.exit("No encuentro el jar. Ejecuta antes: gradle build")

manifest = {
    "minecraft": {"version": "1.20.1", "modLoaders": [{"id": f"forge-{forge}", "primary": True}]},
    "manifestType": "minecraftModpack",
    "manifestVersion": 1,
    "name": "Elemental Bending",
    "version": "1.0.0",
    "author": "Tu nombre",
    "files": [],
    "overrides": "overrides",
}
out = "ElementalBending-CurseForge-1.20.1.zip"
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("manifest.json", json.dumps(manifest, indent=2))
    z.write(jar, "overrides/mods/" + os.path.basename(jar))
print("Creado", out)
