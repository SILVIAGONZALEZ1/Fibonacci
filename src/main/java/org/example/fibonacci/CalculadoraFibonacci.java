package org.example.fibonacci;

public final class CalculadoraFibonacci {
    private static final double NUMERO_AUREO = (1 + Math.sqrt(5)) / 2;

    private CalculadoraFibonacci() {
    }

    public static double obtenerNumeroAureo() {
        return NUMERO_AUREO;
    }

    public static int calcularPorcentajeAureo(double anchoCara, double distanciaOjos) {
        if (!Double.isFinite(anchoCara) || !Double.isFinite(distanciaOjos)
                || anchoCara <= 0 || distanciaOjos <= 0) {
            throw new IllegalArgumentException("Las medidas deben ser positivas y finitas.");
        }

        double proporcion = anchoCara / distanciaOjos;
        double diferenciaRelativa = Math.abs(Math.log(proporcion / NUMERO_AUREO));
        return (int) Math.round(Math.min(100, 100 * Math.exp(-2 * diferenciaRelativa)));
    }

    public static int agregarBonusSonrisa(int puntajeBase, boolean sonrisaDetectada) {
        if (puntajeBase < 0 || puntajeBase > 100) {
            throw new IllegalArgumentException("El puntaje base debe estar entre 0 y 100.");
        }
        return sonrisaDetectada ? Math.min(100, puntajeBase + 10) : puntajeBase;
    }

    public static String fraseMotivadora(int puntaje) {
        if (puntaje < 0 || puntaje > 100) {
            throw new IllegalArgumentException("El puntaje debe estar entre 0 y 100.");
        }
        if (puntaje >= 90) {
            return "¡Brillo Fibonacci nivel leyenda!";
        }
        if (puntaje >= 76) {
            return "¡Muy buena armonía, seguí brillando!";
        }
        if (puntaje >= 60) {
            return "¡Buen comienzo, cada rostro es único!";
        }
        return "¡Gracias por participar! Probá con mejor luz y de frente.";
    }
}
