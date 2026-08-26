-- ============================================================================
-- V12 · Roles, privilegios y propiedad de objetos (RN-19, OWASP A01)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

-- ============================================================================
-- PRIVILEGIOS
-- ============================================================================
DO $roles$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recuca_app')       THEN CREATE ROLE recuca_app       NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recuca_migracion') THEN CREATE ROLE recuca_migracion NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recuca_lectura')   THEN CREATE ROLE recuca_lectura   NOLOGIN; END IF;
END $roles$;

DO $priv$
DECLARE s text;
BEGIN
  FOREACH s IN ARRAY ARRAY['compartido','seguridad','empleados','documental','contratos','novedades',
                           'asistencia','seguridad_social','notificaciones','biblioteca','matrices',
                           'firma','capacitaciones','sst','reportes']
  LOOP
    EXECUTE format('GRANT USAGE ON SCHEMA %I TO recuca_app, recuca_lectura, recuca_migracion', s);
    -- Solo el rol de migración crea objetos. recuca_app y recuca_lectura no
    -- reciben CREATE en ningún esquema: la aplicación no altera su propia
    -- estructura en caliente (OWASP A05, separación de privilegios). Flyway se
    -- conecta con recuca_migracion y es el único que aplica DDL.
    EXECUTE format('GRANT CREATE ON SCHEMA %I TO recuca_migracion', s);
    EXECUTE format('GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA %I TO recuca_app', s);
    EXECUTE format('GRANT SELECT ON ALL TABLES IN SCHEMA %I TO recuca_lectura', s);
    EXECUTE format('GRANT ALL ON ALL TABLES IN SCHEMA %I TO recuca_migracion', s);
    EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT SELECT, INSERT, UPDATE ON TABLES TO recuca_app', s);
    EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT SELECT ON TABLES TO recuca_lectura', s);
  END LOOP;
END $priv$;

-- RN-19 y criterio C6: el rol de aplicación NO recibe DELETE en ningún esquema
-- de negocio. Las dos excepciones documentadas del MER, más la de sesiones, son
-- las únicas que lo requieren y se conceden de forma nominal.
GRANT DELETE ON seguridad.contrasena_anterior            TO recuca_app;
GRANT DELETE ON compartido.aviso_vencimiento_emitido     TO recuca_app;
GRANT DELETE ON seguridad.sesion                         TO recuca_app;

-- RN-07, INV-AUD-01: la bitácora es de solo inserción.
-- OJO: registro_auditoria está particionada. Revocar solo sobre la tabla padre
-- deja el hueco abierto, porque una sentencia dirigida directamente a la
-- partición (UPDATE compartido.registro_auditoria_2026 ...) se valida contra el
-- ACL de la partición, no contra el del padre. Se revoca sobre el padre y sobre
-- todas las particiones existentes.
REVOKE UPDATE ON compartido.registro_auditoria FROM recuca_app;
DO $rev_aud$
DECLARE p regclass;
BEGIN
  FOR p IN SELECT i.inhrelid::regclass FROM pg_inherits i
           WHERE i.inhparent = 'compartido.registro_auditoria'::regclass
  LOOP
    EXECUTE format('REVOKE UPDATE, DELETE, TRUNCATE ON %s FROM recuca_app', p);
  END LOOP;
END $rev_aud$;

-- Y para las particiones FUTURAS: ALTER DEFAULT PRIVILEGES concedería UPDATE a
-- recuca_app sobre cualquier tabla nueva del esquema compartido, incluida una
-- partición creada el año que viene. Esta función es el único camino admitido
-- para crear particiones de la bitácora: crea el rango y deja los privilegios
-- correctos en el mismo acto, de modo que el invariante no dependa de que quien
-- opere la base recuerde revocar.
CREATE FUNCTION compartido.crear_particion_auditoria(p_anio integer)
RETURNS text
LANGUAGE plpgsql
AS $crear$
DECLARE v_nombre text := format('registro_auditoria_%s', p_anio);
BEGIN
  -- Nota operativa: la bitácora tiene partición DEFAULT (registro_auditoria_futuro).
  -- Si esa partición ya contiene filas del año que se va a crear, PostgreSQL
  -- rechaza el CREATE ... PARTITION OF. Por eso la partición del año siguiente
  -- se crea ANTES de que empiece, no después. La tarea programada que la crea
  -- debe ejecutarse en el último trimestre del año en curso.
  IF p_anio < 2026 OR p_anio > 2200 THEN
    RAISE EXCEPTION 'Año fuera de rango razonable: %', p_anio;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
             WHERE n.nspname='compartido' AND c.relname=v_nombre) THEN
    RETURN format('La partición %s ya existía; no se hizo nada.', v_nombre);
  END IF;
  EXECUTE format(
    'CREATE TABLE compartido.%I PARTITION OF compartido.registro_auditoria
       FOR VALUES FROM (%L) TO (%L)',
    v_nombre, format('%s-01-01 00:00:00+00', p_anio), format('%s-01-01 00:00:00+00', p_anio + 1));
  EXECUTE format('REVOKE ALL ON compartido.%I FROM recuca_app', v_nombre);
  EXECUTE format('GRANT SELECT, INSERT ON compartido.%I TO recuca_app', v_nombre);
  EXECUTE format('GRANT SELECT ON compartido.%I TO recuca_lectura', v_nombre);
  EXECUTE format('GRANT ALL ON compartido.%I TO recuca_migracion', v_nombre);
  RETURN format('Partición %s creada con privilegios de solo inserción.', v_nombre);
