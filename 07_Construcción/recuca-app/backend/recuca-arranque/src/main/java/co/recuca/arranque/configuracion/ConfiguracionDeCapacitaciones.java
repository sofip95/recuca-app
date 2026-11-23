package co.recuca.arranque.configuracion;

import co.recuca.capacitaciones.aplicacion.casodeuso.ConfigurarCuestionario;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConfirmarAsistenciaPorQr;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConsultarCalendario;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConsultarEjecucionDelPlan;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConsultarResultados;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConvocarSesion;
import co.recuca.capacitaciones.aplicacion.casodeuso.GestionarEvidencias;
import co.recuca.capacitaciones.aplicacion.casodeuso.GestionarInducciones;
import co.recuca.capacitaciones.aplicacion.casodeuso.GestionarSesiones;
import co.recuca.capacitaciones.aplicacion.casodeuso.ProgramarActividad;
import co.recuca.capacitaciones.aplicacion.casodeuso.RegistrarAsistenciaManual;
import co.recuca.capacitaciones.aplicacion.casodeuso.RegistrarCapacitacionExterna;
import co.recuca.capacitaciones.aplicacion.casodeuso.ResponderQuiz;
import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.AsistenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.AvisosDeCapacitacion;
import co.recuca.capacitaciones.aplicacion.puerto.CapacitacionExternaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.CodigosQr;
import co.recuca.capacitaciones.aplicacion.puerto.ConvocatoriaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.CuestionarioRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.aplicacion.puerto.EvidenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.InduccionRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.Reloj;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * M09 · Capacitaciones (CU-071 a CU-083, DEC-205). Aparte de
 * {@link ConfiguracionDeCasosDeUso}, que ya pasa de mil líneas; mismo criterio:
 * los casos de uso no conocen Spring y aquí se componen con sus adaptadores.
 */
@Configuration
public class ConfiguracionDeCapacitaciones {

    /** CU-071. */
    @Bean
    public ProgramarActividad programarActividad(ActividadRepositorio actividades, SesionRepositorio sesiones,
            AsistenciaRepositorio asistencias, EvidenciaRepositorio evidencias, ConvocatoriaRepositorio convocatorias,
            EmpleadosParaCapacitaciones empleados, Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new ProgramarActividad(actividades, sesiones, asistencias, evidencias, convocatorias, empleados, auditor,
                transacciones, reloj);
    }

    /** CU-072. */
    @Bean
    public ConsultarCalendario consultarCalendarioDeCapacitaciones(ActividadRepositorio actividades,
            SesionRepositorio sesiones, CuestionarioRepositorio cuestionarios, EmpleadosParaCapacitaciones empleados) {
        return new ConsultarCalendario(actividades, sesiones, cuestionarios, empleados);
    }

    /** CU-073 y la fecha de la sesión; observaciones de CU-080. */
    @Bean
    public GestionarSesiones gestionarSesionesDeCapacitacion(SesionRepositorio sesiones,
            ActividadRepositorio actividades, CodigosQr codigos, Auditor auditor, GestorDeTransacciones transacciones,
            Reloj reloj) {
        return new GestionarSesiones(sesiones, actividades, codigos, auditor, transacciones, reloj);
    }

    /** CU-074. */
    @Bean
    public ConvocarSesion convocarSesion(SesionRepositorio sesiones, ActividadRepositorio actividades,
            ConvocatoriaRepositorio convocatorias, AsistenciaRepositorio asistencias,
            EmpleadosParaCapacitaciones empleados, AvisosDeCapacitacion avisos, CodigosQr codigos, Auditor auditor,
            Reloj reloj) {
        return new ConvocarSesion(sesiones, actividades, convocatorias, asistencias, empleados, avisos, codigos,
                auditor, reloj);
    }

    /** CU-075. */
    @Bean
    public ConfirmarAsistenciaPorQr confirmarAsistenciaPorQr(SesionRepositorio sesiones,
            ActividadRepositorio actividades, AsistenciaRepositorio asistencias, ConvocatoriaRepositorio convocatorias,
            CuestionarioRepositorio cuestionarios, EmpleadosParaCapacitaciones empleados, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new ConfirmarAsistenciaPorQr(sesiones, actividades, asistencias, convocatorias, cuestionarios,
                empleados, auditor, transacciones, reloj);
    }

    /** CU-076 (y el examen de CU-082). */
    @Bean
    public ConfigurarCuestionario configurarCuestionario(CuestionarioRepositorio cuestionarios,
            ActividadRepositorio actividades, InduccionRepositorio inducciones, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new ConfigurarCuestionario(cuestionarios, actividades, inducciones, auditor, transacciones, reloj);
    }

    /** CU-077. */
    @Bean
    public ResponderQuiz responderQuiz(AsistenciaRepositorio asistencias, SesionRepositorio sesiones,
            ActividadRepositorio actividades, CuestionarioRepositorio cuestionarios, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new ResponderQuiz(asistencias, sesiones, actividades, cuestionarios, auditor, transacciones, reloj);
    }

    /** CU-078 y «Mis capacitaciones». */
    @Bean
    public ConsultarResultados consultarResultadosDeCapacitacion(SesionRepositorio sesiones,
            ActividadRepositorio actividades, AsistenciaRepositorio asistencias, ConvocatoriaRepositorio convocatorias,
            CuestionarioRepositorio cuestionarios, CapacitacionExternaRepositorio externas,
            InduccionRepositorio inducciones, EmpleadosParaCapacitaciones empleados, CodigosQr codigos, Reloj reloj) {
        return new ConsultarResultados(sesiones, actividades, asistencias, convocatorias, cuestionarios, externas,
                inducciones, empleados, codigos, reloj);
    }

    /** CU-079. */
    @Bean
    public RegistrarAsistenciaManual registrarAsistenciaManual(SesionRepositorio sesiones,
            ActividadRepositorio actividades, AsistenciaRepositorio asistencias, ConvocatoriaRepositorio convocatorias,
            EmpleadosParaCapacitaciones empleados, Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new RegistrarAsistenciaManual(sesiones, actividades, asistencias, convocatorias, empleados, auditor,
                transacciones, reloj);
    }

    /** CU-080. */
    @Bean
    public GestionarEvidencias gestionarEvidencias(EvidenciaRepositorio evidencias, SesionRepositorio sesiones,
            ActividadRepositorio actividades, AlmacenDeArchivos almacen, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new GestionarEvidencias(evidencias, sesiones, actividades, almacen, auditor, transacciones, reloj);
    }

    /** CU-081. */
    @Bean
    public RegistrarCapacitacionExterna registrarCapacitacionExterna(CapacitacionExternaRepositorio externas,
            EmpleadosParaCapacitaciones empleados, AlmacenDeArchivos almacen, Auditor auditor,
            GestorDeTransacciones transacciones) {
        return new RegistrarCapacitacionExterna(externas, empleados, almacen, auditor, transacciones);
    }

    /** CU-082. */
    @Bean
    public GestionarInducciones gestionarInducciones(InduccionRepositorio inducciones,
            CuestionarioRepositorio cuestionarios, EmpleadosParaCapacitaciones empleados, AvisosDeCapacitacion avisos,
            Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new GestionarInducciones(inducciones, cuestionarios, empleados, avisos, auditor, transacciones, reloj);
    }

    /** CU-083. */
    @Bean
    public ConsultarEjecucionDelPlan consultarEjecucionDelPlan(ActividadRepositorio actividades,
            SesionRepositorio sesiones, Auditor auditor, Reloj reloj) {
        return new ConsultarEjecucionDelPlan(actividades, sesiones, auditor, reloj);
    }
}
