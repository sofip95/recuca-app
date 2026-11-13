# Dónde está la documentación

**Este directorio está casi vacío a propósito.** La documentación de Recuca vive
en la raíz del repositorio, dos niveles por encima, organizada por etapas del
proceso:

```
RECUCA\
├── README.md                      Índice de la carpeta: qué hay en cada sitio y estado
├── GUIA_DESDE_CERO.md             Instalar y arrancar desde una máquina vacía
├── FLUJO_DE_RAMAS.md              main, develop y ramas de trabajo (DEC-144, DEC-154)
├── 01_Análisis\                   Los 124 requisitos, las 21 reglas, el glosario
├── 02_Casos_de_uso\               M01..M15, un archivo por módulo
├── 03_Diseño\                     Dominio, arquitectura, MER y los diagramas
├── 04_Base_de_datos\              Diccionario de datos (regenerado contra V25) y esquema físico original
├── 05_Infraestructura\            Stack, despliegue y respaldos
├── 06_Decisiones\                 Las 202 decisiones; empiece por Indice_de_Decisiones.md
├── 07_Construcción\
│   └── recuca-app\                ← usted está aquí (LEEME.md: arranque, endpoints, estado)
└── 08_Sustentación\               El documento que explica el proyecto entero
```

**Un solo repositorio.** Los `.docx` de las etapas y el código se versionan
juntos desde el primer commit (26 de agosto de 2026). Los `.docx` se revisan y se comentan
en Word; Git no sabe fusionarlos, así que **no se editan en dos ramas a la
vez**. Las decisiones nuevas, el índice y los LEEME se escriben en Markdown
precisamente para que sí se puedan leer en un diff.

**Lo que sí vive aquí, y es deliberado:** la trazabilidad. Cada tabla y cada columna
del esquema llevan escrito en su comentario el requisito que las justifica
(`MigracionesTest.todoEstaDocumentado()` falla si falta uno), y cada caso de uso
implementado cita el suyo en el javadoc de su clase. Para saber por qué existe un
campo no hace falta salir del código.

**Regla práctica:** si cambia una regla de negocio, se toca primero el documento y
después el código. Al revés, el documento deja de ser la fuente de verdad y a partir
de ahí nadie sabe cuál de los dos manda. Y toda tanda de código que cambie
comportamiento lleva su decisión en `06_Decisiones` y su fila en el índice **en el
mismo commit**: las de noviembre de 2026 no la llevaron y hubo que reconstruirlas
después (DEC-190 a DEC-196).
