# Recuca — Sistema Integral de Gestión de RRHH y SST

**Dónde está cada cosa.** Las ocho carpetas siguen el orden del proceso de ingeniería de
software: cada una guarda el resultado de una etapa, y leerlas en orden es recorrer el
proyecto desde la primera pregunta hasta el código que funciona.

| Carpeta | Qué hay dentro | Para qué se abre |
|---|---|---|
| **01_Análisis** | Los 124 requisitos, las 21 reglas de negocio, el glosario, el catálogo de los 120 casos de uso y las preguntas abiertas | Para saber **qué** debe hacer el sistema |
| **02_Casos_de_uso** | Un archivo por módulo (M01 a M15), con cada caso de uso completo: flujos, excepciones y criterios de aceptación | Para saber **cómo** se comporta el sistema en cada situación |
| **03_Diseño** | Modelo de dominio, arquitectura, modelo entidad-relación y los 43 diagramas | Para entender **la forma** del sistema antes de tocar código |
| **04_Base_de_datos** | El diccionario de datos (83 tablas, 690 columnas) y el esquema físico ejecutable, con su batería de comprobaciones | Para trabajar con **los datos** |
| **05_Infraestructura** | Stack tecnológico, despliegue, respaldos y los guiones que los ejecutan | Para **poner en marcha** y mantener |
| **06_Decisiones** | Las 96 decisiones de diseño, cada una con las alternativas que se descartaron y por qué | Ante cualquier **«¿por qué esto es así?»** |
| **07_Construcción** | El código del backend y el documento de arranque del módulo en curso | Para **programar** |
| **08_Sustentación** | El documento que explica el proyecto entero, con el mapa detallado de todos los archivos | Para **explicárselo a alguien** |

---

## Por dónde empezar, según lo que necesite

