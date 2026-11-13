# Recuca — Sistema Integral de Gestión de RRHH y SST

**Dónde está cada cosa.** Las ocho carpetas siguen el orden del proceso de ingeniería de
software: cada una guarda el resultado de una etapa, y leerlas en orden es recorrer el
proyecto desde la primera pregunta hasta el código que funciona.

| Carpeta | Qué hay dentro | Para qué se abre |
|---|---|---|
| **01_Análisis** | Los 124 requisitos, las 21 reglas de negocio, el glosario, el catálogo de los 120 casos de uso y las preguntas abiertas | Para saber **qué** debe hacer el sistema |
| **02_Casos_de_uso** | Un archivo por módulo (M01 a M15), con cada caso de uso completo: flujos, excepciones y criterios de aceptación | Para saber **cómo** se comporta el sistema en cada situación |
| **03_Diseño** | Modelo de dominio, arquitectura, modelo entidad-relación y los 43 diagramas (`Diagramas/INDICE.md`) | Para entender **la forma** del sistema antes de tocar código |
| **04_Base_de_datos** | El diccionario de datos (83 tablas, 706 columnas, regenerado contra la base real el 12 nov) y el esquema físico original | Para trabajar con **los datos** |
| **05_Infraestructura** | Stack tecnológico, despliegue, respaldos y los guiones que los ejecutan | Para **poner en marcha** y mantener |
| **06_Decisiones** | Las 202 decisiones de diseño y construcción. **Se empieza por `Indice_de_Decisiones.md`** | Ante cualquier **«¿por qué esto es así?»** |
| **07_Construcción** | El código: backend (Java/Spring) y frontend (Angular) en `recuca-app` | Para **programar** |
| **08_Sustentación** | El documento que explica el proyecto entero | Para **explicárselo a alguien** |

Y en esta misma raíz: **`GUIA_DESDE_CERO.md`** (instalar y arrancar en una máquina
Windows vacía) y **`FLUJO_DE_RAMAS.md`** (cómo se trabaja con Git).

---

## Por dónde empezar, según lo que necesite

