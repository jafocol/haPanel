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
            + "## Quye\n"
            + "switch.interruptor_interior_interruptor_1 = Sala\n"
            + "switch.interruptor_interior_interruptor_2 = Comedor\n"
            + "switch.interruptor_interior_interruptor_3 = Acceso Quye\n"
            + "switch.sonoff_1001debeb5_1 = Habitación principal\n"
            + "switch.quye_cuarto_sofi = Cuarto Sofi\n"
            + "light.smart_lighting_tunable_white = Escritorio Sofi\n"
            + "light.lampara_corredor = Lámpara corredor\n"
            + "switch.interruptor_exterior_interruptor_2 = Corredor patio\n"
            + "switch.interruptor_exterior_interruptor_3 = Balcón\n"
            + "switch.interruptor_exterior_interruptor_1 = Exterior canal 1\n"
            + "## Exterior y parqueadero\n"
            + "light.lampara_poste = Poste\n"
            + "light.lampara_bbq = BBQ\n"
            + "light.lampara_escalera = Escalera Fiba\n"
            + "switch.entrada_fiba_interruptor_1 = Entrada Fiba\n"
            + "light.camara7_light = Luz cámara parqueadero\n"
            + "light.acceso_camara4_camara4_light = Luz cámara acceso\n"
            + "## Fiba\n"
            + "switch.w601_2_interruptor_1 = Sala Fiba\n"
            + "switch.w601_interruptor_1 = Cocina Fiba\n"
            + "switch.3lu_wifikai_guan_t_interruptor_1 = Comedor 1\n"
            + "switch.3lu_wifikai_guan_t_interruptor_2 = Comedor 2\n"
            + "switch.3lu_wifikai_guan_t_interruptor_3 = Comedor 3\n"
            + "sensor.3lu_wifikai_guan_t_potencia = Consumo comedor\n"
            + "\n"
            + "# 🎵 Música\n"
            + "## Reproductores\n"
            + "media_player.rx_v479_ced97d = Equipo sala\n"
            + "media_player.rx_v479_ced97d_2 = Yamaha Quye\n"
            + "media_player.squeezelite_519c6c = Radio Fiba\n"
            + "## Emisoras Yamaha Quye\n"
            + "button.none_preajuste_1_2 = Emisora 1\n"
            + "button.none_preajuste_2_2 = Emisora 2\n"
            + "button.none_preajuste_3_2 = Emisora 3\n"
            + "button.none_preajuste_4_2 = Emisora 4\n"
            + "button.none_preajuste_5_2 = Emisora 5\n"
            + "## Emisoras Radio Fiba\n"
            + "button.none_preajuste_1_5 = Emisora 1\n"
            + "button.none_preajuste_2_5 = Emisora 2\n"
            + "button.none_preajuste_3_5 = Emisora 3\n"
            + "button.none_preajuste_4_5 = Emisora 4\n"
            + "button.none_preajuste_5_5 = Emisora 5\n"
            + "## Ajustes\n"
            + "switch.enhancer = Enhancer sala\n"
            + "\n"
            + "# 📷 Frigate\n"
            + "## Cámaras\n"
            + "camera.cam1 = Cam1 Fiba\n"
            + "camera.cam2 = Patio\n"
            + "camera.esp_parqueadero = Parqueadero\n"
            + "camera.esp_camara4 = Acceso\n"
            + "## Detecciones\n"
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
            + "## Temperatura\n"
            + "weather.openweathermap = Tunja\n"
            + "sensor.termo1_esp32c3_termoexttemp = Exterior\n"
            + "sensor.quye_interior_temperatura = Quye interior\n"
            + "sensor.termo2_esp32c3_termo2_temp_2 = Marquesina\n"
            + "sensor.termo3_esp32c3_termo3_temp = Termo3\n"
            + "sensor.dormitorio_habitacion_provisional_temperatura = Habitación provisional\n"
            + "sensor.openweathermap_feels_like_temperature = Sensación térmica\n"
            + "## Humedad y presión\n"
            + "sensor.termo1_esp32c3_termoexthum = Humedad exterior\n"
            + "sensor.quye_interior_humedad = Humedad interior\n"
            + "sensor.termo2_esp32c3_termo2_humi_2 = Humedad marquesina\n"
            + "sensor.dormitorio_habitacion_provisional_humedad = Humedad habitación\n"
            + "sensor.termo1_esp32c3_termoextpress = Presión\n"
            + "## Viento y lluvia\n"
            + "sensor.openweathermap_wind_speed = Viento\n"
            + "sensor.openweathermap_wind_gust = Ráfagas\n"
            + "sensor.openweathermap_wind_bearing = Dirección viento\n"
            + "sensor.lluvia_hoy = Lluvia hoy\n"
            + "sensor.openweathermap_rain = Intensidad lluvia\n"
            + "sensor.openweathermap_cloud_coverage = Nubosidad\n";

    /** Entidades que se muestran arriba junto al reloj. */
    public static final String HEADER_OUTSIDE = "sensor.termo1_esp32c3_termoexttemp";
    public static final String HEADER_INSIDE = "sensor.quye_interior_temperatura";
    public static final String HEADER_WEATHER = "weather.openweathermap";
}
