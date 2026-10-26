# RailTracker · MDAI · Entrega 1

## estudiante
| Nombre | Usuario Git | Partes principales en las que ha trabajado |
|--------|-------------|--------------------------------------------|
| Marcos Arroyo González de la Aleja | `<MarcosArroyo04>` | Todo el proyecto (trabajo individual): modelo, servicio, API REST, vistas Thymeleaf, configuración, formulario de alta y documentación |

## Temática
RailTracker centraliza la información sobre la circulación de trenes en la red ferroviaria: dónde va cada tren, cuándo llegará y si acumula retraso. Está pensada para pasajeros que necesitan planificar transbordos y llegadas, y para aficionados al ferrocarril. Su eslogan: *Todos los trenes, en tiempo real*.

Entidad principal: **Tren**. Atributos: `id`, `codigo`, `operador`, `tipo`, `origen`, `destino`, `horaSalida` (`LocalTime`), `duracionMinutos`, `retrasoMinutos`, `detenido` (`boolean`) y `estado` (`EstadoTren`, asignado por el servicio). Valores calculados: `horaLlegadaProgramada` (salida + duración) y `horaLlegadaEstimada` (ETA: llegada programada + retraso).

El estado sigue un código de colores: `PUNTUAL`, `RETRASO_LEVE`, `RETRASO_GRAVE` y `DETENIDO`. Los umbrales entre puntual, leve y grave son configurables.

## Vídeo de presentación
`<enlace al vídeo narrado>`

## Cómo arrancar
Requisitos: JDK 21.

    ./mvnw spring-boot:run

En Windows (CMD o PowerShell): `mvnw.cmd spring-boot:run`.

Página de inicio: http://localhost:8080/

Para generar el jar y ejecutarlo:

    ./mvnw package
    java -jar target/railtracker-0.0.1-SNAPSHOT.jar

## API REST
| Método | Ruta | Parámetros | Respuesta |
|--------|------|------------|-----------|
| GET | `/api/trenes` | `estado` (opcional): `PUNTUAL`, `RETRASO_LEVE`, `RETRASO_GRAVE` o `DETENIDO` | 200 y lista JSON; sin parámetro, todos los trenes. 400 si el estado no existe |
| GET | `/api/trenes/{id}` | `id` (ruta, número) | 200 y objeto JSON; 404 si no existe; 400 si el id no es un número |
| GET | `/api/trenes/estacion` | `nombre` (obligatorio): texto de la estación, sin distinguir mayúsculas ni tildes | 200 y lista JSON de los trenes que salen de esa estación o llegan a ella, por hora de salida. 400 si falta `nombre` |
| GET | `/api/trenes/retrasados` | `minutos` (opcional, `defaultValue = "10"`) | 200 y lista JSON de los trenes con al menos ese retraso, del más retrasado al menos |