| Si usted… | Abra |
|---|---|
| Va a revisar el proyecto por primera vez | `08_Sustentación\Sustentacion_Tecnica_Recuca.md` (o su `.docx`) |
| Necesita presentar el estado a la dirección | Este README, sección «Estado del proyecto», y `05_Infraestructura\Resumen_Ejecutivo_Decisiones_Infraestructura.docx` |
| Va a implementar o cambiar un caso de uso | Su archivo en `02_Casos_de_uso\`, `03_Diseño\Arquitectura.md.docx` y la tabla de endpoints de `07_Construcción\recuca-app\LEEME.md` |
| Va a tocar la base de datos | `04_Base_de_datos\Diccionario_Datos_Recuca_v2.0.md` y las migraciones Flyway del backend |
| Se pregunta por qué algo se hizo así | `06_Decisiones\Indice_de_Decisiones.md` |
| Va a continuar el desarrollo | `07_Construcción\recuca-app\LEEME.md` (backend) y `07_Construcción\recuca-app\frontend\LEEME.md` (pantallas) |
| Va a instalar desde cero | `GUIA_DESDE_CERO.md` |
| Va a desplegar | `05_Infraestructura\Despliegue_y_Respaldos_Recuca.docx` y el LEEME del código |

---

## Estado del proyecto (12 de noviembre de 2026)

**Análisis y diseño: cerrados.** 124 requisitos, 21 reglas de negocio, 120 casos de uso
especificados y un modelo de datos de 83 tablas.

**El alcance de la práctica está recortado (DEC-097, confirmado en DEC-147).** Los 120
casos de uso no caben en el tiempo de la práctica con una sola persona. El ciclo se
compromete a **ocho módulos y 67 casos de uso**; el resto queda especificado y aplazado,
no descartado. Está en `Recuca_Alcance_Practica.docx`, con el cálculo que lo sostiene.

**Construcción: los ocho módulos comprometidos están terminados, y además M15.** Todos
revisados a mano por Sofía en el navegador contra el backend real.

| Módulo | Estado | Decisiones |
|---|---|---|
| M01 · Seguridad y usuarios | ✅ Completo | DEC-057 a DEC-081, DEC-145 a DEC-150 |
| M02 · Gestión de empleados | ✅ Completo | DEC-082 a DEC-102, DEC-151 a DEC-153 |
| M03 · Gestión documental | ✅ Completo (CU-020 a CU-030), con documento «Otro» y alerta de solicitud atrasada | DEC-155 a DEC-161, DEC-165, DEC-191, DEC-193, DEC-194 |
| M04 · Contratos | ✅ Completo (CU-031 a CU-038): plantillas en Word convertidas a PDF, envío a firma con su estado en el contrato, documento real y periodo de prueba | DEC-162, DEC-182, DEC-189, DEC-195, DEC-200 a DEC-202 |
| M05 · Novedades y tiempos | ✅ Completo (CU-039 a CU-054), con panel general y caracterización RGH-008 | DEC-166 a DEC-170, DEC-191, DEC-196 |
| M07 · Asistencia (Hikvision) | ✅ Completo (CU-057, CU-058; CU-059 en pantalla) | DEC-171 a DEC-181, DEC-184, DEC-192 |
| M11 · Biblioteca documental | ✅ Completo (CU-107 a CU-110), sin exportar/importar carpetas | DEC-190 |
| M14 · Notificaciones | ✅ Completo (CU-119 a CU-121) | DEC-163, DEC-164 |
| M15 · Firma digital *(fuera del recorte, adelantado)* | ✅ Completo (CU-122 a CU-124), con OpenSign autoalojado | DEC-185 a DEC-188, DEC-190 |

**Aplazados a un ciclo posterior**, con su análisis intacto: M08 (PILA), M09
(capacitaciones), M10 (SG-SST completo), M12 (hoja de cálculo) y el resto de M13. Los
tres casos de uso de M04 con plantillas (CU-034 a CU-036) también estaban aplazados; DEC-201
los reabrió el 13 nov y ya están construidos (DEC-202). En este ciclo, SST
se cubre con acceso documental básico sobre M11, que **no es un equivalente funcional**
del sistema de gestión completo: DEC-097 lo explica.

> **Una advertencia sobre la base de datos.** El esquema crea las 83 tablas de los quince
> esquemas, incluidas las de los módulos aplazados. Están vacías y así se quedan: que la
> tabla exista no significa que el módulo esté construido (DEC-097).

**Pruebas: 520 en el backend, 0 fallos** (12 nov), y 133 en el frontend. Las de
integración corren contra PostgreSQL real con Testcontainers; las reglas de arquitectura,
con ArchUnit.

**No queda ninguna decisión pendiente.** Las tres dependencias externas están resueltas:
la API de Hikvision (Hik-Connect for Teams, DEC-172 a DEC-178), el proveedor de firma
digital (OpenSign autoalojado por el costo de Viafirma, DEC-185) y la aceptación formal
del alcance de SST (firmada).

**Lo que el sistema todavía no hace, y hay que decirlo.** Ningún correo sale del sistema:
las notificaciones llegan a la bandeja interna (M14), pero no hay infraestructura de
correo, así que el enlace de recuperación de contraseña tampoco llega a nadie. No se
simula: el código deja una advertencia en la traza cada vez que ocurre.

**Lo que falta para producción.** Gestor de secretos, instancia propia de OpenSign,
despliegue y la fusión de `develop` a `main`, que DEC-154 retiene hasta que Sofía lo
autorice.

---

## Una nota sobre las versiones

Cuando dos documentos discrepen, mandan estos, en este orden:

1. **Las migraciones Flyway, el diccionario de datos y los diagramas MER**, sobre la
   estructura de la base: el diccionario y el MER se generan desde la base real, así que
   no pueden mentir.
2. **`06_Decisiones\Indice_de_Decisiones.md` y los extractos que cita**, sobre cualquier
   «por qué». `Decisiones.md` (y su `.docx`) reúne el texto completo de las 199.
3. **El Análisis de Requisitos v3.1**, sobre qué debe hacer el sistema. Sus anexos —en
   particular el **Anexo D** (campos del empleado) y el **Anexo H** (acciones
   auditables)— son la fuente autorizada y el código los copia, no al revés.

*Última actualización: 12 de noviembre de 2026 (cierre de los ocho módulos del ciclo y
M15; decisiones hasta DEC-199).*

---

## El repositorio

Todo el proyecto vive en **un solo repositorio**, con la raíz en esta carpeta: la
documentación de las ocho etapas y el código de `07_Construcción\recuca-app`.

**Qué no se versiona.** `.gitignore` deja fuera lo que genera una herramienta
(`target/`, `node_modules/`, `.angular/`, los `~$…` que Word abre al editar), los
archivos subidos en desarrollo (`almacenamiento-local/`), los respaldos, la carpeta de
descartes `_a_borrar/` y todo archivo de entorno. Las credenciales no entran nunca al
repositorio: `.env.ejemplo` es la plantilla y el `.env` real se completa en cada
máquina (RF-USR-14, RF-USR-16).

**Puesta en marcha, en corto** (Windows, PowerShell):

```powershell
git clone <url-del-repositorio> RECUCA
cd "RECUCA\07_Construcción\recuca-app"
copy .env.ejemplo .env                       # y completar los valores
.\puesta_en_marcha\arrancar_backend.ps1      # instala, comprueba el .env y arranca
cd frontend\recuca-web; npm install; npm start   # http://localhost:4200
```

El detalle —la base de datos, el primer administrador, OpenSign local y Hik-Connect—
está en `GUIA_DESDE_CERO.md` y en `07_Construcción\recuca-app\LEEME.md`.
