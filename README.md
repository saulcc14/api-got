# api-got — API de gestión de órdenes de transporte

API REST para gestionar órdenes de transporte, conductores y la asignación de conductores a órdenes.

## Ejecutar con Docker

### Requisitos

- Docker
- PostgreSQL con una base de datos llamada `ait-db-test` (las tablas se crean solas al arrancar la API)

### 1. Crear el archivo `.env`

En la raíz del proyecto crea un archivo `.env` con este contenido, cambiando los valores:

```
DB_USER=postgres
DB_PASSWORD=tu-contrasena
JWT_SECRET_KEY=un-secreto-de-al-menos-32-caracteres
JWT_EXPIRATION=PT1H
API_USER=admin
API_PASSWORD=admin123
```

Sin espacios alrededor del `=` ni comillas: Docker los toma como parte del valor.

### 2. Construir la imagen

```
docker build -t api-got:1.0.0 .
```

### 3. Ejecutar el contenedor

```
docker run -d --name api-got -p 8080:8080 --env-file .env -e DB_HOST=host.docker.internal api-got:1.0.0
```

`DB_HOST=host.docker.internal` apunta al PostgreSQL instalado en tu equipo. Si PostgreSQL corre en otro
contenedor, conecta ambos a la misma red de Docker y usa el nombre de ese contenedor.

Para ver los logs:

```
docker logs -f api-got
```

La API está lista cuando aparece `Started ApiGotApplication`.

## Acceder desde Swagger

1. Abre http://localhost:8080/swagger-ui.html
2. En **Autenticación → POST /api/v1/auth/token**, pulsa **Try it out** y envía el usuario y la contraseña
   de `API_USER` y `API_PASSWORD`:
   ```json
   { "username": "admin", "password": "admin123" }
   ```
3. Copia el valor de `accessToken` de la respuesta.
4. Pulsa **Authorize** (arriba a la derecha), pega el token y confirma.

Con eso puedes usar todos los endpoints de órdenes, conductores y asignación. El token vence según
`JWT_EXPIRATION` (una hora con `PT1H`); al vencer, repite los pasos 2 a 4.
