-- ============================================================================
-- V1 · Extensiones y esquemas
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================


CREATE EXTENSION IF NOT EXISTS citext;
CREATE EXTENSION IF NOT EXISTS btree_gist;
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE SCHEMA compartido;       COMMENT ON SCHEMA compartido IS 'Esquema compartido creado al cerrar ABIERTO-30 del MER. Aloja las dos tablas que sirven a varios contextos y no pertenecen a ninguno: el registro de auditoría y los avisos de vencimiento emitidos.';
CREATE SCHEMA seguridad;        COMMENT ON SCHEMA seguridad IS 'Contexto de autenticación: cuentas de acceso, sesiones, recuperación de contraseña e historial criptográfico (MER §5).';
CREATE SCHEMA empleados;        COMMENT ON SCHEMA empleados IS 'Contexto del empleado: ficha, periodos laborales, catálogos administrables, metadatos de campos y solicitudes de habilitación (MER §6).';
CREATE SCHEMA documental;       COMMENT ON SCHEMA documental IS 'Documentos del empleado, sus tipos, vigencias y versionado (MER §7).';
CREATE SCHEMA contratos;        COMMENT ON SCHEMA contratos IS 'Ciclo de vida contractual, plantillas y documentos generados (MER §8).';
CREATE SCHEMA novedades;        COMMENT ON SCHEMA novedades IS 'Novedades de ausentismo, soportes y saldo de vacaciones (MER §9).';
CREATE SCHEMA asistencia;       COMMENT ON SCHEMA asistencia IS 'Marcaciones e integración Hikvision. Bitácora de consulta, sin motor de reglas (MER §10, RN-17, RN-18).';
CREATE SCHEMA seguridad_social; COMMENT ON SCHEMA seguridad_social IS 'Planillas PILA y su cobertura por empleado (MER §11).';
CREATE SCHEMA notificaciones;   COMMENT ON SCHEMA notificaciones IS 'Bandeja interna y configuración de anticipación de alertas (MER §12).';
CREATE SCHEMA biblioteca;       COMMENT ON SCHEMA biblioteca IS 'Bibliotecas documentales genéricas: carpetas, archivos y versionado (MER §14).';
CREATE SCHEMA matrices;         COMMENT ON SCHEMA matrices IS 'Motor genérico de matrices dirigido por metadatos (MER §15, DEC-020, DEC-036).';
CREATE SCHEMA firma;            COMMENT ON SCHEMA firma IS 'Solicitudes de firma digital y evidencia de trazabilidad (MER §16).';
CREATE SCHEMA capacitaciones;   COMMENT ON SCHEMA capacitaciones IS 'Actividades, sesiones, cuestionarios, asistencias, capacitaciones externas e inducciones (MER §17).';
CREATE SCHEMA sst;              COMMENT ON SCHEMA sst IS 'Sistema de Gestión de SST: evaluaciones médicas, profesiograma, salud, reuniones, investigaciones, cambios, indicadores y documentos controlados (MER §18).';
CREATE SCHEMA reportes;         COMMENT ON SCHEMA reportes IS 'Sin tablas. Publica únicamente vistas de solo lectura para lo derivable (MER §21.1, criterio C11).';
