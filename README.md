# Kata 5 - Balanceo de carga con NGINX y Consul

## Objetivo

En esta práctica se monta un servicio web que calcula la serie de Fibonacci y se arranca varias veces a la vez. Cada copia en marcha es una réplica. El cliente siempre llama a las mismas direcciones y NGINX reparte las peticiones entre las réplicas.

Hay dos grupos de réplicas, uno para cada versión de la API (v1 y v2), y cada grupo tiene su propia ruta. Las dos versiones comparten el mismo código.

Consul guarda la lista de réplicas y comprueba cada poco si siguen funcionando. NGINX le pregunta a Consul qué réplicas hay, así que se pueden parar y añadir réplicas sin cambiar la configuración ni reiniciar NGINX.

## Vídeo explicativo

PENDIENTE: enlace al vídeo (máximo 7 minutos)

## Dependencias y versiones

- JDK 27
- Maven, que gestiona la compilación y descarga las dependencias a través del pom.xml
- IntelliJ IDEA Community
- Docker Desktop, para arrancar NGINX y Consul
- NGINX 1.30.9 (el descubrimiento dinámico necesita la 1.27.3 o posterior)
- Consul 2.1.0
- Javalin 7.2.4, para el servidor y las rutas
- slf4j-simple 2.0.20, para que Javalin pueda escribir sus mensajes en la consola
- Gson 2.14.0, para escribir el JSON
- JUnit 6.1.3, solo para las pruebas

## Rutas, grupos y réplicas

| Ruta pública | Upstream en NGINX | Nombre en Consul | Réplicas |
| --- | --- | --- | --- |
| http://localhost:9090/api/v1/fibonacci/?n=7 | fibonacci_1 | fibonacci_service_v1 | gengar (8081) y haunter (8082) |
| http://localhost:9090/api/v2/fibonacci/?n=8 | fibonacci_2 | fibonacci_service_v2 | snorlax (8083) y munchlax (8084) |

El parámetro n es la cantidad de números de la serie, entre 1 y 90. Cualquier otra ruta de NGINX devuelve 404.

Cada réplica tiene dos rutas:

| Ruta | Qué hace | Respuesta |
| --- | --- | --- |
| GET /?n=5 | Calcula la serie | 200 con la serie en JSON y la cabecera X-Node con el nombre de la réplica. 400 si n falta, no es un número entero o no está entre 1 y 90 |
| GET /health | Dice si la réplica funciona | 200 con el texto OK |

## Puertos y red

| Puerto | Quién lo usa |
| --- | --- |
| 9090 | NGINX, la entrada pública. Dentro de su contenedor es el 80 |
| 8500 | Consul: su página web y el registro de réplicas |
| 8600 | Consul: el DNS |
| 8081 a 8084 | Las cuatro réplicas |
| 8085 | La réplica gastly, que se añade en la prueba de alta |

NGINX y Consul son contenedores de Docker Compose y comparten su red, por eso NGINX encuentra a Consul con el nombre consul. Las réplicas se ejecutan en el ordenador, fuera de Docker. Los contenedores llegan a ellas con el nombre host.docker.internal, que en Docker Desktop es el propio ordenador.

```
FibonacciClient -> localhost:9090 -> NGINX -> host.docker.internal:8081...8084 -> réplicas
                                       |
                                       +-> consul:8600 (pregunta qué réplicas están sanas)

réplicas -> localhost:8500 -> Consul (se registran al arrancar)
Consul -> host.docker.internal:8081...8084/health (comprueba si funcionan)
```

## Cómo compilar y ejecutar

### 1. Arrancar NGINX y Consul

Con Docker Desktop abierto, desde la carpeta del proyecto:

```bash
cd load-balancer
docker compose up -d
```

### 2. Compilar

1. Abrir la carpeta del proyecto en IntelliJ IDEA.
2. Esperar a que IntelliJ cargue el proyecto Maven y descargue las dependencias.

### 3. Arrancar las réplicas

La clase Main arranca una réplica. Recibe tres argumentos: el nombre de la réplica, el puerto y el nombre del grupo en Consul. En IntelliJ, en Run > Edit Configurations, se crea una configuración de tipo Application para cada réplica, con la clase software.ulpgc.Main y estos argumentos:

| Configuración | Program arguments |
| --- | --- |
| gengar | gengar 8081 fibonacci_service_v1 |
| haunter | haunter 8082 fibonacci_service_v1 |
| snorlax | snorlax 8083 fibonacci_service_v2 |
| munchlax | munchlax 8084 fibonacci_service_v2 |

Se ejecutan las cuatro. En la consola de cada una aparece "Registered in Consul: " con su nombre. En http://localhost:8500 se ven los dos grupos, cada uno con dos réplicas en verde. Pueden tardar unos segundos en ponerse en verde.