| Si usted… | Abra |
|---|---|
| Va a revisar el proyecto por primera vez | `08_Sustentación\Sustentacion_Tecnica_Recuca.docx` |
| Necesita presentar el estado a la dirección | `05_Infraestructura\Resumen_Ejecutivo_Decisiones_Infraestructura.docx` |
| Va a implementar un caso de uso | Su archivo en `02_Casos_de_uso\`, y `03_Diseño\Arquitectura.md.docx` |
| Va a tocar la base de datos | `04_Base_de_datos\Diccionario_Datos_Recuca_v2.0.docx` |
| Se pregunta por qué algo se hizo así | `06_Decisiones\Decisiones.md.docx` |
| Va a continuar el desarrollo | `07_Construcción\Arranque_M02_Gestion_Empleados.docx` |
| Va a desplegar por primera vez | `05_Infraestructura\Despliegue_y_Respaldos_Recuca.docx` y el LEEME del código |

---

## Estado del proyecto

**Análisis y diseño: cerrados y verificados.** 124 requisitos, 21 reglas de negocio, 120
casos de uso especificados, 101 decisiones documentadas y un modelo de datos de 83 tablas
sin ningún punto de diseño abierto.

**El alcance de la práctica está recortado, y conviene leerlo antes que nada.** Los 120
casos de uso no caben en las semanas que quedan trabajando una sola persona. Lo que este
ciclo se compromete a entregar son **ocho módulos y 67 casos de uso**; el resto queda
especificado y aplazado, no descartado. Está en `Recuca_Alcance_Practica.docx`, con el
cálculo que lo sostiene, y registrado como **DEC-097**.

**Construcción: M01 y M02 completos.**

| Módulo comprometido | Estado |
|---|---|
| M01 · Seguridad y usuarios | ✅ 10 de 10 |
| M02 · Gestión de empleados | ✅ 16 de 16 |
| M03 · Gestión documental | ⬜ 11 |
| M04 · Contratos (simplificado) | ⬜ 5 |
| M05 · Novedades y tiempos | ⬜ 15 |
| M07 · Asistencia (Hikvision) | ⬜ 3 |
| M11 · Biblioteca documental | ⬜ 4 |
| M14 · Notificaciones | ⬜ 3 |

**Aplazados a un ciclo posterior**, con su análisis intacto: M08 (PILA), M09
(capacitaciones), M10 (SG-SST completo), M12 (hoja de cálculo), M15 (firma digital), los
tres casos de uso de M04 que dependen de la firma y el resto de M13. En este ciclo, SST se
cubre con acceso documental básico sobre M11, que **no es un equivalente funcional** del
sistema de gestión completo: DEC-097 lo explica y dice por qué se comunica así.

> **Una advertencia sobre la base de datos.** El esquema sigue creando las 83 tablas de los
> quince esquemas, incluidas las de los módulos aplazados. Están vacías y así se quedan:
> que la tabla exista no significa que el módulo esté construido. Recortarlas se consideró
> y se descartó en DEC-097.

**280 pruebas automatizadas en verde** y **39 comprobaciones de invariantes** sobre el
esquema. Se ejecutan con `mvn test` y con `01_invariantes.sh`.

**Una nota de puesta en marcha, nueva desde CU-007.** La aplicación ya no arranca sin la
variable `RECUCA_CLAVE_DATOS_SENSIBLES`: es la clave con la que se cifra el campo de
hábitos de vida y salud de la ficha, que es dato de salud bajo la Ley 1581 (DEC-087). No
tiene valor por omisión a propósito, para que un despliegue sin configurarla falle en el
primer segundo en lugar de cifrar con una clave conocida. Está explicada en el LEEME del
código y en `.env.ejemplo`.

**M02 quedó cerrado.** Sus dieciséis casos de uso funcionan: los catálogos, la ficha
completa, el retiro y el reingreso, el ciclo de solicitudes de actualización de datos, el
historial de auditoría por empleado y la descarga del perfil sociodemográfico.

**Con el ciclo de solicitudes, RN-02 dejó de ser una intención.** Hasta esa tanda, que el
empleado no pudiera editar su ficha se cumplía porque no existía la ruta; ahora existe una,
condicionada a una solicitud vigente, y el servidor comprueba campo por campo qué cambió de
verdad antes de guardar. Una petición construida a mano que toque un campo no habilitado se
rechaza entera y **el intento queda auditado aunque la transacción se retroceda**.

**Y el sistema ya puede responder «quién cambió qué y cuándo» sobre una persona.** El
historial de un empleado (CU-015) es la misma consulta de la bitácora con el filtro
preaplicado, y ahora muestra el valor anterior y el nuevo de cada cambio, distinguiendo a
qué vínculo laboral pertenece cada registro cuando la persona reingresó (DEC-100).

**La única información que sale del sistema sale auditada.** CU-019 descarga el perfil
sociodemográfico en Excel para el Programa de Vigilancia Laboral. El archivo lleva datos
sensibles —etnia, discapacidad y hábitos de vida y salud—, así que la descarga queda
registrada con quién, cuándo y con qué alcance, y la advertencia de protección de datos
viaja **dentro** del propio archivo, que es donde sigue sirviendo cuando el archivo ya
lleva meses circulando por correo (DEC-101).

**No queda ninguna pregunta interna abierta.** La única que se abrió con CU-007 —si Recuca
vincula menores de edad— quedó cerrada el 24 de agosto: la edad mínima admisible al
registrar un empleado se queda en 15 años, y ya no como mínimo legal heredado sino como
banda que la empresa acepta (DEC-082).

**De las tres dependencias externas, solo una sigue importando en este ciclo.** La API de
Hikvision afecta a M07, que está comprometido y va al final del cronograma. El proveedor de
firma digital y la aceptación del alcance de SST afectan a M15 y M10, los dos aplazados por
DEC-097, de modo que ya no bloquean nada de lo que queda por construir.

**Lo que el sistema todavía no hace, y hay que decirlo.** Ninguna notificación sale del
sistema: el correo es M14 y va en el bloque 2. CU-011 crea la solicitud pero no avisa al
empleado, CU-012 no avisa al administrador y el enlace de recuperación de contraseña no
llega a nadie. No se simula ninguno de los tres —un aviso fingido es peor que ninguno—, y
el código deja una advertencia en la traza cada vez que ocurre.

---

## Una nota sobre las versiones

Cuando dos documentos discrepen, mandan estos, en este orden:

1. **El diccionario de datos y los diagramas MER**, sobre cualquier cosa relativa a la
   estructura de la base: se generan desde la base real, así que no pueden mentir.
2. **`Decisiones.md.docx`**, sobre cualquier «por qué». Los extractos por tanda salen de
   él.
3. **El Análisis de Requisitos v3.1**, sobre qué debe hacer el sistema. Sus anexos —en
   particular el **Anexo D** (campos del empleado) y el **Anexo H** (acciones
   auditables)— son la fuente autorizada y el código los copia, no al revés.

*Última actualización: 26 de agosto de 2026 (cierre de M02: CU-011 a CU-015 y CU-019, con el recorte de alcance registrado en DEC-097).*

---

## El repositorio

Todo el proyecto vive en **un solo repositorio**, con la raíz en esta carpeta: la
documentación de las ocho etapas y el código de `07_Construcción\recuca-app`.

**Qué no se versiona.** `.gitignore` deja fuera lo que genera una herramienta
(`target/`, `node_modules/`, `.angular/`, los `~$…` que Word abre al editar) y
todo archivo de entorno. Las credenciales no entran nunca al repositorio:
`.env.ejemplo` es la plantilla y el `.env` real se completa en cada máquina
(RF-USR-14, RF-USR-16).

**Puesta en marcha, en corto.**

```bash
git clone <url-del-repositorio> RECUCA
cd "RECUCA/07_Construcción/recuca-app"
cp .env.ejemplo .env          # y completar los valores, incluido RECUCA_CLAVE_DATOS_SENSIBLES
mvn test                      # las 234 pruebas
```

El detalle —compilar, arrancar y aprovisionar el primer administrador— está en
`07_Construcción\recuca-app\LEEME.md`.

**El frontend.** La aplicación Angular 22 (DEC-041) irá en
`07_Construcción\recuca-app\frontend`, dentro de este mismo repositorio. Todavía
no está creada; su LEEME explica cómo se arranca y las dos decisiones que hay que
respetar desde la primera pantalla.
