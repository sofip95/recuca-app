-- V30 · Los avisos de vencimiento ya emitidos se leen igual que los nuevos (DEC-212).
--
-- Antes decían «del empleado 13», «2026-12-31» y «aviso de 1 MESES antes».
-- Solo cambia la redacción de avisos de la bandeja: no toca la bitácora ni el
-- estado de lectura, y en una base sin avisos no hace nada.

UPDATE notificaciones.notificacion n
SET descripcion = replace(n.descripcion, 'del empleado ' || e.id || ' ', 'de ' || e.nombres || ' ' || e.apellidos || ' ')
FROM empleados.empleado e
WHERE n.tipo IN ('CONTRATO_PROXIMO_A_VENCER', 'DOCUMENTO_PROXIMO_A_VENCER', 'PERIODO_DE_PRUEBA_POR_VENCER')
  AND e.id = substring(n.descripcion FROM 'del empleado ([0-9]+) ')::bigint;

UPDATE notificaciones.notificacion n
SET descripcion = replace(n.descripcion, 'Un empleado radicó ', e.nombres || ' ' || e.apellidos || ' radicó ')
FROM novedades.novedad_ausentismo a
JOIN empleados.empleado e ON e.id = a.empleado_id
WHERE n.tipo = 'SOLICITUD_AUSENTISMO_PENDIENTE'
  AND n.origen_entidad_id = a.id
  AND n.descripcion LIKE 'Un empleado radicó %';

UPDATE notificaciones.notificacion
SET descripcion = regexp_replace(descripcion,
        '( termina el | vence el | se cumple hoy \(| del | al )([0-9]{4})-([0-9]{2})-([0-9]{2})', '\1\4/\3/\2', 'g')
WHERE tipo IN ('CONTRATO_PROXIMO_A_VENCER', 'DOCUMENTO_PROXIMO_A_VENCER', 'PERIODO_DE_PRUEBA_POR_VENCER',
               'SOLICITUD_AUSENTISMO_PENDIENTE');

UPDATE notificaciones.notificacion
SET descripcion = regexp_replace(regexp_replace(regexp_replace(regexp_replace(descripcion,
        '\(aviso de 1 MESES antes\)', '(aviso con 1 mes de anticipación)'),
        '\(aviso de ([0-9]+) MESES antes\)', '(aviso con \1 meses de anticipación)'),
        '\(aviso de 1 DIAS_CALENDARIO antes\)', '(aviso con 1 día de anticipación)'),
        '\(aviso de ([0-9]+) DIAS_CALENDARIO antes\)', '(aviso con \1 días de anticipación)')
WHERE descripcion LIKE '%(aviso de %';

UPDATE notificaciones.notificacion n
SET descripcion = replace(n.descripcion, t.literal, t.texto)
FROM (VALUES
        ('El contrato TERMINO_FIJO_TIEMPO_PARCIAL de ',       'El contrato a término fijo de tiempo parcial de '),
        ('El contrato TERMINO_FIJO_PRESENCIAL de ',           'El contrato a término fijo presencial de '),
        ('El contrato TERMINO_FIJO_INFERIOR_A_UN_ANO de ',    'El contrato a término fijo inferior a un año de '),
        ('El contrato TERMINO_INDEFINIDO_TIEMPO_PARCIAL de ', 'El contrato a término indefinido de tiempo parcial de '),
        ('El contrato TERMINO_INDEFINIDO de ',                'El contrato a término indefinido de '),
        ('El contrato OCASIONAL_ACCIDENTAL_TRANSITORIO de ',  'El contrato ocasional, accidental o transitorio de '),
        ('olicitud de VACACIONES ',                           'olicitud de vacaciones '),
        ('olicitud de PERMISO ',                              'olicitud de permiso ')
     ) AS t(literal, texto)
WHERE n.tipo IN ('CONTRATO_PROXIMO_A_VENCER', 'SOLICITUD_AUSENTISMO_PENDIENTE', 'SOLICITUD_AUSENTISMO_RESUELTA')
  AND strpos(n.descripcion, t.literal) > 0;
