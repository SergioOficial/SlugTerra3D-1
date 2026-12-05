# Modelos 3D externos

Recursos preparados para una futura integración en SlugTerra 3D. Se conservan dentro de los assets de Android; el juego actual sigue funcionando con sus modelos procedurales mientras se implementa un cargador glTF compatible con LibGDX.

| Archivo | Uso previsto | Fuente |
|---|---|---|
| `Jellyfish.glb` | Criatura marina decorativa en la zona de agua | Gobkit Animal Pack |
| `Anglerfish.glb` | Pez abisal decorativo cerca del agua | Gobkit Animal Pack |
| `Bush001.glb` | Arbustos reales distribuidos por el bosque | Gobkit Nature Kit |
| `Grass001.glb` | Hierba real distribuida por el suelo | Gobkit Nature Kit |

## Licencia

Los modelos gratuitos de Gobkit están publicados bajo **CC0 1.0 Universal**. Se permite copiar, modificar y redistribuir, incluso en proyectos comerciales. Fuente y licencia: https://github.com/Ariescar/gobkit-free-assets y https://creativecommons.org/publicdomain/zero/1.0/.

## Integración técnica

El proyecto usa `com.github.mgsx-dev.gdx-gltf:gltf:2.3.0` desde JitPack. `GLBLoader` carga las escenas durante la creación del mundo, normaliza su tamaño mediante bounding boxes y añade instancias al `ModelBatch` existente. Los materiales PBR se convierten a materiales difusos compatibles con el shader estándar de LibGDX. Si un archivo falla al cargarse, el juego conserva sus modelos integrados y registra el error en Logcat.