Consul guarda las réplicas en memoria. Si se reinicia Consul, hay que volver a arrancar las réplicas para que se registren.

### 4. Arrancar el cliente

Se ejecuta la clase FibonacciClient, que no necesita argumentos. Cada segundo hace una petición a cada ruta y escribe la dirección, el estado, la réplica que respondió y la respuesta:

```
http://localhost:9090/api/v1/fibonacci/?n=7 | 200 | gengar | {"seriesNumber":[0,1,1,2,3,5,8]}
http://localhost:9090/api/v2/fibonacci/?n=8 | 200 | munchlax | {"seriesNumber":[0,1,1,2,3,5,8,13]}
http://localhost:9090/api/v1/fibonacci/?n=7 | 200 | haunter | {"seriesNumber":[0,1,1,2,3,5,8]}
http://localhost:9090/api/v2/fibonacci/?n=8 | 200 | snorlax | {"seriesNumber":[0,1,1,2,3,5,8,13]}
```

Se para con el botón rojo de IntelliJ.

### 5. Parar todo

Se paran las réplicas y el cliente con el botón rojo de IntelliJ. Para parar NGINX y Consul, desde load-balancer:

```bash
docker compose down
```

## Cómo comprobar el reparto, la baja y el alta

Todo se hace con el cliente en marcha y sin tocar NGINX.

1. Reparto: en la ruta v1 se alternan gengar y haunter, y en la v2 se alternan snorlax y munchlax. Las réplicas de una misma ruta devuelven siempre la misma serie.
2. Baja: se para gengar. La ruta v1 sigue respondiendo con haunter y la v2 sigue igual. En http://localhost:8500, gengar pasa a rojo.
3. Alta: se arranca una réplica nueva con los argumentos gastly 8085 fibonacci_service_v1. En la ruta v1 empieza a aparecer gastly.

Los cambios no son inmediatos. Consul comprueba cada réplica cada 5 segundos y NGINX guarda la respuesta del DNS otros 5, así que pueden tardar unos 10 segundos.

También se puede comprobar una ruta suelta y ver la cabecera X-Node desde Git Bash:

```bash
curl -i "http://localhost:9090/api/v1/fibonacci/?n=7"
curl -i "http://localhost:9090/api/v2/fibonacci/?n=8"
```

## Estructura

```
kata5/
├── pom.xml
├── README.md
├── .gitignore
├── load-balancer/
│   ├── compose.yaml
│   └── webservice.conf
└── src/
    ├── main/java/software/ulpgc/
    │   ├── domain/
    │   │   ├── Series.java
    │   │   └── InvalidSizeException.java
    │   ├── application/
    │   │   ├── ports/
    │   │   │   └── CalculateSeries.java
    │   │   └── usecases/
    │   │       └── CalculateSeriesUseCase.java
    │   ├── infrastructure/adapters/
    │   │   ├── in/
    │   │   │   └── FibonacciWebService.java
    │   │   └── out/
    │   │       └── ConsulRegistry.java
    │   ├── Main.java
    │   └── FibonacciClient.java
    └── test/java/software/ulpgc/application/usecases/
        └── CalculateSeriesUseCaseTest.java
```

### Clases y ficheros

- Series: record con los números de la serie. Al añadir un número devuelve una serie nueva y no cambia la original.
- InvalidSizeException: el error de una cantidad de números que no vale.
- CalculateSeries: interfaz con la operación que ofrece la aplicación.
- CalculateSeriesUseCase: calcula la serie y comprueba que la cantidad está entre 1 y 90.
- FibonacciWebService: arranca Javalin, registra las rutas y prepara las respuestas.
- ConsulRegistry: registra la réplica en Consul y le indica cómo comprobar su estado.
- Main: crea las piezas, arranca la web y después registra la réplica. Si Consul no responde, muestra un mensaje y termina.
- FibonacciClient: cliente de prueba. Si una petición falla, lo escribe y sigue con la siguiente.
- compose.yaml: define los contenedores de NGINX y Consul, con sus versiones y puertos.
- webservice.conf: configuración de NGINX, con los dos upstreams y sus rutas.

### Decisiones de diseño

- El dominio y el caso de uso son Java puro: no saben que existen Javalin, Consul ni NGINX.
- El nombre, el puerto y el grupo llegan como argumentos. Así el mismo programa sirve para todas las réplicas de los dos grupos.
- En webservice.conf no aparece ninguna réplica. NGINX las descubre con los registros DNS SRV de Consul, usando zone, resolver, service y resolve.
- La réplica se registra cuando la web ya está en marcha, para que /health pueda responder a Consul.

