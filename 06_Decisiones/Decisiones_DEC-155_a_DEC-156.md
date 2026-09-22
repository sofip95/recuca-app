# Decisiones DEC-155 y DEC-156 (22 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** arranque de M03 (Gestión
documental) y M04 (Gestión de contratos, simplificado).

Los números (155, 156) se tomaron de `Indice_de_Decisiones`, que registraba 154
decisiones.

---

## DEC-155 — Almacenamiento de archivos en desarrollo: adaptador de filesystem local, no S3 todavía

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
DEC-042 (bucket S3 nativo de Railway en producción), criterio C9 (patrón de
cinco columnas `archivo_*`), DEC-066 (precedente de puerto pequeño), CU-022 a
CU-025, CU-043, CU-034 (fuera de alcance).

**Contexto.** M03 (documentos de empleado) y M04/novedades (soportes de
ausentismo) necesitan guardar archivos desde el primer caso de uso que se
construye (CU-022). El destino de producción es el bucket S3 de Railway
(DEC-042), pero no hay todavía ningún adaptador de almacenamiento en el código:
construirlo requiere elegir contra qué probarlo en desarrollo antes de escribir
la primera línea de dominio.

**Decisión.** Un puerto pequeño (`AlmacenDeArchivos` o equivalente, siguiendo el
precedente de DEC-066) con dos métodos —guardar y leer, sin listar ni borrar,
porque RN-19 nunca borra un archivo, solo dejarlo sin marcar vigente—, implementado
en desarrollo por un adaptador que escribe en una carpeta local del sistema de
archivos y devuelve la misma tupla `archivo_ruta` / `archivo_nombre_original` /
`archivo_formato` / `archivo_tamano_bytes` / `archivo_hash` (SHA-256) que
usaría el adaptador real de S3. El adaptador de Railway queda como trabajo
futuro documentado, no como código a medio escribir.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| MinIO vía Testcontainers | Más fiel a S3, pero añade una dependencia nueva y tiempo de arranque a cada prueba solo para simular un contrato (guardar bytes, devolver ruta+hash) que el puerto ya deja pequeño e intercambiable. Queda anotado como opción si el adaptador de filesystem resulta insuficiente. |
| Bucket real de Railway desde ahora | Mezclaría archivos de prueba con almacenamiento de producción/staging antes de que el resto del sistema esté listo — mismo riesgo que ya evita RN-19 al no permitir borrado físico. |

**Consecuencia.** El puerto se declara desde el dominio de M03/M04; el
adaptador de filesystem vive en la capa externa (`recuca-arranque`), igual que
`NotificadorPorRegistro` (DEC-156). Cambiar a S3 en producción es sustituir el
adaptador, no tocar los casos de uso.

**Riesgo asumido.** El adaptador de filesystem no ejercita las condiciones
reales de un almacenamiento de objetos (latencia de red, consistencia eventual,
permisos del bucket). Se acepta porque el puerto es angosto: el contrato que
prueba el adaptador local es el mismo que tendrá que cumplir el de S3.

---

## DEC-156 — Los trabajos programados de M03/M04 notifican por un adaptador de solo registro hasta que exista M14

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
CU-030 (vencimiento de documentos), CU-037 (vencimiento de contratos), CU-119
(notificaciones), DEC-097/DEC-147 (M14 en el Bloque 2, después de M03/M04),
precedente `NotificadorPorRegistro` / `NotificadorDeSeguridad` (M01).

**Contexto.** CU-030 y CU-037 son trabajos programados que, al detectar un
documento o contrato por vencer, deben notificar al administrador (CU-119). El
mecanismo de notificación es M14, que este mismo ciclo pospuso al Bloque 2
(DEC-097/DEC-147): construir CU-030/CU-037 ahora exige decidir qué hacen con
ese paso mientras M14 no existe.

**Decisión.** Se sigue exactamente el precedente ya construido para M01
(`NotificadorPorRegistro implements NotificadorDeSeguridad`,
`recuca-arranque/.../adaptador/NotificadorPorRegistro.java`): un puerto de
notificación declarado por M03/M04, implementado por un adaptador que escribe
en el log de la aplicación con el prefijo `PENDIENTE M14/...` en vez de dejar
el paso vacío o comentado. El trabajo programado corre completo —detecta,
registra, notifica el evento aunque el canal real no exista— y cuando M14 se
construya, solo se sustituye el adaptador.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Omitir el paso de notificar hasta que M14 exista | Deja CU-030/CU-037 incompletos frente a su propia especificación; un método vacío con un comentario «pendiente» es justo el defecto que el precedente de `NotificadorPorRegistro` ya documentó que quería evitar. |

**Consecuencia.** M03 y M04 quedan funcionalmente completos en este ciclo; solo
el canal de salida (correo/interno) de la notificación se sustituye cuando
llegue M14. El patrón de adaptador «de solo registro» queda usado dos veces en
el proyecto (M01 y ahora M03/M04), lo que lo confirma como el mecanismo estándar
del proyecto para una dependencia declarada pero no construida todavía —no una
solución ad hoc de esta tanda.

**Riesgo asumido.** Mientras M14 no exista, ningún administrador recibe
realmente el aviso de vencimiento fuera de mirar el log del servidor o, cuando
exista, la propia pantalla de vencimientos de M03/M04. Es el mismo trueque que
ya aceptó M01 con `NotificadorPorRegistro`, ahora extendido a dos casos de uso
más.