### Ejemplos (salidas reales)
Salidas copiadas del terminal ejecutando la aplicación con JDK 21.

    $ curl -i localhost:8080/api/trenes/1
    HTTP/1.1 200 
    Content-Type: application/json
    Content-Length: 297
    Date: Mon, 26 Oct 2026 00:38:59 GMT

    {"id":1,"codigo":"AVE 03063","operador":"Renfe","tipo":"AVE","origen":"Madrid-Puerta de Atocha","destino":"Sevilla-Santa Justa","horaSalida":"08:00:00","duracionMinutos":155,"retrasoMinutos":0,"detenido":false,"estado":"PUNTUAL","horaLlegadaEstimada":"10:35:00","horaLlegadaProgramada":"10:35:00"}

    $ curl -i "localhost:8080/api/trenes?estado=RETRASO_GRAVE"
    HTTP/1.1 200 
    Content-Type: application/json
    Content-Length: 918
    Date: Mon, 26 Oct 2026 00:38:59 GMT

    [{"id":3,"codigo":"Iryo 06271","operador":"Iryo","tipo":"Alta Velocidad","origen":"Madrid-Puerta de Atocha","destino":"Barcelona-Sants","horaSalida":"10:30:00","duracionMinutos":165,"retrasoMinutos":22,"detenido":false,"estado":"RETRASO_GRAVE","horaLlegadaEstimada":"13:37:00","horaLlegadaProgramada":"13:15:00"},{"id":7,"codigo":"MD 17602","operador":"Renfe","tipo":"Media Distancia","origen":"Mérida","destino":"Sevilla-Santa Justa","horaSalida":"13:10:00","duracionMinutos":225,"retrasoMinutos":35,"detenido":false,"estado":"RETRASO_GRAVE","horaLlegadaEstimada":"17:30:00","horaLlegadaProgramada":"16:55:00"},{"id":9,"codigo":"Intercity 00191","operador":"Renfe","tipo":"Intercity","origen":"Badajoz","destino":"Madrid-Puerta de Atocha","horaSalida":"06:30:00","duracionMinutos":320,"retrasoMinutos":18,"detenido":false,"estado":"RETRASO_GRAVE","horaLlegadaEstimada":"12:08:00","horaLlegadaProgramada":"11:50:00"}]

    $ curl -i localhost:8080/api/trenes/9999
    HTTP/1.1 404 
    Content-Type: application/json
    Transfer-Encoding: chunked
    Date: Mon, 26 Oct 2026 00:38:59 GMT

    {"timestamp":"2026-10-26T00:38:59.654Z","status":404,"error":"Not Found","path":"/api/trenes/9999"}

    $ curl -i localhost:8080/api/trenes/abc
    HTTP/1.1 400 
    Content-Type: application/json
    Transfer-Encoding: chunked
    Date: Mon, 26 Oct 2026 00:38:59 GMT
    Connection: close

    {"timestamp":"2026-10-26T00:38:59.719Z","status":400,"error":"Bad Request","path":"/api/trenes/abc"}

    $ curl -i "localhost:8080/api/trenes/estacion?nombre=caceres"
    HTTP/1.1 200 
    Content-Type: application/json
    Content-Length: 286
    Date: Mon, 26 Oct 2026 00:38:59 GMT

    [{"id":8,"codigo":"Regional 17701","operador":"Renfe","tipo":"Regional","origen":"Cáceres","destino":"Badajoz","horaSalida":"14:20:00","duracionMinutos":95,"retrasoMinutos":9,"detenido":false,"estado":"RETRASO_LEVE","horaLlegadaEstimada":"16:04:00","horaLlegadaProgramada":"15:55:00"}]

    $ curl -s localhost:8080/api/trenes/retrasados
    [{"id":7,"codigo":"MD 17602","operador":"Renfe","tipo":"Media Distancia","origen":"Mérida","destino":"Sevilla-Santa Justa","horaSalida":"13:10:00","duracionMinutos":225,"retrasoMinutos":35,"detenido":false,"estado":"RETRASO_GRAVE","horaLlegadaEstimada":"17:30:00","horaLlegadaProgramada":"16:55:00"},{"id":3,"codigo":"Iryo 06271","operador":"Iryo","tipo":"Alta Velocidad","origen":"Madrid-Puerta de Atocha","destino":"Barcelona-Sants","horaSalida":"10:30:00","duracionMinutos":165,"retrasoMinutos":22,"detenido":false,"estado":"RETRASO_GRAVE","horaLlegadaEstimada":"13:37:00","horaLlegadaProgramada":"13:15:00"},{"id":9,"codigo":"Intercity 00191","operador":"Renfe","tipo":"Intercity","origen":"Badajoz","destino":"Madrid-Puerta de Atocha","horaSalida":"06:30:00","duracionMinutos":320,"retrasoMinutos":18,"detenido":false,"estado":"RETRASO_GRAVE","horaLlegadaEstimada":"12:08:00","horaLlegadaProgramada":"11:50:00"},{"id":5,"codigo":"Avlo 06103","operador":"Renfe","tipo":"Avlo","origen":"Barcelona-Sants","destino":"Madrid-Puerta de Atocha","horaSalida":"12:00:00","duracionMinutos":150,"retrasoMinutos":12,"detenido":true,"estado":"DETENIDO","horaLlegadaEstimada":"14:42:00","horaLlegadaProgramada":"14:30:00"}]

    $ curl -i "localhost:8080/api/trenes/retrasados?minutos=30"
    HTTP/1.1 200 
    Content-Type: application/json
    Content-Length: 301
    Date: Mon, 26 Oct 2026 00:38:59 GMT

    [{"id":7,"codigo":"MD 17602","operador":"Renfe","tipo":"Media Distancia","origen":"Mérida","destino":"Sevilla-Santa Justa","horaSalida":"13:10:00","duracionMinutos":225,"retrasoMinutos":35,"detenido":false,"estado":"RETRASO_GRAVE","horaLlegadaEstimada":"17:30:00","horaLlegadaProgramada":"16:55:00"}]

## Vistas
| Ruta | Qué muestra |
|------|-------------|
| `/` | Portada estática (`static/index.html`) con enlaces a toda la funcionalidad |
| `/trenes` | Panel de circulación: todos los trenes con salida, trayecto, llegada estimada, retraso y estado en colores. Las filas con incidencias aparecen resaltadas |
| `/trenes?estado=RETRASO_LEVE` | El mismo panel filtrado por estado, con el filtro activo resaltado. Si no hay trenes en ese estado, muestra un mensaje |
| `/trenes/{id}` | Ficha detallada de un tren (se llega desde cada fila del panel). 404 si no existe |
| `/trenes/nuevo` | Formulario de alta de un tren (mejora opcional) |

