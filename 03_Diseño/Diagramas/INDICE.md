# Índice de diagramas — Recuca

**Última actualización:** 17 nov 2026 · **41 imágenes, 26 fuentes**

> **12 nov 2026.** Se regeneraron desde su fuente, con `@mermaid-js/mermaid-cli` y el tema `neutral`: `MER_04_Documental` (V20 deja `tipo_documento_id` opcional: «Otro»), `CicloDeVidaSolicitudFirma` (sondeo y orden secuencial; la nota de nomenclatura ya no dice «arreglarlo al empezar M15») y `CicloDeVidaContrato` (periodo de prueba, DEC-195). Los demás MER se compararon contra la base con V25 y no cambian. **Los quince diagramas dibujados a mano no se revisaron en esta pasada**: siguen describiendo el diseño de agosto.

> **17 nov 2026.** Tres mapas de contexto (`MapaContextosDelimitados`, `MapaContextosBloque3`, `MapaContextosBloque4`) se reescribieron como fuente Mermaid y se regeneraron, y `MER_00_MapaDeEsquemas` se regeneró con los 14 esquemas actuales.

Este índice existe porque los diagramas exportados desde Mermaid Live llegan con el nombre
`Untitled diagram-<fecha>.png`. Un PNG sin nombre es un diagrama perdido: nadie sabe si sigue
vigente ni qué documento lo referencia. Todo diagrama nuevo se renombra **antes** de guardarse aquí.

## Convención de nombres

| Prefijo | Contenido | Notación |
|---|---|---|
| `MER_NN_*` | Modelo entidad-relación del esquema físico, un archivo por módulo | `erDiagram` de Mermaid, generado desde `pg_catalog` |
| `Contexto*` | Modelo de dominio de un contexto delimitado: agregados, entidades, objetos de valor y enumeraciones | Diagrama de clases UML 2.5 |
| `MapaContextos*` | Dependencias entre contextos y con sistemas externos | Diagrama de contexto |
| `CicloDeVida*` | Ciclo de vida de un agregado | Máquina de estados UML 2.5 |
| `DESP_NN_*` | Despliegue e infraestructura | Diagrama de despliegue |

## Modelo entidad-relación (15)

| Archivo | Contenido |
|---|---|
| `MER_00_MapaDeEsquemas.png` | Los 14 esquemas PostgreSQL y sus dependencias |
| `MER_01_RelacionesNucleo.png` | Empleado → periodo laboral → todo lo demás; vista transversal del núcleo |
| `MER_02_Empleados.png` | Esquema `empleados` |
| `MER_03_Seguridad_Compartido.png` | Esquemas `seguridad` y `compartido` |
| `MER_04_Documental.png` | Esquema `documental` |
| `MER_05_Contratos.png` | Esquema `contratos` |
| `MER_06_Novedades.png` | Esquema `novedades` |
| `MER_07_Asistencia.png` | Esquema `asistencia` |
| `MER_08_SeguridadSocial.png` | Esquema `seguridad_social` |
| `MER_09_Capacitaciones.png` | Esquema `capacitaciones` |
| `MER_10_SST_Salud.png` | Esquema `sst`, vertiente de salud ocupacional |
| `MER_11_SST_Gestion.png` | Esquema `sst`, vertiente de gestión del SG-SST |
| `MER_12_Biblioteca.png` | Esquema `biblioteca` |
| `MER_14_Notificaciones.png` | Esquema `notificaciones` |
| `MER_15_Firma.png` | Esquema `firma` |

Los fuentes `.mmd` están en `fuente/`. **Estos quince se generan desde el catálogo de la base**
con `Esquema\gen_mer.py`, no se dibujan a mano: si el esquema cambia y el diagrama no, el diagrama
está mal y se regenera (ver `MER_Recuca_Parte3_Diagramas`).

**Otros once diagramas también se generan** y tienen su fuente en `fuente/`: las cinco máquinas de
estado derivadas de las restricciones `CHECK` del esquema, los dos diagramas de clases de M09 y M10,
el de despliegue y tres mapas de contexto. En total, `fuente/` contiene 26 archivos `.mmd`.

Los quince restantes —contexto, el mapa del bloque 2 y los dos ciclos de vida más antiguos— **se
dibujaron a mano** y no tienen fuente: describen el dominio y las fronteras entre módulos, que no son
derivables de la base. Hay que actualizarlos a mano cuando el diseño cambie, y son los únicos que
pueden quedar desactualizados sin que nada lo delate.

## Modelo de dominio por contexto (14)

