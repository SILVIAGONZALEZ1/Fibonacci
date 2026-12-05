package org.example.fibonacci;

import nu.pattern.OpenCV;
import org.opencv.objdetect.CascadeClassifier;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FibonacciApplicationTests {

    @Test
    void clasificadoresOpenCvEstanIncluidosEnElProyecto() {
        assertNotNull(Main.class.getResource("/haarcascade_frontalface_default.xml"));
        assertNotNull(Main.class.getResource("/haarcascade_eye.xml"));
        assertNotNull(Main.class.getResource("/haarcascade_smile.xml"));
    }

    @Test
    void clasificadoresOpenCvSePuedenCargar() throws Exception {
        OpenCV.loadLocally();
        for (String recurso : new String[]{
                "/haarcascade_frontalface_default.xml",
                "/haarcascade_eye.xml",
                "/haarcascade_smile.xml"
        }) {
            Path archivoTemporal = Files.createTempFile("fibonacci-test-cascade-", ".xml");
            try (InputStream entrada = Main.class.getResourceAsStream(recurso)) {
                assertNotNull(entrada);
                Files.copy(entrada, archivoTemporal, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                assertFalse(new CascadeClassifier(archivoTemporal.toString()).empty(), recurso);
            } finally {
                Files.deleteIfExists(archivoTemporal);
            }
        }
    }

    @Test
    void numeroAureoSeCalculaCorrectamente() {
        assertEquals(1.6180339887, CalculadoraFibonacci.obtenerNumeroAureo(), 0.0000001);
    }

    @Test
    void proporcionAureaObtieneElPuntajeMaximo() {
        assertEquals(
                100,
                CalculadoraFibonacci.calcularPorcentajeAureo(
                        100 * CalculadoraFibonacci.obtenerNumeroAureo(),
                        100
                )
        );
    }

    @Test
    void proporcionesCercanasObtienenMejorPuntaje() {
        int cercana = CalculadoraFibonacci.calcularPorcentajeAureo(1.7, 1);
        int lejana = CalculadoraFibonacci.calcularPorcentajeAureo(1, 1);
        assertTrue(cercana > lejana);
        assertTrue(lejana < 50);
    }

    @Test
    void medidasInvalidasSeRechazan() {
        assertThrows(
                IllegalArgumentException.class,
                () -> CalculadoraFibonacci.calcularPorcentajeAureo(0, 10)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> CalculadoraFibonacci.calcularPorcentajeAureo(10, Double.NaN)
        );
    }

    @Test
    void bonusPorSonrisaSumaDiezPuntosSinSuperarCien() {
        assertEquals(85, CalculadoraFibonacci.agregarBonusSonrisa(75, true));
        assertEquals(100, CalculadoraFibonacci.agregarBonusSonrisa(96, true));
        assertEquals(75, CalculadoraFibonacci.agregarBonusSonrisa(75, false));
        assertThrows(
                IllegalArgumentException.class,
                () -> CalculadoraFibonacci.agregarBonusSonrisa(101, true)
        );
    }

    @Test
    void frasesMotivadorasCubrenLosRangosSolicitados() {
        assertTrue(CalculadoraFibonacci.fraseMotivadora(60).contains("Buen comienzo"));
        assertTrue(CalculadoraFibonacci.fraseMotivadora(75).contains("Buen comienzo"));
        assertTrue(CalculadoraFibonacci.fraseMotivadora(76).contains("Muy buena armonía"));
        assertTrue(CalculadoraFibonacci.fraseMotivadora(89).contains("Muy buena armonía"));
        assertTrue(CalculadoraFibonacci.fraseMotivadora(90).contains("leyenda"));
        assertTrue(CalculadoraFibonacci.fraseMotivadora(100).contains("leyenda"));
    }
}
