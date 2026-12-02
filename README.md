# SlugTerra 3D

Aventura 3D en primera persona para PC y Android, creada con Godot 4.x.

## Incluye
- Bosque subterráneo procedural con árboles, hongos luminosos, río y niebla.
- Cámara en primera persona, controles táctiles, salto y carrera.
- Personalización del explorador.
- Babosas capturables, inventario, proyectiles y misiones.
- Guardado local en `user://slugterra_save.cfg`.
- Modo individual sin conexión.
- Modo multijugador LAN experimental para hasta 8 dispositivos: sala por IP local y sincronización de posición/rotación de los exploradores.

## Abrir el proyecto
Abre Godot 4.7.x y selecciona la carpeta que contiene `project.godot).

## Controles
- PC: WASD, Shift, Espacio, E, clic izquierdo, I.
- Móvil: joystick izquierdo; arrastra la mitad derecha para mirar; botones táctiles del HUD.

## Multijugador LAN
1. Conecta todos los teléfonos/PC a la misma red Wi-Fi.
2. En el dispositivo anfitrión, abre **MULTIJUGADOR LAN** y pulsa **CREAR SALA**.
3. En los demás dispositivos, abre **MULTIJUGADOR LAN**, escribe la IP local del anfitrión y pulsa **UNIRSE A SALA**.
4. El puerto UDP utilizado es **24567**. Si hay un firewall en PC, permite ese tráfico.
5. El anfitrión debe permanecer dentro de la partida mientras los demás juegan.

El modo LAN actual sincroniza la posición y orientación de los exploradores. Es una primera versión experimental: el inventario, las capturas, los proyectiles y el progreso de misiones todavía no se comparten entre dispositivos. No funciona a través de Internet ni de redes móviles separadas.

## Exportar e instalar APK en Android
1. Instala **Godot 4.7.x** en el PC y abre este proyecto.
2. En Godot, entra en **Editor > Manage Export Templates** e instala las plantillas correspondientes a la misma versión de Godot.
3. Instala Android Studio o Android SDK Command-line Tools. Configura en **Editor > Editor Settings > Export > Android** las rutas de Android SDK, Java SDK y Debug Keystore.
4. En **Project > Export**, añade un preset **Android**.
5. En el preset, usa arquitectura **arm64-v8a** para la mayoría de teléfonos Android actuales. Activa la arquitectura adicional solo si la necesitas.
6. Para una primera prueba, exporta como **APK** de depuración. No necesitas firmar una versión de tienda.
7. Copia el APK al teléfono, ábrelo desde el gestor de archivos y permite instalar aplicaciones de esa fuente si Android lo solicita.
8. Para compartirlo fuera de pruebas, crea una compilación de lanzamiento y fírmala con tu propia clave de publicación. No compartas el archivo de clave ni sus contraseñas.

Si el APK no conecta por LAN, comprueba que Android permita el acceso de red local, que los dispositivos estén en la misma Wi-Fi y que el router no tenga activado el aislamiento de clientes.

## Estado
Prototipo jugable. Los modelos son geométricos low-poly generados por código; el modo LAN está en fase experimental y debe probarse en dos dispositivos reales.
