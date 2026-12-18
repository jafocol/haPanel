package co.javier.hapanel;

/**
 * Panel predeterminado de Javier (HA en 192.168.1.8, casas Quye y Fiba).
 *
 * Formato (también editable en la tablet: ⚙ → Editar diseño):
 *   # Pestaña
 *   ## Sección
 *   entidad          → baldosa con el nombre que tenga en HA
 *   entidad = Nombre → baldosa con un nombre propio
 *   // comentario    → se ignora
 * Cámaras y reproductores ocupan dos columnas.
 */
public final class DefaultLayout {
    private DefaultLayout() {}

    public static final String URL = "http://192.168.1.8:8123";

    /** Título del encabezado. */
    public static final String PLACE = "Fiba, Tunja";

    public static final String TEXT =
            "# 💡 Luces | 6\n"
            + "## Salida\n"
            + "switch.interruptor_exterior_interruptor_1 = Camino de salida | camino | 6\n"
            + "## Quye\n"
            + "switch.interruptor_interior_interruptor_1 = Sala | techo\n"
            + "switch.interruptor_interior_interruptor_2 = Comedor | techo\n"
            + "switch.sonoff_1001debeb5_1 = Habitación principal | globo\n"
            + "switch.quye_cuarto_sofi = Cuarto Sofi | mesa\n"
            + "light.smart_lighting_tunable_white = Escritorio Sofi | escritorio\n"
            + "switch.interruptor_interior_interruptor_3 = Acceso Quye | lampara\n"
            + "## Corredor, patio y balcón\n"
            + "light.lampara_corredor = Corredor | movimiento\n"
            + "switch.interruptor_exterior_interruptor_2 = Patio | pared\n"
            + "switch.interruptor_exterior_interruptor_3 = Balcón | farol\n"
            + "light.lampara_bbq = BBQ | parrilla\n"
            + "## Fiba\n"
            + "light.lampara_escalera = Escalera 1 | escalera\n"
            + "switch.3lu_wifikai_guan_t_interruptor_2 = Escalera 2 | escalera\n"
            + "switch.w601_2_interruptor_1 = Cocina Fiba | techo\n"
            + "switch.w601_interruptor_1 = Sala Fiba | plafon\n"
            + "switch.3lu_wifikai_guan_t_interruptor_1 = Comedor Fiba | techo\n"
            + "switch.3lu_wifikai_guan_t_interruptor_3 = Comedor Fiba 3 | lampara\n"
            + "switch.entrada_fiba_interruptor_1 = Acceso Fiba | empotrada\n"
            + "## Automatización\n"
            + "input_boolean.automatizacion_acceso = Temporizador luces de acceso\n"
            + "\n"
            + "# 🎵 Música\n"
            + "## Sala\n"
            + "media_player.rx_v479_ced97d = Equipo sala\n"
            + "## Emisoras\n"
            + "presets: media_player.rx_v479_ced97d | La X, Vibra, Jazz24, Radio Swiss Jazz\n"
            + "\n"
            + "# 📷 Frigate\n"
            + "## Cámaras\n"
            + "camera.cam1 = Cam1 Fiba\n"
            + "camera.cam2 = Patio\n"
            + "camera.esp_parqueadero = Parqueadero\n"
            + "camera.esp_camara4 = Acceso\n"
            + "## Detecciones recientes\n"
            + "frigate: 15 | frigate\n"
            + "## Sensores\n"
            + "binary_sensor.cam1_person_occupancy = Persona Cam1\n"
            + "binary_sensor.cam2_person_occupancy = Persona patio\n"
            + "binary_sensor.esp_parqueadero_person_occupancy = Persona parqueadero\n"
            + "binary_sensor.esp_camara4_person_occupancy = Persona acceso\n"
            + "binary_sensor.cam1_car_occupancy = Carro Cam1\n"
            + "binary_sensor.esp_parqueadero_car_occupancy = Carro parqueadero\n"
            + "binary_sensor.termo2_esp32c3_presence = Presencia sala\n"
            + "binary_sensor.esp32_c3_presence = Presencia corredor\n"
            + "binary_sensor.sensor_parqueadero = PIR parqueadero\n"
            + "person.javier_fonseca = Javier\n"
            + "## Control\n"
            + "switch.cam1_detect = Detección Cam1\n"
            + "switch.cam2_detect = Detección patio\n"
            + "switch.esp_parqueadero_detect = Detección parqueadero\n"
            + "switch.esp_camara4_detect = Detección acceso\n"
            + "switch.cam1_recordings = Grabar Cam1\n"
            + "switch.cam2_recordings = Grabar patio\n"
            + "switch.esp_parqueadero_recordings = Grabar parqueadero\n"
            + "switch.esp_camara4_recordings = Grabar acceso\n"
            + "input_boolean.automatizacion_acceso = Automatización acceso\n"
            + "\n"
            + "# ⛅ Clima\n"
            + "## Temperaturas\n"
            + "chart: Comparación de temperaturas · 48 h | 48"
            + " | sensor.openweathermap_temperature = Exterior = #2979FF"
            + " | sensor.quye_interior_temperatura = Interior = #D500F9"
            + " | sensor.termo2_esp32c3_termo2_temp_2 = Marquesina = #FF9100\n"
            + "## Ahora\n"
            + "weather.openweathermap = Tunja\n"
            + "sensor.openweathermap_temperature = Exterior\n"
            + "sensor.quye_interior_temperatura = Interior\n"
            + "sensor.termo2_esp32c3_termo2_temp_2 = Marquesina\n"
            + "sensor.termo1_esp32c3_termoexttemp = Termo1\n"
            + "sensor.termo3_esp32c3_termo3_temp = Termo3\n"
            + "sensor.dormitorio_habitacion_provisional_temperatura = Habitación provisional\n"
            + "sensor.openweathermap_feels_like_temperature = Sensación térmica\n"
            + "## Humedad y presión\n"
            + "sensor.quye_interior_humedad = Humedad interior\n"
            + "sensor.openweathermap_humidity = Humedad exterior\n"
            + "sensor.termo2_esp32c3_termo2_humi_2 = Humedad marquesina\n"
            + "sensor.termo1_esp32c3_termoextpress = Presión\n"
            + "## Viento y lluvia\n"
            + "sensor.openweathermap_wind_speed = Viento\n"
            + "sensor.openweathermap_wind_gust = Ráfagas\n"
            + "sensor.lluvia_hoy = Lluvia hoy\n"
            + "sensor.openweathermap_rain = Intensidad lluvia\n"
            + "sensor.openweathermap_cloud_coverage = Nubosidad\n";

    /** Entidades que se muestran arriba junto al reloj. */
    public static final String HEADER_OUTSIDE = "sensor.openweathermap_temperature";
    public static final String HEADER_INSIDE = "sensor.quye_interior_temperatura";
    public static final String HEADER_WEATHER = "weather.openweathermap";
}
