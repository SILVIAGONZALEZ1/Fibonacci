# Medidor de Proporción Áurea — Fibonacci

Aplicación de escritorio escrita en Java que utiliza la cámara web y OpenCV para detectar un rostro, localizar ojos y buscar una posible sonrisa. Muestra guías visuales basadas en proporciones y en el número áureo, guarda las capturas procesadas y permite consultar las tres mejores fotos del historial.

> **Uso recreativo:** el resultado no mide belleza, salud, personalidad ni emociones reales. La detección de sonrisa identifica patrones visuales y puede fallar por iluminación, orientación, gafas, edad, maquillaje u otras condiciones. No debe usarse para decisiones médicas, laborales, educativas o personales.

## Funciones principales

- **Vista previa en vivo:** muestra el video de la cámara en una interfaz Swing.
- **Detección automática:** dibuja sobre el video:
  - Recuadro verde del rostro.
  - Círculos dorados en los ojos detectados.
  - Línea dorada entre los ojos.
  - Recuadro celeste alrededor de una posible sonrisa.
- **Análisis al presionar “Sacar Foto”:**
  - Captura el fotograma actual.
  - Mejora el contraste en escala de grises.
  - Detecta el rostro de mayor área.
  - Busca el par de ojos más plausible.
  - Busca una señal visual de sonrisa.
  - Calcula una proporción recreativa basada en el ancho del rostro y la distancia entre los ojos.
  - Suma hasta 10 puntos si se detecta una posible sonrisa.
  - Escribe el puntaje final directamente sobre la fotografía procesada.
- **Gráfico de alto puntaje:** si el resultado final supera 90/100, dibuja una corona dorada sobre el rostro.
- **Guías Fibonacci:** añade al resultado:
  - Recuadro verde.
  - Líneas de referencia en 38,2 % y 61,8 %.
  - Espiral dorada aproximada.
  - Identificación visual de ojos y sonrisa.
- **Historial local:** guarda cada resultado en `historial/` como `puntaje_yyyyMMdd_HHmmss_SSS.jpg`.
- **Ranking Top 3:** el botón “🏆 Ver Top 3” muestra las tres fotos con mayor puntaje y fecha.
- **Mensajes motivadores:** selecciona una frase según el puntaje final:
  - 60–75: buen comienzo.
  - 76–89: muy buena armonía.
  - 90–100: brillo Fibonacci nivel leyenda.
- **Ventana de resultados:** muestra la fotografía anotada junto a las medidas aproximadas y una explicación clara del resultado.
- **Procesamiento local:** no envía las imágenes a servidores externos.

## Estado del puntaje

El número áureo usado por la aplicación es:

```text
phi = (1 + √5) / 2 ≈ 1.6180339887
```

El puntaje base compara una relación geométrica entre el ancho del rostro detectado y la distancia entre los ojos con `phi`. La aplicación utiliza una comparación relativa y devuelve un entero entre 0 y 100.

Si se detecta una posible sonrisa, se suman 10 puntos al puntaje base. El máximo final es 100.

Ejemplo:

```text
Puntaje base: 82/100
Sonrisa detectada: sí
Bonus: +10
Puntaje final: 92/100
```

Si no se detecta un rostro, se guarda la fotografía con puntaje 0 y se explica que no fue posible calcular medidas.

## Tecnología

- Java 25.
- Maven con Wrapper incluido.
- Spring Boot 4.2.0.
- Swing para la interfaz gráfica.
- OpenCV 4.9.0-0 para detección y dibujo.
- Webcam Capture 0.3.12 para acceder a la cámara web.
- JUnit 5 para las pruebas.

## Requisitos

- Windows 10/11 recomendado.
- JDK 25 instalado y configurado.
- Maven no es obligatorio si se utiliza el Wrapper.
- Cámara web disponible y habilitada.
- Permisos del sistema para abrir la cámara.
- IntelliJ IDEA recomendado, especialmente para la configuración compartida incluida.

