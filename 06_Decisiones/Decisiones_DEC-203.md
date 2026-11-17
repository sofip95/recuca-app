# Decisión DEC-203 (17 nov 2026)

SST y PILA quedan resueltos con la biblioteca documental. Lo pidió Sofía el 17
de noviembre al revisar en qué punto está el proyecto.

---

## DEC-203 — M08 y M10 quedan cubiertos por la biblioteca y no se construyen como módulos (17 nov)

**Contexto.** DEC-097 (26 ago) dejó fuera de este ciclo M08 (Seguridad Social,
PILA) y M10 (Sistema de Gestión de SST), y los dejó aplazados: especificados y
listos para retomarse. En este ciclo, SST se cubrió con acceso documental
básico sobre M11, y DEC-097 advirtió que eso no era un equivalente funcional del
sistema de gestión completo.

El 17 de noviembre Sofía cerró la cuestión. Así es como la empresa va a trabajar,
no una solución provisional:

- la información de SST y la de PILA se organizan como archivos en las carpetas
  de la biblioteca documental, que ya funciona (M11, CU-107 a CU-110);
- las gráficas que SST necesitaba del sistema son el perfil sociodemográfico
  (CU-019) y la caracterización del ausentismo (RGH-008, DEC-196). Las dos
  están construidas.

**Decisión.** M08 y M10 no se construyen como módulos. Su análisis se conserva
tal cual, como referencia de lo que el área de SST gestiona, pero su estado
deja de ser «aplazado» y pasa a ser **«cubierto con la biblioteca, no se
construye»**.

Los casos de uso de M10 sobre las matrices del SG-SST (CU-084 peligros y
riesgos, CU-085 EPP por cargo, CU-086 legal, CU-096 listado maestro del PHVA)
quedan precisados en ese sentido: cada matriz es un archivo versionado en una
carpeta de la biblioteca del SG-SST. Se descarga la versión vigente, se
actualiza fuera del sistema y se sube como versión nueva; la anterior se
conserva (CU-109, CU-110).

**Qué sustituye.** Sustituye parcialmente a DEC-097 y a DEC-147, solo en lo que
toca a M08 y M10. El resto del recorte sigue igual: **M09 (capacitaciones) y el
resto de M13 (reportes de asistencia y de ausentismos, y su exportación) siguen
aplazados**, y CU-115 sigue siendo la extensión opcional.

**Consecuencia sobre el esquema.** Las tablas de `seguridad_social` y `sst`
siguen existiendo y vacías. No se retiran: el análisis de M08 y M10 se
conserva, y retirarlas no aporta nada mientras nadie las use.

**Verificado.** Nada de código: es una decisión de alcance. Se actualizaron el
caso de uso M10 (las cuatro matrices como archivos de biblioteca), el estado
del proyecto en el `README` y en la sustentación, y este índice.
