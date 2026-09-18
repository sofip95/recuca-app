# Esta guía quedó reemplazada

Su contenido se integró —corregido y ampliado— en:

**`RECUCA\GUIA_DESDE_CERO.md`** (en la raíz del proyecto)

Esa guía parte de una máquina Windows sin nada instalado y cubre las dos partes:
instalar los programas y poner el sistema en marcha.

**Por qué se reemplazó.** Esta versión daba por hecho que bastaba con crear el
`.env` y ejecutar `mvn spring-boot:run`. No basta: **nada en el proyecto lee el
archivo `.env`** —no hay dependencia ni código que lo haga, y `application.yml`
resuelve todo con `${VARIABLE}`, es decir, variables de entorno reales—, así que
el arranque fallaba con `Could not resolve placeholder`.

Lo resuelve el guion `arrancar_backend.ps1` de esta misma carpeta, que lee el
`.env`, comprueba que no falte ninguna variable y arranca. Es una comodidad de
desarrollo; no toca nada de producción, donde las variables las inyecta el
gestor de secretos del despliegue (RF-USR-14).

Además, el proyecto ya trae el **Maven Wrapper** (`mvnw.cmd` en `recuca-app\`),
así que ya no hace falta instalar Maven en la máquina.
