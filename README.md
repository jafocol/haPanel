# HA Panel — panel de pared nativo para Home Assistant

App Android nativa (Java, sin WebView) pensada para tablets viejas como la
**Samsung Galaxy Tab A SM-T280 (Android 5.1.1)**, donde Chrome y el panel web
de Home Assistant ya no funcionan. Se conecta directo a la **API WebSocket** de
Home Assistant con un token de larga duración y muestra baldosas en tiempo real.

## Qué hace

Viene **precargado con el panel de Javier** (HA en `http://192.168.1.8:8123`) en
cuatro pestañas: **💡 Luces** (Quye, exterior y parqueadero, Fiba), **🎵 Música**
(Equipo sala, Yamaha Quye, Radio Fiba con botones ⏻ ⏮ ⏯ ⏭ 🔉 🔊 y emisoras),
**📷 Frigate** (imagen de las cámaras cada 10 s, detecciones, interruptores de
detección y grabación) y **⛅ Clima** (termómetros, humedad, presión, viento, lluvia).
Arriba: reloj, fecha, clima y temperatura exterior/interior.

El diseño se cambia en la tablet: mantén pulsado ⚙ → *Editar diseño*. Formato:

```
# Pestaña
## Sección
switch.interruptor_interior_interruptor_1 = Sala
```

- Reloj y fecha grandes arriba, estado de la conexión (● verde / ○ rojo).
- Baldosas por entidad con icono, nombre, estado traducido y unidades.
- **Toque**: encender/apagar luces, enchufes, ventiladores, `input_boolean`,
  automatizaciones, persianas (`cover`), cerraduras; activar escenas y scripts;
  pulsar botones; play/pausa en reproductores.
- **Pulsación larga en una luz**: control deslizante de brillo.
- Sensores (temperatura, humedad, potencia, batería, puertas, movimiento…),
  clima, tiempo, personas: solo lectura.
- Toque en una cámara: pantalla completa, actualizándose cada 2 s.
- Pantalla completa, pantalla siempre encendida y arranque automático al
  encender la tablet (las dos cosas se pueden desactivar).
- Reconexión automática si se cae el WiFi o se reinicia Home Assistant.
- **Mantén pulsado el ⚙** (arriba a la derecha) para entrar a la configuración.

## Compilar el APK

### Opción A — GitHub Actions (no hace falta instalar nada)

1. Crea un repositorio en GitHub (puede ser privado) y sube esta carpeta tal cual
   (incluida la carpeta oculta `.github`).
2. Entra a la pestaña **Actions**: el flujo *Compilar APK* arranca solo
   (o pulsa *Run workflow*). Tarda unos 3–5 minutos.
3. Al terminar, abre la ejecución y descarga el artefacto **HAPanel-apk**
   (es un .zip con `app-release.apk` dentro).

### Opción B — Android Studio en tu PC

1. *File → Open* y elige esta carpeta.
2. Deja que sincronice Gradle y luego *Build → Build App Bundle(s) / APK(s) → Build APK(s)*.
3. El APK queda en `app/build/outputs/apk/`.

## Instalar en la tablet

1. En la tablet: *Ajustes → Pantalla de bloqueo y seguridad* (o *Seguridad*) →
   activa **Fuentes desconocidas**.
2. Copia el APK a la tablet (cable USB, correo, Drive o
   `adb install app-release.apk`) y ábrelo para instalarlo.

## Configurar

1. En Home Assistant: tu **perfil → pestaña Seguridad → Tokens de acceso de larga
   duración → Crear token**. Copia el token (solo se muestra una vez).
2. Pásalo a la tablet para no tener que teclearlo: por ejemplo envíatelo por
   correo, ábrelo en la tablet, cópialo y pégalo en la app. Los espacios o saltos de
   línea que se cuelen se eliminan solos.
3. En la app escribe la dirección local de HA, p. ej. `http://192.168.1.10:8123`
   (mejor la IP local que un dominio externo con HTTPS).
4. **Guardar y elegir entidades…** → marca las que quieres en el panel (el orden
   en que las marcas es el orden en pantalla) → **Guardar selección**.

## Archivos

| Archivo | Qué es |
|---|---|
| `HaClient.java` | Conexión WebSocket: autenticación, `get_states`, suscripción a `state_changed`, `call_service`, reconexión |
| `MainActivity.java` | El panel: reloj, baldosas, toques, brillo |
| `EntityUi.java` | Iconos, textos en español y acción de cada tipo de entidad |
| `EntityPickerActivity.java` | Lista de entidades de HA para elegir |
| `SettingsActivity.java` / `Prefs.java` | Configuración guardada |
| `BootReceiver.java` | Abre el panel al arrancar la tablet |