### Mejora opcional: alta con formulario
`GET /trenes/nuevo` muestra un formulario Thymeleaf (`th:object` y `th:field`). `POST /trenes/nuevo` recibe el tren con `@ModelAttribute`, lo guarda a través del servicio (que le asigna id y estado) y aplica Post/Redirect/Get: redirige a `/trenes` con un mensaje flash (`RedirectAttributes`) que se muestra una sola vez. Si falta la hora de salida o la duración no es positiva, vuelve a mostrar el formulario con un error.

    $ curl -i -X POST localhost:8080/trenes/nuevo -d "codigo=AVE 03111" -d "operador=Renfe" -d "tipo=AVE" -d "origen=Madrid-Puerta de Atocha" -d "destino=Badajoz" -d "horaSalida=16:45" -d "duracionMinutos=170" -d "retrasoMinutos=12"
    HTTP/1.1 302 
    Set-Cookie: JSESSIONID=4EFAFC0883B251FD8D51C3113CB93D81; Path=/; HttpOnly
    Location: http://localhost:8080/trenes
    Content-Language: es-ES
    Content-Length: 0
    Date: Mon, 26 Oct 2026 00:39:00 GMT

## Configuración
| Propiedad | Valor por defecto | Efecto |
|-----------|-------------------|--------|
| `railtracker.nombre` | `RailTracker` | Nombre de la aplicación en la cabecera y el título de las vistas |
| `railtracker.red` | `Red ferroviaria española` (escrito `espa\u00F1ola`) | Subtítulo de la cabecera de las vistas |
| `railtracker.retraso.margen-puntualidad` | `5` (también por defecto en `@Value`) | Retraso máximo, en minutos, con el que un tren se considera `PUNTUAL` |
| `railtracker.retraso.umbral-grave` | `15` (también por defecto en `@Value`) | Retraso, en minutos, a partir del cual el retraso es `RETRASO_GRAVE` (por debajo, `RETRASO_LEVE`). Cambia la clasificación en el JSON, en el filtro y en los colores del panel |

Demostración:

    java -jar target/railtracker-0.0.1-SNAPSHOT.jar --railtracker.retraso.umbral-grave=30

Con el valor por defecto (15), el Iryo 06271, con 22 minutos de retraso, es `RETRASO_GRAVE`. Al arrancar con el umbral a 30 pasa a `RETRASO_LEVE` (salida real):

    $ curl -s localhost:8080/api/trenes/3
    {"id":3,"codigo":"Iryo 06271","operador":"Iryo","tipo":"Alta Velocidad","origen":"Madrid-Puerta de Atocha","destino":"Barcelona-Sants","horaSalida":"10:30:00","duracionMinutos":165,"retrasoMinutos":22,"detenido":false,"estado":"RETRASO_LEVE","horaLlegadaEstimada":"13:37:00","horaLlegadaProgramada":"13:15:00"}

En el panel `/trenes` cambia también la leyenda ("retraso grave desde 30 min") y el color de los trenes afectados. Con `--railtracker.retraso.umbral-grave=40`, el filtro "Retraso grave" queda vacío y muestra el mensaje de lista vacía.

Los caracteres no ASCII de `application.properties` se escriben con escapes Unicode (`\u00F1` para la ñ), porque Spring Boot lee ese fichero en ISO-8859-1.

## Decisiones de diseño
- **Por qué esta entidad y estos atributos.** El tren es el concepto central de la propuesta: el mapa, la búsqueda y el seguimiento de viajes giran en torno a él. Los atributos elegidos permiten calcular lo que la aplicación promete, la hora estimada de llegada y el estado según el retraso. La hora se guarda como `LocalTime` para que sumar minutos sea seguro.
- **El estado lo asigna el servicio.** Depende de umbrales configurables y un POJO no debe leer la configuración de Spring. Así la regla de negocio (`clasificar`) vive en un único sitio y el modelo sigue sin anotaciones. Es un `enum` para que solo existan cuatro valores: un estado inválido en la URL produce un 400 automáticamente.
- **Qué consultas propias se han elegido y por qué son útiles.**
  - `/api/trenes/estacion`: es el panel de salidas y llegadas de una estación, una de las funcionalidades de la propuesta. Ignora mayúsculas y tildes porque así escribe la gente en un buscador ("caceres" encuentra "Cáceres").
  - `/api/trenes/retrasados`: lista los trenes más afectados, ordenados por retraso. Es la base de las futuras alertas de retraso con un umbral elegido por el usuario. Por defecto usa 10 minutos.
- **Una lógica, dos presentaciones.** `TrenRestController` (JSON) y `TrenController` (HTML) reciben por constructor el mismo bean `CirculacionService`. Los controladores solo traducen entre HTTP y Java.
- **Qué cambiaría al pasar a base de datos en la entrega 2.** `Tren` pasará a ser una entidad JPA con el id generado por la base de datos. La `CopyOnWriteArrayList` y el `AtomicLong` del servicio se sustituirán por un repositorio de Spring Data JPA, y las consultas propias serán métodos de ese repositorio. Los controladores y las plantillas no cambiarán, porque solo dependen del servicio. Más adelante se añadirán entidades relacionadas (estaciones, líneas, incidencias, viajes de cada usuario) y usuarios para "Mis viajes".
