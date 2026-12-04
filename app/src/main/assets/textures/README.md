# Paquete de texturas 3D — SlugTerra 3D

## Cómo añadir tus imágenes
1. Sube cada PNG/JPG a su subcarpeta dentro de `app/src/main/assets/textures/`.
2. Abre `texture-pack.json` y escribe la ruta relativa exacta en la clave correspondiente.
3. Sube tanto la imagen como el JSON. GitHub Actions compilará el APK.
4. Si falta una imagen, el juego conserva sus materiales integrados y no se cierra.

## Resolución y formato
| Uso | Tamaño recomendado | Formato |
|---|---:|---|
| Piel, cara, ropa y cabello | 1024×1024 | PNG |
| Cuerpo, cabeza y cola de babosas | 1024×1024 | PNG |
| Tierra, corteza, hojas y cristales | 1024×1024 o 2048×2048 | PNG/JPG |
| Detalles con transparencia | 512×512 o 1024×1024 | PNG RGBA |

Usa imágenes cuadradas, nítidas, sin marcas de agua. Para tierra, corteza y hojas intenta que los bordes encajen. Evita capturas con varias texturas juntas. Intenta mantener cada archivo por debajo de 2–4 MB.

## Nombres
- Exploradores: `characters/eli_body.png`, `eli_arms.png`, `eli_hair.png`; repite para `trixie`, `kord`, `pronto`, `junjie`.
- Cara común: `characters/face.png`.
- Babosas: `slugs/<nombre>_body.png`, `<nombre>_head.png`, `<nombre>_tail.png`.
- Babosas: `burpy`, `frostcrawler`, `joules`, `hoverbug`, `boondoc`, `arachnet`, `negashade`, `enigmo`, `flaringo`.
- Mundo: `world/ground.png`, `bark.png`, `leaves.png`, `crystal_blue.png`, `crystal_purple.png`.

## Textura y forma 3D son cosas distintas
La imagen pinta la superficie y no cambia la silueta ni el volumen. Para cambiar la forma completa se necesita un modelo 3D con UV (por ejemplo GLB/glTF o FBX convertido a formato compatible). Esta primera integración aplica las texturas a los modelos existentes y conserva materiales de respaldo.

## Dimensiones del personaje humanoide en el juego
El rig base usa una altura aproximada de 2.5 unidades del mundo. Las proporciones se ajustaron para una silueta humana estilizada basada en la referencia frontal/lateral/trasera:

| Parte | Dimensión objetivo (ancho × alto × fondo) |
|---|---:|
| Cabeza | 0.58 × 0.68 × 0.56 unidades |
| Torso | 0.90 × 1.10 × 0.52 unidades |
| Cada brazo | 0.27 × 0.82 × 0.30 unidades |
| Cada pierna | 0.34 × 0.90 × 0.36 unidades |
| Cada bota | 0.42 × 0.25 × 0.60 unidades |

Estas medidas ya están aplicadas a la escala y colocación del rig humanoide en `SlugTerraGame.java`. Las texturas de cada parte siguen siendo imágenes cuadradas de 1024×1024 PNG; no cambies su resolución para que coincida con las unidades 3D.
