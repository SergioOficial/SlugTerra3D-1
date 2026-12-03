# SlugTerra 3D — Android y multijugador LAN

## Exportar e instalar en Android

1. Abre el proyecto con Godot 4.7.2.
2. En Godot, abre **Editor → Manage Export Templates** e instala la plantilla que corresponda a esa versión exacta de Godot.
3. Abre **Project → Export… → Add… → Android**.
4. En el preset Android, configura el nombre del paquete (por ejemplo, `com.sergiooficial.slugterra3d`) y activa el permiso **Internet**. El permiso es necesario para el juego en red local.
5. Si Godot solicita las herramientas Android, instala Android SDK y OpenJDK 17 y configura sus rutas en **Editor → Editor Settings → Export → Android**.
6. Conecta el teléfono por USB con depuración USB activada o exporta el APK a un archivo.
7. Pulsa **Export Project**, guarda como `SlugTerra3D.apk` y espera a que termine.
8. Pasa el APK al teléfono y ábrelo. Si Android lo solicita, permite instalar aplicaciones desde esa fuente.

Para publicar en Google Play normalmente se utiliza AAB; para instalarlo manualmente en tu teléfono, elige APK.

## Jugar por LAN

- Los dos teléfonos deben estar conectados a la misma red Wi-Fi.
- En el teléfono anfitrión: abre **Modo LAN → Crear sala**.
- Al entrar al mundo, el anfitrión verá su IP y el puerto en un panel dentro del juego. Si aparecen varias redes en la consola, usa la IP de la misma Wi-Fi (normalmente `192.168.x.x` o `10.0.x.x`).
- En el otro teléfono: abre **Modo LAN**, escribe esa IP y pulsa **Unirse a la sala**.
- El puerto UDP utilizado es **24567**. No hace falta abrir puertos del router para jugar dentro de la misma Wi-Fi.
- Si no conecta, comprueba que ambos dispositivos estén en la misma red y que el router no tenga activado el aislamiento de clientes/AP isolation.

## Estado de esta primera versión LAN

Esta primera integración intercambia la posición y orientación de los exploradores. El anfitrión retransmite los estados para que todos los clientes puedan verse entre sí, y muestra a los demás jugadores como avatares remotos. Todavía no sincroniza todas las acciones del mundo (capturas, inventarios, daño, babosas, proyectiles ni progreso de misiones). Es una base multijugador para probar la conexión y el movimiento compartido.
