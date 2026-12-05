# Fibonacci

Aplicacion de escritorio Java que captura una imagen con la camara web y usa OpenCV para localizar rostro, ojos y una posible sonrisa.

## Requisitos

- JDK 25
- Una camara web

Los clasificadores de rostro, ojos y sonrisa se incluyen en `src/main/resources`, por lo que no es necesario descargarlos ni copiarlos manualmente. La interfaz muestra el progreso del análisis, las medidas detectadas y una imagen anotada con guías áureas.

La deteccion de sonrisa identifica un patron visual aproximado. Puede fallar por iluminacion, pose, gafas o diferencias entre rostros; no identifica emociones internas ni permite concluir que alguien esta feliz o triste. La comparacion geometrica es recreativa y no mide belleza ni tiene validez cientifica. El procesamiento se realiza localmente.

La cámara dibuja en vivo el rostro, los ojos y una posible sonrisa sin bloquear la interfaz. Al pulsar **Sacar Foto**, se guardan las capturas analizadas como `puntaje_fecha.jpg` en `historial/`; el botón **🏆 Ver Top 3** abre las tres fotos con mayor puntaje. Si el resultado supera 90, la foto incluye una corona y el puntaje anotado.

El puntaje agrega hasta 10 puntos cuando se detecta una sonrisa. Las frases cambian según el rango: 60–75, 76–89 y 90–100. Si no se detecta rostro, la captura se conserva con puntaje cero. Estos resultados son recreativos y no evalúan belleza o emociones reales.

## Ejecutar desde IntelliJ IDEA

Recarga el proyecto Maven y ejecuta la configuracion compartida `Main` desde el menu de configuraciones de ejecucion.

## Compilar y probar

En Windows:

```powershell
.\mvnw.cmd clean verify
```

El JAR ejecutable se genera en `target\Fibonacci-0.0.1-SNAPSHOT.jar` y abre la interfaz de escritorio:

```powershell
java -jar target\Fibonacci-0.0.1-SNAPSHOT.jar
```
