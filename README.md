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
casos de uso especificados, 96 decisiones documentadas y un modelo de datos de 83 tablas
sin ningún punto de diseño abierto.

**Construcción: M01 completo, M02 en curso.**

| Módulo | Estado |
|---|---|
| M01 · Seguridad y usuarios | ✅ Sus diez casos de uso funcionan, y desde CU-017 ya no queda ninguno sin ejecutarse nunca |
| M02 · Gestión de empleados | 🔨 10 de 16 (los catálogos, la ficha completa —alta, edición y consultas— y el ciclo de retiro y reingreso) |
| M03 a M15 | ⬜ |

**234 pruebas automatizadas en verde** y **39 comprobaciones de invariantes** sobre el
esquema. Se ejecutan con `mvn test` y con `01_invariantes.sh`.

**Una nota de puesta en marcha, nueva desde CU-007.** La aplicación ya no arranca sin la
variable `RECUCA_CLAVE_DATOS_SENSIBLES`: es la clave con la que se cifra el campo de
hábitos de vida y salud de la ficha, que es dato de salud bajo la Ley 1581 (DEC-087). No
tiene valor por omisión a propósito, para que un despliegue sin configurarla falle en el
primer segundo en lugar de cifrar con una clave conocida. Está explicada en el LEEME del
código y en `.env.ejemplo`.

**Un hito, más que un avance.** Con CU-017 y CU-127, M01 deja de tener código
escrito, probado y nunca ejecutado: la deshabilitación de la cuenta por retiro y su
rehabilitación por reingreso llevaban meses esperando un evento que nadie
publicaba. Ahora se disparan solas, dentro de la misma transacción, y si algo falla
el retiro se revierte entero.

**No queda ninguna pregunta interna abierta.** La única que se abrió con CU-007 —si Recuca
vincula menores de edad— quedó cerrada el 24 de agosto: la edad mínima admisible al
registrar un empleado se queda en 15 años, y ya no como mínimo legal heredado sino como
banda que la empresa acepta (DEC-082).

**Tres dependencias externas siguen abiertas** —proveedor de firma digital, API de
Hikvision y firma de aceptación del alcance de SST—. Afectan a M15, M07 y M10, todos
posteriores, y ninguna bloquea el trabajo en curso.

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

*Última actualización: 25 de agosto de 2026 (tanda del retiro y el reingreso: CU-017 y CU-127).*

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
