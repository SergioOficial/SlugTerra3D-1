# Modelos 3D externos

Recursos preparados para una futura integración en SlugTerra 3D. Se conservan dentro de los assets de Android; el juego actual sigue funcionando con sus modelos procedurales mientras se implementa un cargador glTF compatible con LibGDX.

| Archivo | Uso previsto | Fuente |
|---|---|---|
| `Jellyfish.glb` | Criatura acuática como referencia para una babosa | Gobkit Animal Pack |
| `Anglerfish.glb` | Criatura/enemigo de referencia | Gobkit Animal Pack |
| `Bush001.glb` | Vegetación del escenario | Gobkit Nature Kit |
| `Grass001.glb` | Vegetación del escenario | Gobkit Nature Kit |

## Licencia

Los modelos gratuitos de Gobkit están publicados bajo **CC0 1.0 Universal**. Se permite copiar, modificar y redistribuir, incluso en proyectos comerciales. Fuente y licencia: https://github.com/Ariescar/gobkit-free-assets y https://creativecommons.org/publicdomain/zero/1.0/.

## Nota técnica

Los archivos son GLB (glTF 2.0). LibGDX no carga GLB directamente con el núcleo actual del proyecto; por eso estos recursos quedan incorporados como archivos preparados, sin cambiar la lógica del juego ni añadir dependencias no verificadas. Para activarlos visualmente hará falta integrar un importador glTF compatible y probar escalas, materiales y animaciones en Android.