## Estructura del proyecto

```text
Fibonacci/
├── .run/
│   └── Main.run.xml
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── org/example/fibonacci/
│   │   │       ├── Main.java
│   │   │       ├── CalculadoraFibonacci.java
│   │   │       └── FibonacciApplication.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── haarcascade_frontalface_default.xml
│   │       ├── haarcascade_eye.xml
│   │       └── haarcascade_smile.xml
│   └── test/
│       └── java/org/example/fibonacci/
│           └── FibonacciApplicationTests.java
├── historial/
├── pom.xml
├── mvnw.cmd
└── README.md
```

`Main.java` es la clase ejecutable principal. `FibonacciApplication.java` pertenece a la plantilla Spring Boot y no debe usarse como punto de entrada de esta aplicación Swing.

## Recursos OpenCV

Los clasificadores de Haar incluidos son:

| Archivo | Uso |
|---|---|
| `haarcascade_frontalface_default.xml` | Detectar el rostro principal |
| `haarcascade_eye.xml` | Detectar ojos dentro del recuadro facial |
| `haarcascade_smile.xml` | Buscar una posible señal de sonrisa |

Los archivos se empaquetan dentro del JAR mediante `src/main/resources`. No es necesario copiarlos a un directorio externo para ejecutar la aplicación.

## Configuración desde IntelliJ IDEA

1. Abre la carpeta raíz `C:\WORKSPACE\Fibonacci`.
2. Espera a que IntelliJ importe el proyecto Maven.
3. Confirma que el SDK del proyecto sea JDK 25.
4. En la configuración de ejecución debe aparecer `Main`.
5. Ejecuta `org.example.fibonacci.Main`.

La configuración compartida está disponible en:

```text
.run/Main.run.xml
```

Su clase principal es:

```text
org.example.fibonacci.Main
```

## Ejecutar desde PowerShell

Desde la raíz del proyecto:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

Aunque Spring Boot está configurado como dependencia y contiene una clase de arranque, el proyecto ejecuta la interfaz desde `Main`. Esto se mantiene también en la configuración:

```xml
<mainClass>org.example.fibonacci.Main</mainClass>
```

## Crear y ejecutar el JAR

Genera el ejecutable:

```powershell
.\mvnw.cmd clean package
```

Ejecuta:

```powershell
java -jar target\Fibonacci-0.0.1-SNAPSHOT.jar
```

El JAR incluye las dependencias de Spring Boot, OpenCV, Webcam Capture y los clasificadores necesarios.

## Uso paso a paso

1. Ejecuta `Main` desde IntelliJ o inicia el JAR.
2. Concede permisos de cámara a Java si Windows los solicita.
3. Mirá de frente a la cámara con buena iluminación.
4. Mantén el rostro dentro del marco sin movimientos bruscos.
5. Observa la detección en vivo:
   - Verde: rostro.
   - Dorado: ojos.
   - Celeste: posible sonrisa.
6. Presiona **Sacar Foto**.
7. Espera mientras la barra lateral muestra el progreso.
8. Revisa la ventana de resultados:
   - Puntaje base.
   - Bonus por sonrisa.
   - Puntaje final.
   - Medidas aproximadas.
   - Guías y espiral áurea.
   - Frase motivadora.
9. Presiona **🏆 Ver Top 3** para abrir las mejores capturas del historial.

## Información de las fotografías

Las fotografías procesadas se guardan relativamente a la carpeta desde la que se ejecutó el programa.

Ruta predeterminada:

```text
C:\WORKSPACE\Fibonacci\historial\
```

Ejemplo de nombre:

```text
92_20261205_143800_125.jpg
```

Formato:

```text
puntaje_yyyyMMdd_HHmmss_SSS.jpg
```

Cada archivo contiene las marcas visuales generadas por el análisis. El ranking:

1. Ordena primero por puntaje descendente.
2. Si hay empate, ordena por fecha descendente.
3. Muestra solamente las tres primeras entradas válidas.

Los archivos cuyo nombre no cumple el formato esperado no se incluyen en el ranking.

## Pruebas

La suite verifica:

- Cálculo del número áureo.
- Conversión de la proporción a puntaje.
- Medidas positivas y finitas.
- Bonus máximo de sonrisa.
- Límites de los rangos de frases.
- Presencia de los tres clasificadores.
- Carga real de los clasificadores con OpenCV.

Ejecutar todas las pruebas:

```powershell
.\mvnw.cmd test
```

Ejecutar compilación, pruebas y empaquetado:

```powershell
.\mvnw.cmd clean verify
```

## Privacidad y almacenamiento

- Las imágenes se procesan en el equipo local.
- No se implementa envío de fotos a servicios externos.
- Las capturas se conservan en `historial/` hasta que el usuario las elimine manualmente.
- El sistema no inicia sesión ni almacena datos personales además de las fotografías localmente creadas.

## Limitaciones

- OpenCV con clasificadores Haar es una detección clásica y no una identificación emocional avanzada.
- Las detecciones pueden variar con iluminación, distancia, ángulo, gafas o resolución.
- La sonrisa puede detectarse de forma incorrecta.
- Las medidas dependen del tamaño del recuadro detectado y no representan proporciones faciales precisas.
- El puntaje no tiene validez científica ni estética.
- La corona y la espiral son elementos visuales recreativos.
- Windows puede bloquear la cámara si otra aplicación la está utilizando.

## Solución de problemas

### IntelliJ no encuentra `org.example.fibonacci.Main`

- Recarga el proyecto Maven.
- Ejecuta **File → Invalidate Caches / Restart** si IntelliJ conserva índices antiguos.
- Comprueba que la configuración `Main` tenga:

```text
MAIN_CLASS_NAME=org.example.fibonacci.Main
MODULE=Fibonacci
```

### No se encuentra ninguna cámara

- Comprueba que la cámara esté conectada.
- Cierra Zoom, Teams, Skype u otra aplicación que tenga la cámara abierta.
- Da permiso a Java o IntelliJ en la configuración de privacidad de Windows.
- Reinicia el programa después de cambiar los permisos.

### No se detecta el rostro

- Acercate a la cámara.
- Mirá directamente hacia ella.
- Mejora la iluminación frontal.
- Evita contraluz.
- Retira temporalmente obstáculos como gafas oscuras o elementos que cubran gran parte del rostro.

### No se detectan los ojos o la sonrisa

- Mantén una expresión natural y visible.
- No inclines demasiado la cabeza.
- Usa una sonrisa clara si deseas comprobar el bonus.
- Ten en cuenta que el clasificador puede no detectar todas las expresiones.

### El JAR no inicia

Verifica primero la compilación:

```powershell
.\mvnw.cmd clean verify
java -jar target\Fibonacci-0.0.1-SNAPSHOT.jar
```

Confirma que estás usando JDK 25:

```powershell
java -version
```

### Error de memoria o enlazado nativo

- Cierra otras aplicaciones que consuman cámara o memoria.
- Vuelve a ejecutar `clean verify`.
- Ejecuta con JDK 25 de 64 bits y verifica que no haya mezclado arquitecturas.

## Desarrollo

Clases principales:

- `Main.java`: ventana, cámara, detección en vivo, captura, informe, historial y ranking.
- `CalculadoraFibonacci.java`: número áureo, puntaje, bonus y frases.
- `FibonacciApplication.java`: clase Spring Boot generada por plantilla; no es el punto de entrada Swing.

Para modificar las reglas de puntaje, editá `CalculadoraFibonacci.java`.
Para modificar la interfaz, el análisis visual o la detección, editá `Main.java`.

## Compilación rápida

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean verify
.\mvnw.cmd clean package
```