END $crear$;
COMMENT ON FUNCTION compartido.crear_particion_auditoria(integer) IS
'Crea la partición anual de la bitácora y aplica en el mismo acto los privilegios de solo inserción (RN-07, INV-AUD-01). Es el único camino admitido para crear particiones: hacerlo con un CREATE TABLE suelto haría que ALTER DEFAULT PRIVILEGES concediera UPDATE a recuca_app sobre la partición nueva y el invariante de bitácora inmutable quedaría roto sin que nadie lo notara.';
REVOKE EXECUTE ON FUNCTION compartido.crear_particion_auditoria(integer) FROM PUBLIC;
GRANT  EXECUTE ON FUNCTION compartido.crear_particion_auditoria(integer) TO recuca_migracion;
-- RF-FIR-02, INV-FIR-11: la evidencia de firma no se modifica jamás.
REVOKE UPDATE ON firma.firmante FROM recuca_app;
GRANT  UPDATE (estado, notificado_en, evidencia_identidad, evidencia_fecha_hora,
               evidencia_datos_proveedor, evidencia_huella_documento, motivo_rechazo)
       ON firma.firmante TO recuca_app;
-- INV-IND-S-03: las mediciones históricas no se modifican.
REVOKE UPDATE ON sst.medicion_indicador FROM recuca_app;
-- El historial no destructivo no admite modificación una vez escrito, salvo la
-- bandera que desmarca la versión anterior.
REVOKE UPDATE ON documental.version_documento  FROM recuca_app;
REVOKE UPDATE ON biblioteca.version_archivo    FROM recuca_app;
REVOKE UPDATE ON contratos.documento_contrato  FROM recuca_app;
GRANT  UPDATE (vigente) ON documental.version_documento TO recuca_app;
GRANT  UPDATE (vigente) ON biblioteca.version_archivo   TO recuca_app;
GRANT  UPDATE (vigente) ON contratos.documento_contrato TO recuca_app;

-- ============================================================================
-- PROPIEDAD DE LOS OBJETOS
-- ----------------------------------------------------------------------------
-- Modelo de despliegue: recuca_migracion es el DUEÑO de todo el esquema y la
-- única identidad que aplica DDL (Flyway se conecta con ella). recuca_app solo
-- tiene DML acotado y recuca_lectura solo SELECT. Esta separación es la que
-- sostiene RN-19 y OWASP A05: aunque la aplicación quedara comprometida, no
-- puede alterar su propia estructura, quitarse una restricción ni borrar la
-- bitácora, porque no es dueña de nada.
--
-- El bloque se ejecuta al final y de forma idempotente para que la propiedad
-- sea la correcta INDEPENDIENTEMENTE de con qué identidad se cargue el script:
-- si se carga como superusuario (caso típico en local o en la primera puesta en
-- marcha), sin esto los objetos quedarían del superusuario y operaciones que
-- exigen ser dueño —como adjuntar una partición nueva a la bitácora— fallarían
-- después en producción con un error difícil de diagnosticar.
DO $owner2$
DECLARE
  v_esquemas text[] := ARRAY['compartido','seguridad','empleados','documental','contratos',
                             'novedades','asistencia','seguridad_social','notificaciones',
                             'biblioteca','matrices','firma','capacitaciones','sst','reportes'];
  s text; r record;
BEGIN
  FOREACH s IN ARRAY v_esquemas LOOP
    EXECUTE format('ALTER SCHEMA %I OWNER TO recuca_migracion', s);
  END LOOP;

  FOR r IN SELECT n.nspname, c.relname, c.relkind
           FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
           WHERE n.nspname = ANY (v_esquemas) AND c.relkind IN ('r','p','v','S')
           ORDER BY CASE c.relkind WHEN 'p' THEN 1 WHEN 'r' THEN 2 ELSE 3 END
  LOOP
    IF r.relkind = 'v' THEN
      EXECUTE format('ALTER VIEW %I.%I OWNER TO recuca_migracion', r.nspname, r.relname);
    ELSIF r.relkind = 'S' THEN
      -- Las secuencias de columnas IDENTITY siguen a su tabla y no admiten
      -- ALTER SEQUENCE OWNER TO por separado; se omiten a propósito.
      CONTINUE;
    ELSE
      EXECUTE format('ALTER TABLE %I.%I OWNER TO recuca_migracion', r.nspname, r.relname);
    END IF;
  END LOOP;

  FOR r IN SELECT n.nspname, p.oid::regprocedure AS firma
           FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
           WHERE n.nspname = ANY (v_esquemas)
  LOOP
    EXECUTE format('ALTER FUNCTION %s OWNER TO recuca_migracion', r.firma);
  END LOOP;
END $owner2$;
