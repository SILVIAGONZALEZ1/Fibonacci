package org.example.fibonacci;

import com.github.sarxos.webcam.Webcam;
import com.github.sarxos.webcam.WebcamPanel;
import nu.pattern.OpenCV;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.core.MatOfPoint;
import org.opencv.core.MatOfRect;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {
    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());
    private static final Path HISTORIAL = Path.of("historial");
    private static final DateTimeFormatter FECHA_ARCHIVO =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");
    private static final Pattern NOMBRE_HISTORIAL =
            Pattern.compile("^(\\d{1,3})_(\\d{8}_\\d{6}_\\d{3})\\.jpg$");

    private static JFrame ventanaResultado;

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::iniciarAplicacion);
    }

    private static void iniciarAplicacion() {
        try {
            OpenCV.loadLocally();
        } catch (RuntimeException | LinkageError ex) {
            mostrarError("No se pudo iniciar OpenCV: " + ex.getMessage());
            return;
        }

        Webcam webcam;
        try {
            webcam = Webcam.getDefault();
            if (webcam == null) {
                mostrarError("No se encontró ninguna cámara web.");
                return;
            }
            webcam.setViewSize(new Dimension(640, 480));
            if (!webcam.open()) {
                mostrarError("No se pudo abrir la cámara web.");
                return;
            }
        } catch (RuntimeException ex) {
            mostrarError("No se pudo iniciar la cámara: " + ex.getMessage());
            return;
        }

        Color fondo = new Color(18, 24, 38);
        Color panel = new Color(29, 38, 56);
        Color acento = new Color(42, 190, 160);
        Color texto = new Color(232, 238, 247);
        JLabel estado = new JLabel("Cámara lista · Detección en vivo activada");
        estado.setForeground(texto);

        DetectorEnVivo detectorEnVivo;
        try {
            detectorEnVivo = new DetectorEnVivo(webcam, estado);
        } catch (IOException | RuntimeException ex) {
            webcam.close();
            mostrarError("No se pudieron cargar los clasificadores: " + ex.getMessage());
            return;
        }

        JFrame ventana = new JFrame("Medidor de Proporción Áurea · Fibonacci");
        WebcamPanel panelCamara = new WebcamPanel(webcam);
        panelCamara.setPreferredSize(new Dimension(640, 480));
        panelCamara.setPainter(new PainterEnVivo(detectorEnVivo));

        JLabel titulo = new JLabel("FIBONACCI FACE LAB");
        titulo.setForeground(texto);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 23));
        JLabel subtitulo = new JLabel("Proporciones faciales y detección visual en tiempo real");
        subtitulo.setForeground(new Color(160, 174, 196));
        subtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JPanel encabezado = new JPanel();
        encabezado.setLayout(new BoxLayout(encabezado, BoxLayout.Y_AXIS));
        encabezado.setBackground(fondo);
        encabezado.setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));
        encabezado.add(titulo);
        encabezado.add(Box.createVerticalStrut(4));
        encabezado.add(subtitulo);

        JTextArea registro = new JTextArea(
                "DETECCIÓN EN VIVO\n"
                        + "Los recuadros se actualizan automáticamente.\n\n"
                        + "La sonrisa suma hasta 10 puntos al índice geométrico. "
                        + "Es una señal visual aproximada, no confirma una emoción."
        );
        registro.setEditable(false);
        registro.setLineWrap(true);
        registro.setWrapStyleWord(true);
        registro.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        registro.setForeground(texto);
        registro.setBackground(panel);
        registro.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JScrollPane panelRegistro = new JScrollPane(registro);
        panelRegistro.setBorder(BorderFactory.createEmptyBorder());
        panelRegistro.getViewport().setBackground(panel);
        panelRegistro.setPreferredSize(new Dimension(300, 480));
        JPanel panelLateral = new JPanel(new BorderLayout(0, 10));
        panelLateral.setBackground(fondo);
        panelLateral.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 18));
        JLabel tituloInforme = new JLabel("  INFORME Y PROGRESO");
        tituloInforme.setForeground(acento);
        tituloInforme.setFont(new Font("Segoe UI", Font.BOLD, 12));
        panelLateral.add(tituloInforme, BorderLayout.NORTH);
        panelLateral.add(panelRegistro, BorderLayout.CENTER);

        JProgressBar progreso = new JProgressBar();
        progreso.setForeground(acento);
        progreso.setBackground(panel);
        progreso.setBorderPainted(false);
        JLabel nota = new JLabel("Análisis local · Las fotos se guardan en historial/");
        nota.setForeground(new Color(160, 174, 196));
        nota.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        JButton botonFoto = new JButton("  Sacar Foto  ");
        estilizarBoton(botonFoto, acento);
        JButton botonTop = new JButton("🏆 Ver Top 3");
        estilizarBoton(botonTop, new Color(70, 105, 160));
        botonTop.addActionListener(event -> mostrarTopTres(ventana, fondo, panel, acento, texto));

        JPanel botones = new JPanel();
        botones.setOpaque(false);
        botones.setLayout(new BoxLayout(botones, BoxLayout.Y_AXIS));
        botones.add(botonFoto);
        botones.add(Box.createVerticalStrut(8));
        botones.add(botonTop);

        JPanel barraInferior = new JPanel(new BorderLayout(12, 8));
        barraInferior.setBackground(fondo);
        barraInferior.setBorder(BorderFactory.createEmptyBorder(10, 22, 16, 22));
        JPanel estados = new JPanel(new BorderLayout(0, 6));
        estados.setBackground(fondo);
        estados.add(estado, BorderLayout.NORTH);
        estados.add(progreso, BorderLayout.CENTER);
        estados.add(nota, BorderLayout.SOUTH);
        barraInferior.add(estados, BorderLayout.CENTER);
        barraInferior.add(botones, BorderLayout.EAST);

        botonFoto.addActionListener(event -> {
            botonFoto.setEnabled(false);
            botonTop.setEnabled(false);
            detectorEnVivo.setAnalysisBusy(true);
            progreso.setIndeterminate(true);
            registro.setText("ANÁLISIS DE LA CAPTURA\n");
            new SwingWorker<ResultadoAnalisis, String>() {
                @Override
                protected ResultadoAnalisis doInBackground() throws Exception {
                    publish("Capturando imagen...");
                    BufferedImage captura = webcam.getImage();
                    if (captura == null) {
                        throw new IOException("No se pudo obtener una imagen de la cámara.");
                    }

                    Path archivoTemporal = Files.createTempFile("fibonacci-captura-", ".jpg");
                    try {
                        if (!ImageIO.write(captura, "JPG", archivoTemporal.toFile())) {
                            throw new IOException("No se pudo guardar la foto capturada.");
                        }
                        return analizarImagen(archivoTemporal, mensaje -> publish(mensaje));
                    } finally {
                        Files.deleteIfExists(archivoTemporal);
                    }
                }

                @Override
                protected void process(List<String> mensajes) {
                    for (String mensaje : mensajes) {
                        estado.setText(mensaje);
                        registro.append(mensaje + "\n");
                    }
                    registro.setCaretPosition(registro.getDocument().getLength());
                }

                @Override
                protected void done() {
                    try {
                        ResultadoAnalisis resultado = get();
                        estado.setText(resultado.mensaje());
                        registro.append("\n" + resultado.informe());
                        if (resultado.imagenProcesada() != null) {
                            mostrarImagenProcesada(resultado, fondo, panel, acento, texto);
                        }
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        estado.setText("Se interrumpió el análisis.");
                    } catch (ExecutionException ex) {
                        Throwable causa = ex.getCause();
                        estado.setText("Error al analizar la foto: " + causa.getMessage());
                        registro.append("\nNo se pudo completar el análisis.\n");
                    } finally {
                        progreso.setIndeterminate(false);
                        botonFoto.setEnabled(true);
                        botonTop.setEnabled(true);
                        detectorEnVivo.setAnalysisBusy(false);
                    }
                }
            }.execute();
        });

        ventana.setLayout(new BorderLayout());
        ventana.getContentPane().setBackground(fondo);
        ventana.add(encabezado, BorderLayout.NORTH);
        JPanel contenido = new JPanel(new BorderLayout(16, 0));
        contenido.setBackground(fondo);
        contenido.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 0));
        contenido.add(panelCamara, BorderLayout.CENTER);
        contenido.add(panelLateral, BorderLayout.EAST);
        ventana.add(contenido, BorderLayout.CENTER);
        ventana.add(barraInferior, BorderLayout.SOUTH);
        ventana.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        ventana.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent event) {
                detectorEnVivo.close();
                webcam.close();
                if (ventanaResultado != null) {
                    ventanaResultado.dispose();
                    ventanaResultado = null;
                }
            }
        });
        ventana.pack();
        ventana.setMinimumSize(new Dimension(1020, 700));
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }

    private static ResultadoAnalisis analizarImagen(
            Path rutaImagen,
            Consumer<String> informarProgreso
    ) throws IOException {
        informarProgreso.accept("Detectando rostro, ojos y sonrisa...");
        Mat imagen = Imgcodecs.imread(rutaImagen.toString());
        Mat imagenGris = new Mat();
        MatOfRect rostrosDetectados = new MatOfRect();
        MatOfByte imagenCodificada = new MatOfByte();
        Clasificadores clasificadores = Clasificadores.cargar();
        try {
            if (imagen.empty()) {
                throw new IOException("No se pudo leer la foto capturada.");
            }

            Imgproc.cvtColor(imagen, imagenGris, Imgproc.COLOR_BGR2GRAY);
            Imgproc.equalizeHist(imagenGris, imagenGris);
            clasificadores.rostros.detectMultiScale(
                    imagenGris, rostrosDetectados, 1.1, 5, 0, new Size(60, 60), new Size()
            );
            Rect[] rostros = rostrosDetectados.toArray();
            if (rostros.length == 0) {
                int puntaje = 0;
                Imgproc.putText(
                        imagen,
                        "NO SE DETECTO ROSTRO - 0/100",
                        new Point(16, 36),
                        Imgproc.FONT_HERSHEY_SIMPLEX,
                        0.8,
                        new Scalar(0, 215, 255),
                        2,
                        Imgproc.LINE_AA
                );
                if (!Imgcodecs.imencode(".jpg", imagen, imagenCodificada)) {
                    throw new IOException("No se pudo codificar la captura.");
                }
                BufferedImage imagenProcesada = ImageIO.read(
                        new ByteArrayInputStream(imagenCodificada.toArray())
                );
                if (imagenProcesada == null) {
                    throw new IOException("No se pudo crear la captura procesada.");
                }
                Path destino = guardarEnHistorial(imagenProcesada, puntaje);
                String frase = CalculadoraFibonacci.fraseMotivadora(puntaje);
                return new ResultadoAnalisis(
                        frase + " · 0/100",
                        "No se detectó un rostro; no se calcularon proporciones ni bonus de sonrisa.\n"
                                + "Probá mirando de frente y con más iluminación.\n\n"
                                + "Puntaje guardado: 0/100\nFoto: historial/"
                                + destino.getFileName(),
                        imagenProcesada,
                        0
                );
            }

            Rect cara = rostroMasGrande(rostros);
            int altoRegionOjos = Math.max(1, (int) (cara.height * 0.65));
            Mat regionOjos = imagenGris.submat(
                    new Rect(cara.x, cara.y, cara.width, altoRegionOjos)
            );
            MatOfRect ojosDetectados = new MatOfRect();
            Point[] parOjos;
            try {
                clasificadores.ojos.detectMultiScale(
                        regionOjos,
                        ojosDetectados,
                        1.1,
                        5,
                        0,
                        new Size(Math.max(8, cara.width / 12), Math.max(8, cara.height / 12)),
                        new Size(Math.max(9, cara.width / 2), Math.max(9, cara.height / 2))
                );
                parOjos = seleccionarParOjos(ojosDetectados.toArray(), cara, altoRegionOjos);
            } finally {
                regionOjos.release();
                ojosDetectados.release();
            }

            Rect sonrisa = detectarSonrisa(clasificadores.sonrisas, imagenGris, cara);
            dibujarGuiasAureas(imagen, cara);
            dibujarOjos(imagen, parOjos);
            dibujarSonrisa(imagen, sonrisa, cara);

            int puntajeBase = parOjos == null
                    ? 0
                    : CalculadoraFibonacci.calcularPorcentajeAureo(
                            cara.width,
                            distancia(parOjos[0], parOjos[1])
                    );
            int puntajeFinal = CalculadoraFibonacci.agregarBonusSonrisa(
                    puntajeBase,
                    sonrisa != null
            );
            if (puntajeFinal > 90) {
                dibujarCorona(imagen, cara);
            }
            Imgproc.putText(
                    imagen,
                    "PUNTAJE " + puntajeFinal + "/100",
                    new Point(cara.x, Math.min(imagen.rows() - 12, cara.y + cara.height + 28)),
                    Imgproc.FONT_HERSHEY_SIMPLEX,
                    0.75,
                    new Scalar(0, 230, 255),
                    2,
                    Imgproc.LINE_AA
            );

            informarProgreso.accept("Guardando fotografía en el historial...");
            if (!Imgcodecs.imencode(".jpg", imagen, imagenCodificada)) {
                throw new IOException("No se pudo codificar la imagen procesada.");
            }
            BufferedImage imagenProcesada = ImageIO.read(
                    new ByteArrayInputStream(imagenCodificada.toArray())
            );
            if (imagenProcesada == null) {
                throw new IOException("No se pudo generar la fotografía procesada.");
            }

            Path destino = guardarEnHistorial(imagenProcesada, puntajeFinal);

            String frase = CalculadoraFibonacci.fraseMotivadora(puntajeFinal);
            String informe = crearInforme(
                    cara,
                    parOjos,
                    sonrisa,
                    puntajeBase,
                    puntajeFinal,
                    frase,
                    destino.getFileName().toString()
            );
            return new ResultadoAnalisis(
                    frase + " · " + puntajeFinal + "/100",
                    informe,
                    imagenProcesada,
                    puntajeFinal
            );
        } finally {
            imagen.release();
            imagenGris.release();
            rostrosDetectados.release();
            imagenCodificada.release();
        }
    }

    private static Path guardarEnHistorial(BufferedImage imagen, int puntaje) throws IOException {
        Files.createDirectories(HISTORIAL);
        Path destino = HISTORIAL.resolve(
                puntaje + "_" + FECHA_ARCHIVO.format(LocalDateTime.now()) + ".jpg"
        );
        if (!ImageIO.write(imagen, "JPG", destino.toFile())) {
            throw new IOException("No se pudo guardar la foto en el historial.");
        }
        return destino;
    }

    private static String crearInforme(
            Rect cara,
            Point[] parOjos,
            Rect sonrisa,
            int puntajeBase,
            int puntajeFinal,
            String frase,
            String nombreArchivo
    ) {
        String estadoOjos = parOjos == null
                ? "No se detectaron ambos ojos"
                : String.format("Distancia entre centros de ojos: %.1f px", distancia(parOjos[0], parOjos[1]));
        String proporcion = parOjos == null
                ? "Relación rostro/ojos: no disponible"
                : String.format(
                        "Relación ancho facial/distancia ocular: %.3f",
                        cara.width / distancia(parOjos[0], parOjos[1])
                );
        return String.format(
                "RESULTADO%n%s%n%n"
                        + "Puntaje base: %d/100%n"
                        + "Señal de sonrisa: %s (%s)%n"
                        + "Bonus aplicado: %s%n"
                        + "Puntaje final: %d/100%n%n"
                        + "MEDICIONES%n"
                        + "Ancho del rostro detectado: %d px%n"
                        + "%s%n%s%n"
                        + "Número áureo de referencia: %.3f%n%n"
                        + "La sonrisa es una señal visual aproximada, no determina una emoción. "
                        + "El índice geométrico es recreativo y no mide belleza ni salud.%n"
                        + "Foto guardada en: historial/%s",
                frase,
                puntajeBase,
                sonrisa == null ? "no detectada" : "detectada",
                sonrisa == null ? "sin bonus" : "posible sonrisa; +10 puntos",
                sonrisa == null ? "0 puntos" : "+10 puntos (máximo 100)",
                puntajeFinal,
                cara.width,
                estadoOjos,
                proporcion,
                CalculadoraFibonacci.obtenerNumeroAureo(),
                nombreArchivo
        );
    }

    private static void dibujarOjos(Mat imagen, Point[] parOjos) {
        if (parOjos == null) {
            return;
        }
        Imgproc.circle(imagen, parOjos[0], 9, new Scalar(0, 215, 255), 2, Imgproc.LINE_AA);
        Imgproc.circle(imagen, parOjos[1], 9, new Scalar(0, 215, 255), 2, Imgproc.LINE_AA);
        Imgproc.line(imagen, parOjos[0], parOjos[1], new Scalar(0, 215, 255), 2, Imgproc.LINE_AA);
    }

    private static void dibujarSonrisa(Mat imagen, Rect sonrisa, Rect cara) {
        if (sonrisa == null) {
            return;
        }
        int inicioBoca = (int) (cara.height * 0.42);
        Point esquina = new Point(cara.x + sonrisa.x, cara.y + inicioBoca + sonrisa.y);
        Point fin = new Point(esquina.x + sonrisa.width, esquina.y + sonrisa.height);
        Imgproc.rectangle(imagen, esquina, fin, new Scalar(255, 180, 0), 2, Imgproc.LINE_AA);
        Imgproc.putText(
                imagen,
                "SONRISA?",
                new Point(esquina.x, Math.max(18, esquina.y - 6)),
                Imgproc.FONT_HERSHEY_SIMPLEX,
                0.45,
                new Scalar(255, 180, 0),
                2,
                Imgproc.LINE_AA
        );
    }

    private static Rect detectarSonrisa(
            CascadeClassifier detectorSonrisas,
            Mat imagenGris,
            Rect cara
    ) {
        int inicioBoca = (int) (cara.height * 0.42);
        int altoBoca = cara.height - inicioBoca;
        Mat regionBoca = imagenGris.submat(
                new Rect(cara.x, cara.y + inicioBoca, cara.width, altoBoca)
        );
        MatOfRect detecciones = new MatOfRect();
        try {
            detectorSonrisas.detectMultiScale(
                    regionBoca,
                    detecciones,
                    1.7,
                    18,
                    0,
                    new Size(Math.max(24, cara.width / 5), Math.max(12, cara.height / 10)),
                    new Size()
            );
            Rect[] sonrisas = detecciones.toArray();
            if (sonrisas.length == 0) {
                return null;
            }
            return mayorRectangulo(sonrisas);
        } finally {
            regionBoca.release();
            detecciones.release();
        }
    }

    private static Rect rostroMasGrande(Rect[] rostros) {
        return mayorRectangulo(rostros);
    }

    private static Rect mayorRectangulo(Rect[] rectangulos) {
        Rect mayor = rectangulos[0];
        for (Rect actual : rectangulos) {
            if ((long) actual.width * actual.height > (long) mayor.width * mayor.height) {
                mayor = actual;
            }
        }
        return mayor;
    }

    private static Point[] seleccionarParOjos(Rect[] ojos, Rect cara, int altoRegionOjos) {
        Point[] mejorPar = null;
        double mejorCosto = Double.POSITIVE_INFINITY;
        for (int i = 0; i < ojos.length; i++) {
            Point primero = centroOjo(ojos[i], cara);
            for (int j = i + 1; j < ojos.length; j++) {
                Point segundo = centroOjo(ojos[j], cara);
                Point izquierda = primero.x <= segundo.x ? primero : segundo;
                Point derecha = primero.x <= segundo.x ? segundo : primero;
                double separacion = derecha.x - izquierda.x;
                double diferenciaVertical = Math.abs(derecha.y - izquierda.y);
                double centroRelativo = (izquierda.x + derecha.x) / 2 - cara.x;
                if (separacion < cara.width * 0.18
                        || separacion > cara.width * 0.8
                        || diferenciaVertical > altoRegionOjos * 0.2
                        || centroRelativo < cara.width * 0.25
                        || centroRelativo > cara.width * 0.75) {
                    continue;
                }
                double costo = diferenciaVertical / altoRegionOjos
                        + Math.abs(centroRelativo - cara.width / 2.0) / cara.width;
                if (costo < mejorCosto) {
                    mejorCosto = costo;
                    mejorPar = new Point[]{izquierda, derecha};
                }
            }
        }
        return mejorPar;
    }

    private static Point centroOjo(Rect ojo, Rect cara) {
        return new Point(
                cara.x + ojo.x + ojo.width / 2.0,
                cara.y + ojo.y + ojo.height / 2.0
        );
    }

    private static double distancia(Point primero, Point segundo) {
        return Math.hypot(segundo.x - primero.x, segundo.y - primero.y);
    }

    private static void dibujarGuiasAureas(Mat imagen, Rect cara) {
        Scalar guia = new Scalar(0, 215, 255);
        Imgproc.rectangle(
                imagen,
                new Point(cara.x, cara.y),
                new Point(cara.x + cara.width, cara.y + cara.height),
                new Scalar(0, 255, 0),
                2
        );
        for (double division : new double[]{0.382, 0.618}) {
            int x = (int) Math.round(cara.x + cara.width * division);
            int y = (int) Math.round(cara.y + cara.height * division);
            Imgproc.line(imagen, new Point(x, cara.y), new Point(x, cara.y + cara.height), guia, 2);
            Imgproc.line(imagen, new Point(cara.x, y), new Point(cara.x + cara.width, y), guia, 2);
        }

        double radioMaximo = Math.min(cara.width, cara.height) * 0.46;
        double anguloFinal = 6 * Math.PI;
        double crecimiento = 2 * Math.log(CalculadoraFibonacci.obtenerNumeroAureo()) / Math.PI;
        Point centro = new Point(cara.x + cara.width / 2.0, cara.y + cara.height / 2.0);
        List<Point> puntos = new ArrayList<>();
        for (double angulo = 0; angulo <= anguloFinal; angulo += 0.035) {
            double radio = radioMaximo * Math.exp(crecimiento * (angulo - anguloFinal));
            puntos.add(new Point(
                    centro.x + radio * Math.cos(angulo),
                    centro.y + radio * Math.sin(angulo)
            ));
        }
        MatOfPoint espiral = new MatOfPoint();
        try {
            espiral.fromList(puntos);
            Imgproc.polylines(
                    imagen,
                    List.of(espiral),
                    false,
                    new Scalar(255, 220, 0),
                    2,
                    Imgproc.LINE_AA
            );
        } finally {
            espiral.release();
        }
    }

    private static void dibujarCorona(Mat imagen, Rect cara) {
        int ancho = Math.max(44, (int) (cara.width * 0.42));
        int alto = Math.max(24, (int) (cara.height * 0.15));
        int centroX = cara.x + cara.width / 2;
        int baseY = Math.max(alto + 4, cara.y + (int) (cara.height * 0.10));
        Point[] vertices = {
                new Point(centroX - ancho / 2.0, baseY),
                new Point(centroX - ancho * 0.42, baseY - alto * 0.75),
                new Point(centroX - ancho * 0.16, baseY - alto * 0.32),
                new Point(centroX, baseY - alto),
                new Point(centroX + ancho * 0.16, baseY - alto * 0.32),
                new Point(centroX + ancho * 0.42, baseY - alto * 0.75),
                new Point(centroX + ancho / 2.0, baseY)
        };
        MatOfPoint corona = new MatOfPoint(vertices);
        try {
            Imgproc.fillPoly(imagen, List.of(corona), new Scalar(0, 190, 255), Imgproc.LINE_AA, 0);
            Imgproc.polylines(
                    imagen,
                    List.of(corona),
                    true,
                    new Scalar(0, 235, 255),
                    3,
                    Imgproc.LINE_AA
            );
            Imgproc.line(
                    imagen,
                    new Point(centroX - ancho / 2.0, baseY),
                    new Point(centroX + ancho / 2.0, baseY),
                    new Scalar(0, 150, 230),
                    Math.max(3, alto / 7)
            );
        } finally {
            corona.release();
        }
    }

    private static void mostrarTopTres(
            JFrame propietario,
            Color fondo,
            Color panel,
            Color acento,
            Color texto
    ) {
        try {
            List<EntradaHistorial> top = leerTopTres();
            JDialog dialogo = new JDialog(propietario, "🏆 Top 3 del historial", true);
            dialogo.getContentPane().setBackground(fondo);
            JPanel lista = new JPanel();
            lista.setBackground(fondo);
            lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));

            if (top.isEmpty()) {
                JLabel vacio = new JLabel("Todavía no hay fotos. Analizá un rostro para crear el historial.");
                vacio.setForeground(texto);
                vacio.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
                lista.add(vacio);
            } else {
                int puesto = 1;
                for (EntradaHistorial entrada : top) {
                    BufferedImage imagen = ImageIO.read(entrada.archivo().toFile());
                    if (imagen == null) {
                        throw new IOException("No se pudo leer " + entrada.archivo());
                    }
                    JLabel miniatura = new JLabel(new ImageIcon(
                            imagen.getScaledInstance(280, 190, java.awt.Image.SCALE_SMOOTH)
                    ));
                    JLabel datos = new JLabel(String.format(
                            "#%d   %d/100   %s",
                            puesto++,
                            entrada.puntaje(),
                            entrada.fecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
                    ));
                    datos.setForeground(texto);
                    datos.setFont(new Font("Segoe UI", Font.BOLD, 14));
                    JPanel tarjeta = new JPanel(new BorderLayout(12, 6));
                    tarjeta.setBackground(panel);
                    tarjeta.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
                    tarjeta.add(miniatura, BorderLayout.CENTER);
                    tarjeta.add(datos, BorderLayout.SOUTH);
                    tarjeta.setMaximumSize(new Dimension(430, 250));
                    lista.add(tarjeta);
                    lista.add(Box.createVerticalStrut(10));
                }
            }

            JScrollPane scroll = new JScrollPane(lista);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getViewport().setBackground(fondo);
            JLabel titulo = new JLabel("MEJORES RESULTADOS");
            titulo.setForeground(acento);
            titulo.setFont(new Font("Segoe UI", Font.BOLD, 16));
            titulo.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
            dialogo.setLayout(new BorderLayout());
            dialogo.add(titulo, BorderLayout.NORTH);
            dialogo.add(scroll, BorderLayout.CENTER);
            dialogo.setSize(500, 760);
            dialogo.setLocationRelativeTo(propietario);
            dialogo.setVisible(true);
        } catch (IOException ex) {
            mostrarError("No se pudo abrir el historial: " + ex.getMessage());
        }
    }

    private static List<EntradaHistorial> leerTopTres() throws IOException {
        if (!Files.isDirectory(HISTORIAL)) {
            return List.of();
        }
        try (var archivos = Files.list(HISTORIAL)) {
            return archivos
                    .filter(Files::isRegularFile)
                    .map(Main::leerEntradaHistorial)
                    .filter(entrada -> entrada != null)
                    .sorted(Comparator.comparingInt(EntradaHistorial::puntaje).reversed()
                            .thenComparing(EntradaHistorial::fecha, Comparator.reverseOrder()))
                    .limit(3)
                    .toList();
        }
    }

    private static EntradaHistorial leerEntradaHistorial(Path archivo) {
        Matcher matcher = NOMBRE_HISTORIAL.matcher(archivo.getFileName().toString());
        if (!matcher.matches()) {
            return null;
        }
        try {
            int puntaje = Integer.parseInt(matcher.group(1));
            LocalDateTime fecha = LocalDateTime.parse(matcher.group(2), FECHA_ARCHIVO);
            return new EntradaHistorial(archivo, puntaje, fecha);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Nombre de archivo de historial inválido: " + archivo, ex);
            return null;
        }
    }

    private static void mostrarImagenProcesada(
            ResultadoAnalisis resultado,
            Color fondo,
            Color panel,
            Color acento,
            Color texto
    ) {
        if (ventanaResultado != null) {
            ventanaResultado.dispose();
        }
        ventanaResultado = new JFrame("Resultado · " + resultado.puntaje() + "/100");
        JLabel imagen = new JLabel(new javax.swing.ImageIcon(resultado.imagenProcesada()));
        imagen.setHorizontalAlignment(SwingConstants.CENTER);
        imagen.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel panelImagen = new JPanel(new BorderLayout());
        panelImagen.setBackground(fondo);
        panelImagen.add(imagen, BorderLayout.CENTER);

        JLabel titulo = new JLabel("RESULTADO DEL ANÁLISIS");
        titulo.setForeground(acento);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JTextArea informe = new JTextArea(resultado.informe());
        informe.setEditable(false);
        informe.setLineWrap(true);
        informe.setWrapStyleWord(true);
        informe.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        informe.setForeground(texto);
        informe.setBackground(panel);
        informe.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JScrollPane desplazamientoInforme = new JScrollPane(informe);
        desplazamientoInforme.setBorder(BorderFactory.createEmptyBorder());
        desplazamientoInforme.getViewport().setBackground(panel);

        JPanel lateral = new JPanel(new BorderLayout(0, 12));
        lateral.setBackground(fondo);
        lateral.setBorder(BorderFactory.createEmptyBorder(18, 8, 18, 18));
        lateral.add(titulo, BorderLayout.NORTH);
        lateral.add(desplazamientoInforme, BorderLayout.CENTER);
        lateral.setPreferredSize(new Dimension(370, 500));

        JPanel contenido = new JPanel(new BorderLayout(12, 0));
        contenido.setBackground(fondo);
        contenido.add(panelImagen, BorderLayout.CENTER);
        contenido.add(lateral, BorderLayout.EAST);
        ventanaResultado.setLayout(new BorderLayout());
        ventanaResultado.getContentPane().setBackground(fondo);
        ventanaResultado.add(contenido, BorderLayout.CENTER);
        ventanaResultado.setSize(1180, 720);
        ventanaResultado.setLocationRelativeTo(null);
        ventanaResultado.setVisible(true);
    }

    private static List<Rect> detectarCaras(
            CascadeClassifier detector,
            Mat imagenGris
    ) {
        MatOfRect encontrados = new MatOfRect();
        try {
            detector.detectMultiScale(
                    imagenGris, encontrados, 1.1, 5, 0, new Size(60, 60), new Size()
            );
            return List.of(encontrados.toArray());
        } finally {
            encontrados.release();
        }
    }

    private static Overlay detectarEnImagen(
            BufferedImage imagen,
            Clasificadores clasificadores
    ) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(imagen, "JPG", bytes)) {
            throw new IOException("No se pudo convertir el fotograma de la cámara.");
        }
        MatOfByte encoded = new MatOfByte(bytes.toByteArray());
        Mat color = Imgcodecs.imdecode(encoded, Imgcodecs.IMREAD_COLOR);
        Mat gris = new Mat();
        try {
            if (color.empty()) {
                throw new IOException("OpenCV no pudo leer el fotograma de la cámara.");
            }
            Imgproc.cvtColor(color, gris, Imgproc.COLOR_BGR2GRAY);
            Imgproc.equalizeHist(gris, gris);
            List<Rect> caras = detectarCaras(clasificadores.rostros, gris);
            if (caras.isEmpty()) {
                return new Overlay(imagen.getWidth(), imagen.getHeight(), null, null, null);
            }

            Rect cara = rostroMasGrande(caras.toArray(Rect[]::new));
            Point[] ojos = detectarOjosEnRegion(clasificadores.ojos, gris, cara);
            Rect sonrisa = detectarSonrisa(clasificadores.sonrisas, gris, cara);
            return new Overlay(imagen.getWidth(), imagen.getHeight(), cara, ojos, sonrisa);
        } finally {
            encoded.release();
            color.release();
            gris.release();
        }
    }

    private static Point[] detectarOjosEnRegion(CascadeClassifier detector, Mat gris, Rect cara) {
        int alto = Math.max(1, (int) (cara.height * 0.65));
        Mat region = gris.submat(new Rect(cara.x, cara.y, cara.width, alto));
        MatOfRect encontrados = new MatOfRect();
        try {
            detector.detectMultiScale(
                    region,
                    encontrados,
                    1.1,
                    5,
                    0,
                    new Size(Math.max(8, cara.width / 12), Math.max(8, cara.height / 12)),
                    new Size(Math.max(9, cara.width / 2), Math.max(9, cara.height / 2))
            );
            return seleccionarParOjos(encontrados.toArray(), cara, alto);
        } finally {
            region.release();
            encontrados.release();
        }
    }

    private static void dibujarOverlay(
            WebcamPanel panel,
            BufferedImage imagen,
            Graphics2D graphics,
            Overlay overlay
    ) {
        if (overlay == null || overlay.cara() == null) {
            return;
        }
        double scaleX;
        double scaleY;
        double offsetX = 0;
        double offsetY = 0;
        switch (panel.getDrawMode()) {
            case FIT -> {
                double scale = Math.max(
                        (double) overlay.anchoImagen() / panel.getWidth(),
                        (double) overlay.altoImagen() / panel.getHeight()
                );
                double renderWidth = overlay.anchoImagen() / scale;
                double renderHeight = overlay.altoImagen() / scale;
                scaleX = renderWidth / overlay.anchoImagen();
                scaleY = renderHeight / overlay.altoImagen();
                offsetX = (panel.getWidth() - renderWidth) / 2;
                offsetY = (panel.getHeight() - renderHeight) / 2;
            }
            case FILL -> {
                scaleX = (double) panel.getWidth() / overlay.anchoImagen();
                scaleY = (double) panel.getHeight() / overlay.altoImagen();
            }
            case NONE -> {
                scaleX = 1;
                scaleY = 1;
            }
            default -> throw new IllegalStateException("Modo de dibujo de cámara desconocido.");
        }

        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setStroke(new BasicStroke(3f));
        Rect cara = overlay.cara();
        dibujarRectangulo(
                graphics, panel, overlay, cara, offsetX, offsetY, scaleX, scaleY,
                new Color(40, 230, 100)
        );
        if (overlay.ojos() != null) {
            graphics.setColor(new Color(255, 205, 35));
            for (Point ojo : overlay.ojos()) {
                double x = coordenadaX(panel, overlay, ojo.x, offsetX, scaleX);
                double y = offsetY + ojo.y * scaleY;
                double radio = Math.max(5, 8 * Math.min(scaleX, scaleY));
                graphics.draw(new Ellipse2D.Double(x - radio, y - radio, radio * 2, radio * 2));
            }
            double x1 = coordenadaX(panel, overlay, overlay.ojos()[0].x, offsetX, scaleX);
            double x2 = coordenadaX(panel, overlay, overlay.ojos()[1].x, offsetX, scaleX);
            double y1 = offsetY + overlay.ojos()[0].y * scaleY;
            double y2 = offsetY + overlay.ojos()[1].y * scaleY;
            graphics.drawLine((int) x1, (int) y1, (int) x2, (int) y2);
        }
        if (overlay.sonrisa() != null) {
            Rect sonrisa = overlay.sonrisa();
            Rect caraBase = overlay.cara();
            Rect boca = new Rect(
                    caraBase.x + sonrisa.x,
                    caraBase.y + (int) (caraBase.height * 0.42) + sonrisa.y,
                    sonrisa.width,
                    sonrisa.height
            );
            dibujarRectangulo(
                    graphics, panel, overlay, boca, offsetX, offsetY, scaleX, scaleY,
                    new Color(70, 210, 255)
            );
        }
    }

    private static void dibujarRectangulo(
            Graphics2D graphics,
            WebcamPanel panel,
            Overlay overlay,
            Rect rect,
            double offsetX,
            double offsetY,
            double scaleX,
            double scaleY,
            Color color
    ) {
        double x = offsetX + rect.x * scaleX;
        double y = offsetY + rect.y * scaleY;
        double width = rect.width * scaleX;
        double height = rect.height * scaleY;
        if (panel.isMirrored()) {
            x = panel.getWidth() - x - width;
        }
        graphics.setColor(color);
        graphics.draw(new Rectangle2D.Double(x, y, width, height));
    }

    private static double coordenadaX(
            WebcamPanel panel,
            Overlay overlay,
            double x,
            double offsetX,
            double scaleX
    ) {
        double mapped = offsetX + x * scaleX;
        return panel.isMirrored() ? panel.getWidth() - mapped : mapped;
    }

    private static void estilizarBoton(JButton boton, Color color) {
        boton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        boton.setForeground(Color.WHITE);
        boton.setBackground(color);
        boton.setFocusPainted(false);
        boton.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
    }

    private static void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(null, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private record ResultadoAnalisis(
            String mensaje,
            String informe,
            BufferedImage imagenProcesada,
            int puntaje
    ) {
    }

    private record EntradaHistorial(Path archivo, int puntaje, LocalDateTime fecha) {
    }

    private record Overlay(
            int anchoImagen,
            int altoImagen,
            Rect cara,
            Point[] ojos,
            Rect sonrisa
    ) {
    }

    private static final class Clasificadores {
        private final CascadeClassifier rostros;
        private final CascadeClassifier ojos;
        private final CascadeClassifier sonrisas;

        private Clasificadores(
                CascadeClassifier rostros,
                CascadeClassifier ojos,
                CascadeClassifier sonrisas
        ) {
            this.rostros = rostros;
            this.ojos = ojos;
            this.sonrisas = sonrisas;
        }

        private static Clasificadores cargar() throws IOException {
            CascadeClassifier rostros = cargarClasificador("/haarcascade_frontalface_default.xml");
            CascadeClassifier ojos = cargarClasificador("/haarcascade_eye.xml");
            CascadeClassifier sonrisas = cargarClasificador("/haarcascade_smile.xml");
            return new Clasificadores(rostros, ojos, sonrisas);
        }

        private static CascadeClassifier cargarClasificador(String recurso) throws IOException {
            Path temporal = Files.createTempFile("fibonacci-cascade-", ".xml");
            try {
                try (InputStream entrada = Main.class.getResourceAsStream(recurso)) {
                    if (entrada == null) {
                        throw new IOException("No se encontró el recurso " + recurso);
                    }
                    Files.copy(entrada, temporal, StandardCopyOption.REPLACE_EXISTING);
                }
                CascadeClassifier clasificador = new CascadeClassifier(temporal.toString());
                if (clasificador.empty()) {
                    throw new IOException("OpenCV no pudo cargar " + recurso);
                }
                return clasificador;
            } finally {
                Files.deleteIfExists(temporal);
            }
        }

    }

    private static final class DetectorEnVivo implements AutoCloseable {
        private final Webcam webcam;
        private final JLabel estado;
        private final Clasificadores clasificadores;
        private final ScheduledExecutorService ejecutor =
                Executors.newSingleThreadScheduledExecutor(runnable -> {
                    Thread hilo = new Thread(runnable, "fibonacci-live-detector");
                    hilo.setDaemon(true);
                    return hilo;
                });
        private volatile Overlay overlay;
        private volatile boolean analysisBusy;

        private DetectorEnVivo(Webcam webcam, JLabel estado) throws IOException {
            this.webcam = webcam;
            this.estado = estado;
            this.clasificadores = Clasificadores.cargar();
            ejecutor.scheduleWithFixedDelay(this::analizarFotograma, 0, 350, TimeUnit.MILLISECONDS);
        }

        private Overlay overlay() {
            return overlay;
        }

        private void setAnalysisBusy(boolean analysisBusy) {
            this.analysisBusy = analysisBusy;
        }

        private void analizarFotograma() {
            BufferedImage imagen = webcam.getImage();
            if (imagen == null) {
                return;
            }
            try {
                Overlay actualizado = detectarEnImagen(imagen, clasificadores);
                overlay = actualizado;
                String mensaje = actualizado.cara() == null
                        ? "En vivo · Buscando rostro"
                        : actualizado.sonrisa() == null
                                ? "En vivo · Rostro detectado"
                                : "En vivo · Posible sonrisa detectada";
                if (!analysisBusy) {
                    SwingUtilities.invokeLater(() -> {
                        if (!analysisBusy) {
                            estado.setText(mensaje);
                        }
                    });
                }
            } catch (IOException | RuntimeException ex) {
                LOGGER.log(Level.WARNING, "Falló la detección del fotograma en vivo.", ex);
                SwingUtilities.invokeLater(() -> estado.setText("Detección en vivo temporalmente no disponible."));
            }
        }

        @Override
        public void close() {
            ejecutor.shutdownNow();
            overlay = null;
        }
    }

    private static final class PainterEnVivo implements WebcamPanel.Painter {
        private final DetectorEnVivo detector;

        private PainterEnVivo(DetectorEnVivo detector) {
            this.detector = detector;
        }

        @Override
        public void paintPanel(WebcamPanel panel, Graphics2D graphics) {
            panel.getDefaultPainter().paintPanel(panel, graphics);
        }

        @Override
        public void paintImage(WebcamPanel panel, BufferedImage image, Graphics2D graphics) {
            panel.getDefaultPainter().paintImage(panel, image, graphics);
            dibujarOverlay(panel, image, graphics, detector.overlay());
        }
    }
}
