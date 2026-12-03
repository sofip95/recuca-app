package co.recuca.arranque.web;

import java.util.Map;
import java.util.Optional;

/**
 * Traduce el nombre de una restricción de PostgreSQL al mensaje del flujo de
 * excepción que le corresponde.
 *
 * <h2>Por qué esta clase tiene que existir</h2>
 *
 * <p>Las reglas de negocio las hace cumplir la base de datos y no el código
 * (DEC-050): duplicarlas en Java produciría dos verdades que se separan con el
 * tiempo. La contrapartida es que, cuando una regla se incumple, lo que llega a
 * la capa web no es una excepción de dominio con un mensaje pensado para una
 * persona, sino una {@code DataIntegrityViolationException} envolviendo un
 * {@code PSQLException} con un texto en inglés que nombra un índice.</p>
 *
 * <p><b>Sin esta traducción, registrar un empleado con una cédula ya existente
 * devolvía un 500 «Ocurrió un error inesperado».</b> Es exactamente el caso que
 * CU-007 FE-01 describe como un rechazo informado, y el usuario no tenía forma de
 * saber qué había hecho mal. M01 no lo necesitó porque su única restricción de
 * este tipo la comprueba antes el caso de uso; M02 tiene siete.</p>
 *
 * <h2>Por qué se traduce el nombre y no el texto del mensaje</h2>
 *
 * <p>El nombre de la restricción es estable y nuestro: lo elegimos al escribir la
 * migración. El texto del error lo escribe PostgreSQL, cambia entre versiones y
 * depende de la configuración regional del servidor. Emparejar contra el texto
 * sería construir el manejador sobre algo que no controlamos.</p>
 *
 * <p><b>Una restricción que no esté en este mapa produce un 409 genérico</b>, no
 * un 500: la operación se rechazó por una regla de negocio aunque no sepamos
 * redactarla mejor, y decir «conflicto» es más cierto que decir «error interno».
 * Cada módulo nuevo añade aquí sus restricciones.</p>
 */
final class TraduccionDeRestricciones {

    private TraduccionDeRestricciones() {}

