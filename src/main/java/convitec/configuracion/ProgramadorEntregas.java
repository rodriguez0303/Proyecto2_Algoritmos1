package convitec.configuracion;

import convitec.web.ServicioWeb;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Activa automáticamente las salidas de las 11:00 y las 15:00 en la sede.
 * Conserva la comprobación de hora en el PlanificadorEntregas original.
 * No utiliza colecciones nativas; el ejecutor solo administra un hilo.
 */
public final class ProgramadorEntregas implements AutoCloseable {
    private static final LocalTime SALIDA_MANANA = LocalTime.of(11, 0);
    private static final LocalTime SALIDA_TARDE = LocalTime.of(15, 0);

    private final ServicioWeb servicio;
    private final Clock reloj;
    private ScheduledExecutorService ejecutor;
    private LocalDateTime ultimoTurno;

    public ProgramadorEntregas(ServicioWeb servicio) {
        this(servicio, Clock.system(ZoneId.of("America/Costa_Rica")));
    }

    /** Reloj inyectable para verificar las dos salidas sin esperar a la hora real. */
    public ProgramadorEntregas(ServicioWeb servicio, Clock reloj) {
        if (servicio == null || reloj == null) {
            throw new IllegalArgumentException("Se requiere servicio y reloj");
        }
        this.servicio = servicio;
        this.reloj = reloj;
    }

    public synchronized void iniciar() {
        if (ejecutor != null) {
            throw new IllegalStateException("El programador ya está activo");
        }
        ejecutor = Executors.newSingleThreadScheduledExecutor(t -> {
            Thread hilo = new Thread(t, "convitec-turnos-entrega");
            hilo.setDaemon(true);
            return hilo;
        });
        ejecutor.scheduleWithFixedDelay(() -> {
            try {
                revisarHorario();
            } catch (RuntimeException e) {
                System.err.println("[ConviTEC] Error al ejecutar salida automática: " + e);
            }
        }, 0, 5, TimeUnit.SECONDS);
    }

    /**
     * Se ejecuta a lo sumo una vez por minuto de salida.
     * Devuelve la cantidad de recorridos completamente entregados.
     */
    public synchronized int revisarHorario() {
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MINUTES);
        LocalTime hora = ahora.toLocalTime();
        if (!hora.equals(SALIDA_MANANA) && !hora.equals(SALIDA_TARDE)) {
            return 0;
        }
        if (ahora.equals(ultimoTurno)) {
            return 0;
        }
        // El planificador maneja a su vez las salidas duplicadas dentro de cada día.
        ultimoTurno = ahora;
        return servicio.ejecutarSalidaProgramada();
    }

    public synchronized void detener() {
        if (ejecutor != null) {
            ejecutor.shutdownNow();
            ejecutor = null;
        }
    }

    @Override
    public void close() {
        detener();
    }
}