## Verificación

### Pruebas automatizadas

CalculateSeriesUseCaseTest prueba el cálculo sin arrancar el servidor. Se ejecuta con el botón verde que aparece junto al nombre de la clase, o con mvn test.

| Prueba | Qué demuestra |
| --- | --- |
| firstNumbersOfTheSeriesAreCorrect | Los primeros siete números son correctos |
| minimumSizeReturnsOnlyZero | Con 1 devuelve solo el 0 |
| maximumSizeIsCalculatedWithoutOverflow | Con 90 devuelve 90 números y el último es correcto |
| sizesOutOfRangeAreRejected | Con -1, 0 y 91 da el error previsto |
| addingANumberDoesNotChangeTheOriginalSeries | Añadir un número no cambia la serie original |

### Pruebas del despliegue

Repetición 3, hechas por Claude el 01/01/2027 en Linux, en una copia del proyecto, con JDK 27, Docker, NGINX 1.30.9 y Consul 2.1.0. Se usó el mismo contenedor auxiliar que en la repetición 1. El cliente pidió n=7 en la v1 y n=8 en la v2. Hizo 74 peticiones y todas las respuestas fueron 200.

| Prueba | Resultado |
| --- | --- |
| Reparto | v1 alternó gengar y haunter, y v2 alternó snorlax y munchlax |
| Baja | Se paró gengar. Consul la marcó como caída, v1 siguió solo con haunter, y v2 siguió con snorlax y munchlax |
| Alta | Se arrancó gastly en v1 y a los 6 segundos empezó a alternarse con haunter, sin reiniciar NGINX |

Repetición 2, hechas el 31/12/2026 en Windows con Docker Desktop, con el puerto público 9090. El cliente pidió n=7 en la v1 y n=8 en la v2, y todas las respuestas fueron 200.

| Prueba | Resultado |
| --- | --- |
| Reparto | v1 alternó f1 y f2, y v2 alternó f3 y f4 |
| Baja | Se paró f1. v1 siguió solo con f2, y v2 siguió con f3 y f4 |
| Alta | Se arrancó f5 en v1 y empezó a alternarse con f2 |

Repetición 1, hechas el 30/12/2026 en Linux, en una copia del proyecto con el puerto público 8080, con JDK 27, Docker, NGINX 1.30.9 y Consul 2.1.0. Como allí no hay Docker Desktop, se usó un contenedor auxiliar para que existiera el nombre host.docker.internal.

| Prueba | Resultado |
| --- | --- |
| Reparto | v1 alternó f1 y f2, y v2 alternó f3 y f4, siempre con la misma serie |
| Alta | Con las cuatro en marcha se arrancó f5 en v1 y empezó a recibir peticiones |
| Baja | Se paró f1. Consul la marcó como caída, v1 siguió con f2 y f5 sin ninguna petición fallida, y v2 siguió con f3 y f4 |
| Errores | Por NGINX, n=0 y la falta de n dan 400, y una ruta desconocida da 404 |
| Corte de NGINX | El cliente escribió el fallo, siguió en marcha y se recuperó al volver NGINX |

En las pruebas de la repetición 1, NGINX no se recargó ni se reinició durante el alta ni durante la baja.

## Flujo Git y GitHub

- master: versión final que funciona.
- develop: rama donde se trabaja. Solo se pasa a master cuando todo funciona.
- repetition-1, repetition-2, repetition-3: una rama por repetición, creada al terminarla, con el estado del código en ese momento.

Los commits de cada repetición empiezan por su número (por ejemplo, "Repetition 1: ...").

## Repeticiones de la kata

Cada repetición mantiene los mismos dos upstreams y comprueba el reparto, la baja y el alta de réplicas.

- Repetición 1 (30/12/2026): dos versiones de la API de Fibonacci, con dos réplicas cada una.
- Repetición 2 (31/12/2026): se rehace la configuración de NGINX y Consul con los mismos dos upstreams. Como variación pequeña, el puerto público pasa de 8080 a 9090.
- Repetición 3 (01/01/2027): se rehace otra vez la configuración de NGINX y Consul, con los mismos dos upstreams y el puerto 9090. Como variación pequeña, cambian los nombres de las réplicas: f1, f2, f3, f4 y f5 pasan a ser gengar, haunter, snorlax, munchlax y gastly.

## Uso de IA

He usado Claude (Anthropic) como apoyo en esta repetición. Esto es lo que ha hecho la IA:

- Escribió Main, las respuestas de error 400 de FibonacciWebService, las pruebas y este README.
- Me dio la configuración de Docker y NGINX, a partir del ejemplo de clase.
- Revisó el código e hizo las pruebas del despliegue.
