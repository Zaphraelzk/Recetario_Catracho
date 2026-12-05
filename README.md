# Recetario Catracho

Aplicación Android para administrar recetas hondureñas. El proyecto contiene una app nativa en Java y una API REST en ASP.NET Core 10 con SQL Server.

## Requisitos

- Android Studio con Android SDK 37 instalado.
- JDK compatible con la versión de Android Gradle Plugin del proyecto (se recomienda JDK 21).
- .NET SDK 10.0.
- SQL Server accesible desde el equipo donde se ejecuta la API.
- Un emulador Android o un teléfono conectado a la misma red local que la computadora que ejecuta la API.

## 1. Configurar y ejecutar la API

1. Abre una terminal en la carpeta `Backend`.
2. Configura la cadena de conexión con User Secrets para no guardar credenciales dentro del repositorio. Sustituye el servidor por el nombre de tu instancia de SQL Server:

   ```powershell
   cd Api
   dotnet user-secrets set "ConnectionStrings:DefaultConnection" "Server=TU_SERVIDOR;Database=RecetarioCatrachoDB;Trusted_Connection=True;TrustServerCertificate=True;MultipleActiveResultSets=True"
   cd ..
   ```

   Para autenticación SQL, usa la cadena de conexión que corresponda a tu servidor y guarda las credenciales únicamente en User Secrets.

3. Restaura los paquetes y aplica las migraciones de Entity Framework Core:

   ```powershell
   dotnet restore .\RecetarioCatracho.sln
   dotnet tool update --global dotnet-ef --version 10.0.14
   dotnet ef database update --project .\Infrastructure\Infrastructure.csproj --startup-project .\Api\Api.csproj
   ```

   Si `dotnet-ef` no está instalado, cambia `dotnet tool update` por `dotnet tool install --global dotnet-ef --version 10.0.14`.

4. Inicia la API usando el perfil HTTP:

   ```powershell
   dotnet run --project .\Api\Api.csproj --launch-profile http
   ```

   El perfil HTTP escucha en `http://0.0.0.0:5137`, lo que permite recibir conexiones desde un teléfono en la misma red local. En el equipo servidor puedes verificar la API en `http://localhost:5137` y consultar la documentación de desarrollo en `/scalar`.

5. Si la API no es accesible desde el teléfono, permite el tráfico entrante del puerto TCP `5137` en el firewall de Windows y comprueba que ambos dispositivos estén conectados a la misma red.

Las fotografías y los videos se guardan en la carpeta `uploads` creada por la API, además de registrarse sus rutas en la base de datos. Conserva esa carpeta al respaldar o mover el backend.

## 2. Configurar y ejecutar la app Android

1. Abre en Android Studio la carpeta `Android`.
2. Espera la sincronización de Gradle e instala los componentes del SDK que solicite Android Studio.
3. Configura la dirección de la API en `Android/app/build.gradle`, en `buildConfigField` llamado `API_BASE_URL`:
   - **Emulador Android:** usa `http://10.0.2.2:5137` para acceder al equipo anfitrión.
   - **Teléfono físico:** usa la dirección IPv4 local de la computadora que ejecuta la API, por ejemplo `http://192.168.1.35:5137`. El ejemplo debe sustituirse por la IP real de esa computadora.
4. Ejecuta la app en un emulador o teléfono. Inicia primero la API y verifica que el dispositivo pueda acceder a ella.

La app usa HTTP durante el desarrollo (`usesCleartextTraffic`). Para publicar la aplicación, configura HTTPS y desactiva el tráfico HTTP sin cifrar.

## Funcionalidades de la Etapa 8

- Selección de fotografías mediante Android Photo Picker, sin pedir permiso general de almacenamiento.
- Reducción de dimensiones y compresión JPEG mediante `Bitmap.compress`; conversión a Base64 con `Base64.NO_WRAP` y envío a `PUT /api/recetas/{id}/imagen-base64`.
- Visualización de imágenes en la lista y en el detalle mediante Glide.
- Selección de un video con Photo Picker o grabación con la cámara del sistema; envío como `MultipartBody.Part` con indicador visual de carga.
- Reproducción del video en el detalle mediante `VideoView`.
- Lectura de ingredientes y pasos con `TextToSpeech` en español. El selector permite cambiar la velocidad mediante `setSpeechRate`.
- Mensajes específicos ante respuestas HTTP `413 Payload Too Large` y `415 Unsupported Media Type`.

## Límites y formatos de archivos

- Fotografías: máximo 5 MB después de la compresión; formatos JPG, PNG o WebP admitidos por la API.
- Videos: máximo 30 MB; la app solicita formato MP4.
- `413`: el archivo supera el límite de tamaño.
- `415`: el formato o tipo de archivo no está admitido.

El lector de voz utiliza los motores de síntesis instalados en Android. Si no hay una voz española disponible, instala los datos de voz en español desde los ajustes de texto a voz del dispositivo.

## Notas de configuración

- La cadena SQL se configura con `dotnet user-secrets`; no debe agregarse a `appsettings.json` ni subirse al repositorio.
- `Android/local.properties` es un archivo local de Android Studio y no se necesita compartirlo.
- Si cambia la IP o el puerto de la API, actualiza `API_BASE_URL` y vuelve a compilar la app.

Enlace del video
https://drive.google.com/file/d/1fNuMb9Q12RxOq62eQVDirUXsTbjnA-sw/view?usp=drive_link

