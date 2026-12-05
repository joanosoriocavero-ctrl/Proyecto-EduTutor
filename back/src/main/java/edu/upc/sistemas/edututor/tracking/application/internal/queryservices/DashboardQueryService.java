package edu.upc.sistemas.edututor.tracking.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.AlertaRiesgoRepository;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.EvaluacionSesionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * HU15 - Indicadores de gestión de tutorías para la coordinación.
 */
@Service
@Transactional(readOnly = true)
public class DashboardQueryService {

    /** Días hacia atrás que abarca el dashboard cuando no se indica "desde". */
    public static final int DIAS_POR_DEFECTO = 30;

    public record HorasTutor(Long tutorId, String nombreCompleto, long sesionesRealizadas, double horas) {}

    public record Dashboard(LocalDate desde, LocalDate hasta,
                            long sesionesProgramadas, long sesionesRealizadas, long sesionesNoAsistio,
                            long sesionesPendientes, long cancelaciones, long cancelacionesTardias,
                            double tasaAsistencia, long totalEvaluaciones, double satisfaccionPromedio,
                            long alertasActivas, long alumnosEnRiesgo, double horasTotales,
                            List<HorasTutor> horasPorTutor) {}

    private static final EnumSet<EstadoAlerta> ACTIVAS = EnumSet.of(EstadoAlerta.ABIERTA, EstadoAlerta.EN_SEGUIMIENTO);

    private final ExternalSchedulingService externalSchedulingService;
    private final ExternalAcademicService externalAcademicService;
    private final EvaluacionSesionRepository evaluacionRepository;
    private final AlertaRiesgoRepository alertaRepository;
    private final Clock clock;

    public DashboardQueryService(ExternalSchedulingService externalSchedulingService,
                                 ExternalAcademicService externalAcademicService,
                                 EvaluacionSesionRepository evaluacionRepository,
                                 AlertaRiesgoRepository alertaRepository, Clock clock) {
        this.externalSchedulingService = externalSchedulingService;
        this.externalAcademicService = externalAcademicService;
        this.evaluacionRepository = evaluacionRepository;
        this.alertaRepository = alertaRepository;
        this.clock = clock;
    }

    /**
     * Indicadores de las sesiones del rango (por defecto, los últimos 30 días). Un rango sin sesiones
     * devuelve todos los indicadores en cero (CA2). Las alertas activas son las vigentes hoy.
     */
    public Dashboard obtener(LocalDate desde, LocalDate hasta) {
        LocalDate fin = hasta != null ? hasta : LocalDate.now(clock);
        LocalDate inicio = desde != null ? desde : fin.minusDays(DIAS_POR_DEFECTO);
        if (inicio.isAfter(fin)) {
            throw new BusinessRuleException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        List<SesionInfo> sesiones = externalSchedulingService.sesionesEntre(inicio, fin);
        Map<String, Long> porEstado = sesiones.stream()
                .collect(Collectors.groupingBy(SesionInfo::estado, Collectors.counting()));
        long realizadas = porEstado.getOrDefault("REALIZADA", 0L);
        long noAsistio = porEstado.getOrDefault("NO_ASISTIO", 0L);
        long pendientes = porEstado.getOrDefault("RESERVADA", 0L);
        long canceladas = porEstado.getOrDefault("CANCELADA", 0L);
        long tardias = porEstado.getOrDefault("CANCELADA_TARDIA", 0L);
        long programadas = realizadas + noAsistio + pendientes;
        double tasaAsistencia = realizadas + noAsistio == 0 ? 0.0
                : redondear(realizadas * 100.0 / (realizadas + noAsistio));

        List<EvaluacionSesion> evaluaciones = evaluacionRepository.findBySesionIdIn(
                sesiones.stream().map(SesionInfo::id).toList());
        double satisfaccion = redondear(evaluaciones.stream()
                .mapToInt(EvaluacionSesion::getPuntuacion).average().orElse(0.0));

        List<AlertaRiesgo> alertasActivas = alertaRepository.findByEstadoIn(ACTIVAS);
        long alumnosEnRiesgo = alertasActivas.stream().map(AlertaRiesgo::getAlumnoId).distinct().count();

        List<HorasTutor> horasPorTutor = horasPorTutor(sesiones);
        double horasTotales = redondear(horasPorTutor.stream().mapToDouble(HorasTutor::horas).sum());

        return new Dashboard(inicio, fin, programadas, realizadas, noAsistio, pendientes, canceladas, tardias,
                tasaAsistencia, evaluaciones.size(), satisfaccion, alertasActivas.size(), alumnosEnRiesgo,
                horasTotales, horasPorTutor);
    }

    /** Horas de sesiones REALIZADAS por tutor, de mayor a menor. */
    private List<HorasTutor> horasPorTutor(List<SesionInfo> sesiones) {
        Map<Long, List<SesionInfo>> realizadasPorTutor = sesiones.stream()
                .filter(s -> "REALIZADA".equals(s.estado()))
                .collect(Collectors.groupingBy(SesionInfo::tutorId));
        if (realizadasPorTutor.isEmpty()) {
            return List.of();
        }
        Map<Long, TutorInfo> tutores = externalAcademicService.fetchTutores(realizadasPorTutor.keySet());
        return realizadasPorTutor.entrySet().stream()
                .map(e -> {
                    TutorInfo t = tutores.get(e.getKey());
                    long minutos = e.getValue().stream().mapToLong(SesionInfo::duracionMinutos).sum();
                    return new HorasTutor(e.getKey(), t == null ? null : t.nombreCompleto(), e.getValue().size(),
                            redondear(minutos / 60.0));
                })
                .sorted(Comparator.comparingDouble(HorasTutor::horas).reversed())
                .toList();
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