    /**
     * Restricción → mensaje para la persona. El mensaje cita el flujo de
     * excepción que lo exige, para que quien lo lea en una traza sepa dónde está
     * especificado.
     */
    private static final Map<String, String> MENSAJES = Map.ofEntries(
            // --- empleados.empleado
            Map.entry("uq_empleado_identidad",
                    "Ya existe un empleado registrado con ese número de documento (CU-007 FE-01, RN-01)."),
            Map.entry("uq_empleado_correo",
                    "Ese correo electrónico ya está registrado en otro empleado y debe ser único (RF-USR-01)."),
            Map.entry("ck_empleado_correo_formato",
                    "El correo electrónico no tiene un formato válido."),
            Map.entry("ck_empleado_expedicion",
                    "La fecha de expedición del documento no puede ser anterior a la de nacimiento (CU-007 FE-03)."),
            Map.entry("ck_empleado_nacimiento",
                    "La fecha de nacimiento no es plausible para un vínculo laboral (CU-007 FE-03)."),
            Map.entry("ck_empleado_salario",
                    "El salario base no puede ser negativo."),
            Map.entry("ck_empleado_personas",
                    "El número de personas a cargo no puede ser negativo."),

            // --- empleados.cargo y catálogos
            Map.entry("uq_cargo_nombre",
                    "Ya existe un cargo con ese nombre (CU-131 FE-01)."),
            Map.entry("uq_elemento_nombre",
                    "Ya existe un valor con ese nombre dentro del mismo catálogo (CU-132 FE-01)."),
            Map.entry("uq_catalogo_codigo",
                    "Ya existe un catálogo con ese código."),
            Map.entry("uq_campo_codigo",
                    "Ya existe un campo del empleado con ese código (RF-EMP-14)."),

            // --- documental.tipo_documento (M03)
            Map.entry("uq_tipo_documento_nombre",
                    "Ya existe un tipo de documento con ese nombre (CU-020 FE-01)."),

            // --- empleados.periodo_laboral
            Map.entry("uq_periodo_uno_vigente",
                    "El empleado ya tiene un periodo laboral vigente; hay que cerrarlo antes de abrir otro (INV-PER-01, RN-13)."),
            Map.entry("uq_periodo_vinculo",
                    "Ya existe un periodo laboral con ese número de vínculo para el empleado."),
            Map.entry("ck_periodo_fechas",
                    "La fecha de retiro no puede ser anterior a la de ingreso (CU-017 FE-02)."),
            Map.entry("ck_periodo_cierre",
                    "Un periodo cerrado debe tener fecha de retiro, y solo un periodo cerrado puede tenerla (INV-PER-05)."),

            // --- seguridad
            Map.entry("uq_cuenta_admin_principal",
                    "Ya existe la cuenta administradora principal del sistema (RN-06, RF-USR-14)."),
            Map.entry("uq_cuenta_empleado",
                    "Ese empleado ya tiene una cuenta de acceso (CU-003 FE-03)."),
            Map.entry("ck_cuenta_respaldo",
                    "La cuenta de respaldo se aprovisiona sin empleado asociado, y toda cuenta que no sea la de respaldo pertenece a un empleado (RF-USR-16)."),

            // --- contratos
            Map.entry("ex_contrato_sin_traslape",
                    "El empleado ya tiene un contrato vigente que se traslapa con esas fechas (INV-CON-02, RN-03)."),
            Map.entry("ck_contrato_indefinido",
                    "Un contrato a término indefinido no lleva fecha de terminación (INV-CON-03)."),
            Map.entry("ck_contrato_fijo",
                    "Un contrato a término fijo exige fecha de terminación (INV-CON-03)."),
            Map.entry("uq_version_plantilla_vigente",
                    "Esa plantilla ya tiene una versión vigente (INV-PLA-02)."),

            // --- biblioteca (M11)
            Map.entry("uq_biblioteca_nombre",
                    "Ya existe una biblioteca con ese nombre (CU-107 FE-01)."),
            Map.entry("uq_carpeta_nombre_en_padre",
                    "Ya existe una carpeta con ese nombre dentro de la misma carpeta contenedora (CU-108 FE-01)."),
            Map.entry("uq_archivo_biblioteca_nombre",
                    "Ya existe un archivo con ese nombre en esta carpeta; súbalo de nuevo para crear una versión "
                    + "en vez de un archivo aparte (RF-BIB-03)."));

    /** Mensaje para la restricción, si la conocemos. */
    static Optional<String> mensajePara(String restriccion) {
        return restriccion == null ? Optional.empty()
                                   : Optional.ofNullable(MENSAJES.get(restriccion));
    }

    /**
     * Extrae el nombre de la restricción del árbol de causas.
     *
     * <p>Se busca por reflexión el {@code getConstraintName()} de
     * {@code PSQLException.getServerErrorMessage()} sin importar el controlador
     * JDBC: el módulo de arranque puede depender de PostgreSQL, pero atarse a su
     * jerarquía de excepciones para leer un nombre no compensa. Si algún día se
     * envuelve de otra forma, este método devuelve vacío y el manejador responde
     * el 409 genérico en lugar de romperse.</p>
     */
    static Optional<String> nombreDeLaRestriccion(Throwable error) {
        // Contador de profundidad y no comparación con la causa propia: comparar
        // `t.getCause() == t` solo detecta ciclos de longitud uno, y un ciclo
        // A → B → A —que los marcos de terceros producen al envolver dos veces—
        // colgaría el hilo de la petición DENTRO del manejador de errores.
        Throwable t = error;
        for (int profundidad = 0; t != null && profundidad < 10; profundidad++, t = t.getCause()) {
            Optional<String> nombre = porReflexion(t);
            if (nombre.isPresent()) {
                return nombre;
            }
        }
        return Optional.empty();
    }

    private static Optional<String> porReflexion(Throwable t) {
        try {
            Object mensajeDelServidor = t.getClass()
                    .getMethod("getServerErrorMessage").invoke(t);
            if (mensajeDelServidor == null) {
                return Optional.empty();
            }
            Object nombre = mensajeDelServidor.getClass()
                    .getMethod("getConstraint").invoke(mensajeDelServidor);
            return Optional.ofNullable((String) nombre).filter(s -> !s.isBlank());
        } catch (ReflectiveOperationException | RuntimeException ignorado) {
            return Optional.empty();
        }
    }
}
