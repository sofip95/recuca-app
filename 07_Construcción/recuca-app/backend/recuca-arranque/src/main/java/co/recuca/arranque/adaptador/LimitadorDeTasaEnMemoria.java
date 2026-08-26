package co.recuca.arranque.adaptador;

import co.recuca.seguridad.aplicacion.puerto.LimitadorDeTasa;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitador de tasa en memoria, con ventana deslizante simple.
 *
 * <p><b>Es suficiente para el despliegue previsto y conviene saber por qué.</b>
 * Recuca corre como una sola instancia (DEC-041, DEC-042): con un único proceso,
 * un contador en memoria ve todas las solicitudes. El día que haya dos
 * instancias detrás de un balanceador, cada una contaría por su lado y el cupo
 * real se duplicaría; ese es el momento de sustituir este adaptador por uno
 * respaldado por Redis o por la propia base. Como es un puerto, el cambio afecta
 * a esta clase y a nada más.</p>
 *
 * <p>Las entradas caducadas se retiran al consultarlas, de modo que el mapa no
 * crece sin límite aunque nadie lo limpie.</p>
 */
@Component
public class LimitadorDeTasaEnMemoria implements LimitadorDeTasa {

    private record Cupo(int usos, Instant expiraEn) {}

    private final Map<String, Cupo> cupos = new ConcurrentHashMap<>();

    @Override
    public boolean permitir(String clave, int maximo, Duration ventana) {
        Instant ahora = Instant.now();
        Cupo resultado = cupos.compute(clave, (k, actual) -> {
            if (actual == null || !ahora.isBefore(actual.expiraEn())) {
                return new Cupo(1, ahora.plus(ventana));
            }
            return new Cupo(actual.usos() + 1, actual.expiraEn());
        });
        return resultado.usos() <= maximo;
    }
}
