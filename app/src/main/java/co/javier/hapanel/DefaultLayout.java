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

    public static final String TEXT =
            "# 💡 Luces\n"
            + "## Sala y comedor\n"
            + "switch.interruptor_interior_interruptor_1 = Sala | lampara\n"
            + "switch.interruptor_interior_interruptor_2 = Comedor | lampara\n"
            + "switch.interruptor_interior_interruptor_3 = Acceso Quye | lampara\n"
            + "## Habitaciones\n"
            + "switch.sonoff_1001debeb5_1 = Habitación principal | lampara\n"
            + "switch.quye_cuarto_sofi = Cuarto Sofi | lampara\n"
            + "light.smart_lighting_tunable_white = Escritorio Sofi\n"
            + "## Corredor y balcón\n"
            + "light.lampara_corredor = Corredor\n"
            + "switch.interruptor_exterior_interruptor_2 = Corredor patio | lampara\n"
            + "switch.interruptor_exterior_interruptor_3 = Balcón | lampara\n"
            + "switch.interruptor_exterior_interruptor_1 = Exterior canal 1 | lampara\n"
            + "## Exterior y parqueadero\n"
            + "light.lampara_poste = Poste\n"
            + "light.lampara_bbq = BBQ\n"
            + "light.lampara_escalera = Escalera Fiba\n"
            + "switch.entrada_fiba_interruptor_1 = Entrada Fiba | lampara\n"
            + "light.camara7_light = Luz cámara parqueadero\n"
            + "light.acceso_camara4_camara4_light = Luz cámara acceso\n"
            + "## Fiba\n"
            + "switch.w601_2_interruptor_1 = Sala Fiba | lampara\n"
            + "switch.w601_interruptor_1 = Cocina Fiba | lampara\n"
            + "switch.3lu_wifikai_guan_t_interruptor_1 = Comedor Fiba 1 | lampara\n"
            + "switch.3lu_wifikai_guan_t_interruptor_2 = Comedor Fiba 2 | lampara\n"
            + "switch.3lu_wifikai_guan_t_interruptor_3 = Comedor Fiba 3 | lampara\n"
            + "sensor.3lu_wifikai_guan_t_potencia = Consumo comedor\n"
            + "\n"
            + "# 🎵 Música\n"
            + "## Sala\n"
            + "media_player.rx_v479_ced97d = Equipo sala\n"
            + "switch.enhancer = Enhancer\n"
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
