# Dónde está la documentación

**Este directorio está casi vacío a propósito.** La documentación de Recuca no vive
en el repositorio de código sino en la carpeta del proyecto, dos niveles por encima, organizada por etapas del proceso:

```
RECUCA\
├── LEEME.md                       Índice de la carpeta: qué hay en cada sitio
├── 01_Análisis\                   Los 124 requisitos, las 21 reglas, el glosario
├── 02_Casos_de_uso\               M01..M15, un archivo por módulo
├── 03_Diseño\                     Dominio, arquitectura, MER y los 43 diagramas
├── 04_Base_de_datos\              Diccionario de datos y esquema físico
├── 05_Infraestructura\            Stack, despliegue y respaldos
├── 06_Decisiones\                 Las 81 decisiones, con sus alternativas
├── 07_Construcción\
│   ├── Arranque_M02_Gestion_Empleados.docx
│   └── recuca-app\                ← usted está aquí
└── 08_Sustentación\               El documento que explica el proyecto entero
```

**Por qué separadas.** Los documentos son `.docx` que se revisan y se comentan en
Word; el código se versiona en Git. Meter binarios de Office en el repositorio
produciría conflictos irresolubles en cada revisión —Git no sabe fusionar dos
`.docx`— y llenaría el histórico de versiones que nadie puede leer en un diff.

**Lo que sí vive aquí, y es deliberado:** la trazabilidad. Cada tabla y cada columna
del esquema llevan escrito en su comentario el requisito que las justifica, y cada
caso de uso implementado cita el suyo en el javadoc de su clase. Es decir, para
saber por qué existe un campo no hace falta salir del código.

**Regla práctica:** si cambia una regla de negocio, se toca primero el documento y
después el código. Al revés, el documento deja de ser la fuente de verdad y a partir
de ahí nadie sabe cuál de los dos manda.
