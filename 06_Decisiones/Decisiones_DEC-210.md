# Decisión DEC-210 (9 dic 2026)

Producción en Railway · Imagen de Docker con la API y el Angular en un solo
servicio, archivos en el bucket S3 de Railway y plan Pro.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-209.

---

## DEC-210 — Imagen de producción, bucket S3 y plan Pro de Railway

**Contexto.** DEC-042 eligió Railway (plan Hobby, US East) con un solo
servicio de Spring Boot que sirve también el Angular, PostgreSQL gestionado con
recuperación a un punto en el tiempo y un bucket S3 nativo para los archivos.
Al preparar el despliegue, el 9 de diciembre, faltaban tres cosas:

1. No había `Dockerfile` ni forma de que el backend sirviera el Angular
   compilado.
2. Solo existía el adaptador de almacenamiento local (DEC-155); el de S3
   estaba anotado como trabajo futuro.
3. Las condiciones de Railway cambiaron desde agosto. Según su documentación y
   su soporte, en el plan Hobby un volumen llega como máximo a 5 GB y no tiene
   copias, y las copias programadas y la recuperación a un punto en el tiempo
   de PostgreSQL son solo del plan Pro.

Sofía explicó además que, al terminar sus prácticas, el sistema pasa a la
empresa y nadie lo va a mantener: lo que se despliegue no debe necesitar
cambios con los años.

**Decisiones de Sofía (9 dic).**

- Los archivos van al **bucket** de Railway, no a un volumen. Se le propuso
  primero el volumen, que no exigía código; con el límite de 5 GB, la falta de
  copias en Hobby y los 20 años de conservación de DEC-043, se cambió la
  recomendación.
- La empresa contrata el **plan Pro** (20 USD al mes, con 20 USD de uso
  incluidos; estimado de 20 a 30 USD al mes con Recuca, PostgreSQL, Gotenberg
  y OpenSign). La cuenta es de la empresa, con su correo y su tarjeta, y
  Sofía entra como invitada.
- OpenSign se aloja en el mismo proyecto de Railway (DEC-185 sigue vigente).
- El correo de producción es el que ya está configurado, que es el de la
  empresa.

**Decisión.**

1. **Imagen única** (`recuca-app/Dockerfile`), en tres etapas: `ng build` con
   Node 24, `mvnw package` con Java 21 y una imagen final con solo el JRE, el
   `.jar` y la carpeta `browser` del Angular. Corre con un usuario sin
   privilegios. `.dockerignore` y `.railwayignore` dejan fuera `.env`, datos
   locales, respaldos, `puesta_en_marcha/` y las dependencias instaladas.
2. **El backend sirve el Angular** (`ConfiguracionDeLaAplicacionWeb`) solo si
   existe `RECUCA_WEB_ESTATICOS`, que la imagen fija en `/app/web`. Las rutas
   del Angular devuelven `index.html`; un archivo con extensión que no existe
   da 404; `/api/**` y `/actuator/**` nunca caen en la página. En desarrollo
   no cambia nada: sigue `ng serve`.
3. **Seguridad web.** `/api/**`, `/actuator/**` y `/error` siguen exigiendo
   sesión; el resto (HTML, JS y CSS del Angular) es público, como en cualquier
   sitio. Los datos siguen detrás de la API.
4. **Adaptador S3** (`AlmacenDeArchivosS3`, AWS SDK 2.59.0), elegido con
   `RECUCA_ALMACENAMIENTO_TIPO=s3`, que la imagen trae por omisión. Cumple el
   mismo contrato que el local: la ruta es la carpeta y un UUID, el nombre
   original va aparte, la huella SHA-256 sale de los bytes reales, no hay
   borrar ni listar (RN-19). Variables: `RECUCA_S3_BUCKET`,
   `RECUCA_S3_PUNTO_DE_ACCESO`, `RECUCA_S3_REGION`,
   `RECUCA_S3_CLAVE_DE_ACCESO`, `RECUCA_S3_CLAVE_SECRETA` y
   `RECUCA_S3_ESTILO_DE_RUTA`. Ninguna tiene valor por omisión: si falta una,
   o si el bucket no existe o no se alcanza, el backend no arranca y dice por
   qué. Sin la variable de tipo, en desarrollo y en las pruebas, sigue el
   adaptador local.
5. Esta decisión sustituye parcialmente a **DEC-042** en el plan (Pro en vez
   de Hobby) y completa a **DEC-155** (el adaptador de S3 ya existe).

**Pruebas.** `AlmacenDeArchivosS3Test` (4) contra un servidor S3 real por
HTTP (S3Mock de Adobe en Testcontainers; MinIO retiró sus imágenes públicas):
guardar y leer los mismos bytes con su huella, dos archivos con el mismo
nombre que no se pisan, rutas inválidas o inexistentes rechazadas, y arranque
fallido con el bucket inexistente o sin credenciales.

**Verificado en la imagen**, en local:

- en modo local, `/` y las rutas del Angular devuelven la página, un `.js`
  inexistente da 404 y la API sin sesión da 401;
- en modo S3, con S3Mock, arranca y encuentra el bucket; con un bucket
  inexistente se detiene con «No se pudo alcanzar el bucket «no-existe»».

Esa prueba encontró un defecto que las pruebas unitarias no veían: con dos
constructores, Spring no sabía cuál usar. Se corrigió con `@Autowired`.

**No verificado todavía:** el despliegue en Railway, que espera la cuenta de
la empresa. *Verificado el 15 dic: ver DEC-211.*

**Sin migración.**