| Archivo | Módulo | Agregados raíz que contiene |
|---|---|---|
| `ContextoEmpleados.png` | M02 | `Empleado`, `PeriodoLaboral`, `Cargo` |
| `ContextoSeguridad.png` | M01 | `CuentaAcceso`, `Sesion`, `TokenRecuperacion` |
| `ContextoDocumental.png` | M03 | `DocumentoEmpleado`, `TipoDocumento` |
| `ContextoContratos.png` | M04 | `Contrato`, `PlantillaContrato` |
| `ContextoNovedades.png` | M05 | `NovedadAusentismo`, `SaldoVacaciones` |
| `ContextoAsistencia.png` | M07 | `Marcacion`, `MapeoIdentidad`, `EventoAccesoNoResuelto`, `SincronizacionHikvision` |
| `ContextoSeguridadSocialPila.png` | M08 | `PlanillaPILA` |
| `ContextoCapacitaciones.png` | M09 | `Actividad`, `AsistenciaActividad` |
| `ContextoSaludOcupacional.png` | M10 | `EvaluacionMedica`, `RegistroSalud`, `InvestigacionEvento`, `Profesiograma` |
| `ContextoBiblioteca.png` | M11 | `BibliotecaDocumental`, `CarpetaBiblioteca`, `ArchivoBiblioteca` |
| `ContextoNotificaciones.png` | M14 | `Notificacion`, `ConfiguracionAnticipacion` |
| `ContextoFirma.png` | M15 | `SolicitudFirma` |
| `ContextoCapacitacionExternaEInduccion.png` | M09 | `CapacitacionExterna`, `Induccion` |
| `ContextoGestionSGSST.png` | M10 | `IndicadorSGSST`, `CambioSGSST`, `Reunion`, `SancionComunicado`, `FormatoActividadesSST` |

**M13 Reportes no tiene diagrama de contexto, y es correcto que no lo tenga:** el esquema
`reportes` no contiene ninguna tabla. Publica cinco vistas de solo lectura sobre datos que
pertenecen a otros contextos (criterio C11), de modo que no hay agregados propios que dibujar.

**Cuidado con dos nombres parecidos.** `ContextoSeguridad` es M01, control de acceso al sistema.
`ContextoSeguridadSocialPila` es M08, planillas de aportes. No son el mismo contexto ni comparten
una sola entidad.

## Mapas de contexto (4)

| Archivo | Alcance |
|---|---|
| `MapaContextosDelimitados.png` | Los 13 módulos y sus fronteras |
| `MapaContextosBloque2.png` | M05, M07, M08 y M14, y su dependencia del bloque de empleados |
| `MapaContextosBloque3.png` | M11, M13 y M15, y su acoplamiento con los módulos de negocio |
| `MapaContextosBloque4.png` | M09 y M10, y sus dependencias con los bloques 1, 2 y 3 |

Los bloques son los del orden de desarrollo del `Catalogo_Casos_de_Uso`, sección 7.
**No existe un `MapaContextosBloque1.png`**: el bloque 1 (M01 a M04) está cubierto por los cuatro
diagramas `Contexto*` de esos módulos.

## Ciclos de vida (7)

| Archivo | Agregado | Estados |
|---|---|---|
| `CicloDeVida.png` | Empleado y periodo laboral | ACTIVO / RETIRADO · VIGENTE / CERRADO |
| `CicloDeVidaNovedad.png` | `NovedadAusentismo` | PENDIENTE → APROBADA / RECHAZADA / CANCELADA_POR_RETIRO |
| `CicloDeVidaSolicitudFirma.png` | `SolicitudFirma` | PENDIENTE_DE_FIRMA → FIRMADO / RECHAZADO / CANCELADA_POR_RETIRO / FALLIDA |
| `CicloDeVidaContrato.png` | `Contrato` | VIGENTE → TERMINADO / TERMINADO_POR_RENOVACION |
| `CicloDeVidaDocumentoEmpleado.png` | `DocumentoEmpleado` | VIGENTE → RETIRADO_DE_VISTA |
| `CicloDeVidaCuentaAcceso.png` | `CuentaAcceso` | HABILITADA (restringida / plena) ↔ DESHABILITADA |
| `CicloDeVidaSolicitudHabilitacion.png` | `SolicitudHabilitacion` | PENDIENTE_DE_APROBACION / VIGENTE → ATENDIDA / RECHAZADA / CANCELADA_POR_RETIRO |

**Los cinco últimos se derivaron del esquema físico**, no se inventaron: sus estados
son exactamente los que admiten las restricciones `CHECK` de las tablas
correspondientes, y sus fuentes `.mmd` están en `fuente/`. Si alguien añade un estado
en la base y no aquí, el diagrama miente.

## Despliegue (1)

| Archivo | Contenido |
|---|---|
| `DESP_01_PiezasDelDespliegue.png` | Piezas del despliegue en Railway y almacenamiento de archivos |

## Diagramas que faltan

**Ninguno.** Los cuatro huecos que este índice señalaba el 20 de agosto quedaron cerrados
ese mismo día: la vertiente de gestión de M10, la capacitación externa y la inducción de M09,
las cuatro máquinas de estado pendientes y la imagen del diagrama de despliegue.

Cuando aparezca un hueco nuevo, se anota aquí. Un índice que dice «ninguno» y es cierto vale
más que uno que enumera carencias que nadie va a cerrar.

## Defecto conocido

`CicloDeVidaSolicitudFirma.png` mezcla géneros: los estados dicen `FIRMADO` y `RECHAZADO`
(masculino) junto a `CANCELADA_POR_RETIRO` y `FALLIDA` (femenino). Como el agregado es `SolicitudFirma`,
lo correcto sería el femenino en los cuatro.

**No se corrige por ahora, y el motivo importa:** esos literales ya están escritos en la
restricción `ck_solicitud_firma_estado` del esquema físico, que está aplicado y verificado.
Cambiarlos exigiría una migración que reescribiera los valores existentes. Como M15 es el último
módulo del orden de desarrollo y todavía no tiene datos, **el momento de arreglarlo es al empezar
M15**, en la misma migración que cree sus primeros registros. Anotado aquí para que no se olvide.
