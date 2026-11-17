-- V27 · Retira el esquema matrices.
--
-- Las cinco tablas nunca se usaron: ningún caso de uso construido las lee ni
-- las escribe, y solo tenían la carga inicial de V11 (definiciones y columnas
-- de las matrices de SST). La información de SST y de PILA se organiza como
-- archivos en las carpetas de la biblioteca documental (M11).
--
-- Se borra en orden de dependencia (todas las claves foráneas son RESTRICT) y
-- después el esquema. Ninguna tabla de otro esquema apunta a estas.

DROP TABLE matrices.importacion_matriz;
DROP TABLE matrices.valor_celda;
DROP TABLE matrices.fila_matriz;
DROP TABLE matrices.columna_matriz;
DROP TABLE matrices.definicion_matriz;
DROP SCHEMA matrices;

-- El Diccionario de Datos se genera desde los comentarios: estos tres
-- describían su tabla por referencia a las matrices retiradas.
COMMENT ON TABLE  empleados.elemento_catalogo IS 'Valores de cada catálogo paramétrico. Con texto libre, «Afro», «afrodescendiente» y «Negro» serían tres etnias distintas y ningún gráfico del perfil sociodemográfico podría construirse (DEC-027). INV-CAT-01.';
COMMENT ON TABLE  sst.profesiograma IS 'Profesiograma por cargo (RF-SST-11, CU-090). ENTIDAD PROPIA (DEC-040): sus exámenes requeridos son una lista anidada por cargo, con momento y periodicidad. DESACTIVAR UN CARGO CONSERVA SU PROFESIOGRAMA (INV-PRO-03): los empleados que lo tuvieron conservan la trazabilidad de los exámenes que se les exigieron.';
COMMENT ON TABLE  sst.cambio_sgsst IS 'Matriz de cambios del SG-SST con los siete campos del Anexo G (RF-SST-04). ENTIDAD PROPIA (DEC-040): lleva historial de seguimiento y evidencias adjuntas. La gestión del cambio es obligación expresa del Decreto 1072 de 2015.';

-- La sección del esquema retirado salió del MER, Parte 2, y las siguientes
-- se renumeraron: estos comentarios citan la numeración nueva.
COMMENT ON INDEX asistencia.ix_marcacion_empleado_fecha IS 'Cálculo de horas trabajadas del día (MER §18).';
COMMENT ON INDEX capacitaciones.ix_asistencia_empleado IS 'Histórico de capacitaciones de un empleado (CU-078 FA-01, MER §18).';
COMMENT ON INDEX documental.ix_documento_periodo_tipo IS 'Ficha del empleado y verificación de obligatoriedad (MER §18).';
COMMENT ON INDEX empleados.ix_empleado_estado IS 'Filtro por defecto de RN-04. El MER §18 la señala como la consulta más frecuente del sistema.';
COMMENT ON INDEX empleados.ix_periodo_empleado_estado IS 'MER §18: la segunda consulta más frecuente, resolver el periodo vigente en cada consulta activa.';
COMMENT ON INDEX notificaciones.ix_notificacion_bandeja IS 'Bandeja ordenada con las no leídas destacadas y contador de pendientes (CU-120 FA-03, MER §18).';
COMMENT ON INDEX novedades.ix_novedad_periodo_fechas IS 'Calendario, consolidado y ausentes del día (MER §18).';
COMMENT ON INDEX contratos.ix_contrato_periodo_estado IS 'Contrato vigente e historial (MER §18).';
COMMENT ON INDEX seguridad_social.ix_cobertura_empleado IS 'Planillas que cubren a un empleado, desde su ficha (CU-067 FA-01, MER §18).';
COMMENT ON TABLE compartido.registro_auditoria IS 'Bitácora inmutable de accesos y acciones críticas (RN-07, RF-USR-04, RF-EMP-05, Anexo H). Tabla de SOLO INSERCIÓN: el rol de aplicación no recibe UPDATE ni DELETE, porque una auditoría alterable no prueba nada (INV-AUD-01, CU-005). Ningún asiento contiene contraseñas, credenciales ni tokens, en ningún formato. PARTICIONADA POR RANGO de fecha desde el diseño, como recomienda el MER §18: es la tabla de mayor crecimiento y con retención indefinida (DEC-014) particionar después, con la tabla llena y sin poder borrar nada, es considerablemente más caro.';
COMMENT ON SCHEMA capacitaciones IS 'Actividades, sesiones, cuestionarios, asistencias, capacitaciones externas e inducciones (MER §16).';
COMMENT ON SCHEMA sst IS 'Sistema de Gestión de SST: evaluaciones médicas, profesiograma, salud, reuniones, investigaciones, cambios, indicadores y documentos controlados (MER §17).';
COMMENT ON SCHEMA firma IS 'Solicitudes de firma digital y evidencia de trazabilidad (MER §15).';
COMMENT ON SCHEMA reportes IS 'Sin tablas. Publica únicamente vistas de solo lectura para lo derivable (MER §20.1, criterio C11).';
