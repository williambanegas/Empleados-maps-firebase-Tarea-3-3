# Empleados Firebase + Google Maps SDK — Tarea 3.3

Aplicación Android basada en la **Tarea 3.2** (conectada a Firebase Realtime Database en el proyecto `empleados-seguro-3-2`, autenticación, FCM y Crashlytics) que integra Google Maps SDK y servicios de ubicación bajo demanda (`FusedLocationProviderClient`) para el registro de coordenadas de empleados y su visualización en un mapa interactivo con cálculo de distancias.

---

## Novedades e Implementación de la Tarea 3.3

### 1. Google Maps SDK y Gestión de Clave de API (`secrets-gradle-plugin`)
* **Configuración del Plugin de Secretos:**
  * Se configuró `com.google.android.libraries.mapsplatform.secrets-gradle-plugin` en el `build.gradle.kts` raíz y en `app/build.gradle.kts`.
  * Bloque `secrets` apuntando a `local.properties` y `local.defaults.properties`.
* **Inyección en Manifest:**
  * Se declaró `<meta-data android:name="com.google.android.geo.API_KEY" android:value="${MAPS_API_KEY}" />` dentro de `<application>` en `AndroidManifest.xml`.
* **Protección de Claves de API:**
  * `local.properties` está totalmente ignorado en Git (`.gitignore`).
  * `local.defaults.properties` define una clave segura por defecto (`MAPS_API_KEY=DEFAULT_API_KEY`) para evitar que el repositorio exponga claves sensibles.
* **Restricciones en Google Cloud Console:**
  * Clave de API de Maps protegida restringiendo el acceso al paquete `com.example.tarea31_firebase` y la huella digital SHA-1 del certificado de firma.

---

### 2. Ubicación Bajo Demanda y Tolerancia a Fallos (`FusedLocationProviderClient`)
* **Declaración de Permisos:**
  * Se declararon `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION` en `AndroidManifest.xml`.
* **Solicitud Exclusivamente Bajo Demanda:**
  * No se solicitan permisos de ubicación al abrir la aplicación ni en `onCreate()`.
  * La solicitud de permisos solo se desencadena cuando el usuario toca intencionalmente los botones *"Obtener mi ubicación actual"* (registro/edición) o *"Mi ubicación"* (pantalla de mapa).
* **Diálogo Explicativo previo:**
  * Antes de activar la ventana de solicitud de permisos del sistema Android, se muestra un diálogo explicativo (`AlertDialog`) que informa claramente para qué se usará la ubicación (registrar la posición del empleado o centrar el mapa y calcular distancias).
* **Ubicación con FusedLocationProviderClient:**
  * La ubicación se obtiene mediante `FusedLocationProviderClient` con selección automática de prioridad (`PRIORITY_HIGH_ACCURACY` para permiso preciso, o `PRIORITY_BALANCED_POWER_ACCURACY` para permiso aproximado).
* **Tolerancia a Fallos Total (sin Crashes):**
  * **Si el usuario deniega los permisos:** Se informa mediante un mensaje Toast y la app continúa funcionando con normalidad, permitiendo la edición/ingreso manual de coordenadas o continuar sin ubicación.
  * **Si se concede solo ubicación aproximada (`ACCESS_COARSE_LOCATION`):** La app obtiene la posición aproximada sin fallar.
  * **Si el GPS/Ubicación está desactivado:** Se detecta el estado del proveedor de ubicación y se notifica al usuario con un Toast, evitando crashes y permitiendo ingresar las coordenadas manualmente.

---

### 3. Registro con Ubicación y Reglas de Realtime Database (`database.rules.json`)
* **Campos `latitud` y `longitud`:**
  * Se agregaron campos numéricos opcionales de latitud y longitud en la estructura de empleados.
* **Orden Estricto de Claves:**
  * Al guardar o actualizar el nodo del empleado en Realtime Database, se fuerza la inserción de `latitud` en primer lugar y `longitud` en segundo lugar utilizando `LinkedHashMap`.
* **Actualización de Seguridad y Reglas de Validación (`database.rules.json`):**
  * Se mantiene la seguridad de la Tarea 3.2 (`auth != null` y escrituras restringidas al propietario del registro `auth.uid`).
  * Se agregaron validaciones numéricas para coordenadas:
    * `"latitud"`: Debe ser numérico y estar entre `-90` y `90`.
    * `"longitud"`: Debe ser numérico y estar entre `-180` y `180`.

---

### 4. Pantalla de Mapa de Empleados (`EmployeeMapScreen`)
* **Visualización de Marcadores en Google Maps:**
  * Pantalla interactiva que renderiza un marcador (`Marker`) en el mapa por cada empleado con coordenadas válidas.
  * `title`: Nombre completo del empleado.
  * `snippet`: Puesto/Rol del empleado.
* **Acción en InfoWindow:**
  * Al tocar la ventana de información (InfoWindow) flotante sobre un marcador, la app abre de inmediato la ficha/detalle del empleado para su edición.
* **Botón FloatingActionButton "Mi ubicación" y Cálculo de Distancias:**
  * Botón para centrar el mapa en la ubicación GPS actual del usuario.
  * Al seleccionar la marca de un empleado, calcula dinámicamente y muestra la distancia desde la ubicación actual del usuario hacia el empleado seleccionado (en metros o kilómetros).

---

## Funcionalidades de la Tarea 3.2 Mantenidas

* **Aislamiento de Proyecto:** Conectado a Firebase Console (`empleados-seguro-3-2`) con `app/google-services.json`.
* **Autenticación (Firebase Auth):** Flujos de inicio de sesión, registro y cierre de sesión con correo y contraseña.
* **Notificaciones Push (FCM):** Servicio `FirebaseMessagingService` y gestión de tokens en `usuarios/{uid}`.
* **Monitoreo de Fallos (Crashlytics):** Captura de excepciones, logs personalizados y contexto de usuario en Firebase Crashlytics.

---

## Configuración y Ejecución

1. **Clave de API en `local.properties`:**
   Crea o abre el archivo `local.properties` en la raíz del proyecto y agrega:
   ```properties
   MAPS_API_KEY=AIzaSyTuClaveRealDeGoogleMapsAqui
   ```
2. **Compilar y Ejecutar:**
   Ejecuta la app desde Android Studio en un emulador o dispositivo físico.

---

## Capturas de Pantalla

<img width="1315" height="707" alt="Reporte Crashlytics" src="https://github.com/user-attachments/assets/2927e7fe-7e69-4571-a32e-ce1be58b2947" />
<img width="1316" height="684" alt="Reporte Crashlytics_FireBase" src="https://github.com/user-attachments/assets/5bf90358-75f1-460a-aba8-8cbe91135ece" />
<img width="1080" height="2400" alt="Screenshot_2026-12-01-20-54-10-685_com example tarea31_firebase" src="https://github.com/user-attachments/assets/361f638b-1459-4419-8e0a-8e3de4e82394" />
<img width="1305" height="675" alt="Cap_Permitido" src="https://github.com/user-attachments/assets/3ab73a5e-38af-4425-960a-9901ed11f657" />
<img width="1268" height="630" alt="Cap_Denegado" src="https://github.com/user-attachments/assets/4269d486-273b-47d1-90f0-d02c1b1f1c09" />
