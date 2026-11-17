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
