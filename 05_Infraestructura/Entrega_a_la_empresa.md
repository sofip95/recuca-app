# Recuca · Hoja de entrega a la empresa

**Para:** Mauricio López Castrillón, Recursos Humanos
**Fecha de entrega:** 15 de diciembre de 2026

Esta hoja explica lo necesario para que Recuca siga funcionando sin la persona que
lo construyó. No hace falta saber de programación.

---

## 1. Dónde está el sistema

| Qué | Dónde |
|---|---|
| **Recuca**, para entrar a diario | https://recuca-production.up.railway.app |
| **El servidor**, donde vive el sistema | Railway (railway.com), con la cuenta de la empresa `recursoshumanos@recuca.com` |
| **Firmas digitales** | OpenSign, dentro del mismo servidor. No hay que entrar ahí: Recuca lo usa solo |

## 2. Accesos

- **Cuentas de Recuca:** son dos, las dos de Mauricio.
  - **La principal** es la del día a día.
  - **La de respaldo** es solo para emergencias, por ejemplo si se olvida la
    contraseña de la principal. Cada vez que alguien entra con la de respaldo, Recuca
    deja un aviso en la bandeja de notificaciones. Si aparece ese aviso y no fue
    usted, cambie las contraseñas de inmediato.
- **Railway:** con el correo `recursoshumanos@recuca.com`. Quien tenga ese correo
  puede administrar el servidor, así que conviene que lo controle solo RR. HH.
- **Contraseñas:** no se escriben en este documento. Cada persona guarda las suyas.

## 3. La clave de cifrado (muy importante)

Recuca guarda cifrados los datos de salud de los empleados, como los hábitos de vida.
Para leerlos usa una **clave de cifrado**.

- **Si esa clave se pierde, los datos de salud no se pueden recuperar nunca.** Ni
  siquiera un programador podría hacerlo.
- La clave está en Railway, en el servicio **recuca**, pestaña **Variables**, con el
  nombre `RECUCA_CLAVE_DATOS_SENSIBLES`.
- **Mauricio guarda una copia aparte**, por si algún día se borra en Railway.
  Guárdela fuera del computador: impresa y en un sobre cerrado, o en un gestor de
  contraseñas. Nunca la envíe por correo ni por chat.

  > Copia guardada en: ____________________________ · Fecha: ____________

## 4. Lo que cuesta

- **Plan:** Railway Pro, **US$20 al mes**, con la tarjeta de la empresa. Ese valor
  ya incluye US$20 de consumo, y Recuca está configurado para gastar alrededor de
  eso.
- **Alerta de gasto:** si el gasto de un mes llega a US$20, Railway manda un correo
  a `recursoshumanos@recuca.com`. **El sistema no se apaga**: si un mes se pasa,
  Railway cobra la diferencia.
- **La tarjeta tiene que estar vigente.** Si un pago falla, Railway puede suspender
  el servicio. Cuando cambie la tarjeta, actualícela en Railway: **Workspace →
  Billing**.
- **Factura:** Railway es una empresa de Estados Unidos y no emite factura
  electrónica DIAN. Su factura mensual sale en **Billing → Invoices**, con la razón
  social y el NIT si están configurados en **Billing Info**. Con esa factura, el
  contador genera el **documento soporte de adquisiciones a no obligados a
  facturar** (Resolución DIAN 167 de 2021).

## 5. Copias de seguridad

Railway las saca solo, sin que nadie haga nada:

- **Base de datos de Recuca:** una copia diaria, una semanal y una mensual.
- **Firmas (OpenSign):** una copia diaria y una semanal.
- **Archivos subidos** (PDF, contratos, soportes): quedan en un almacenamiento
  aparte de Railway.

Restaurar una copia borra lo que se haya hecho después de ella. Por eso esa decisión
debe tomarla RR. HH. con un técnico, nunca alguien solo.

## 6. Lo que NO se debe hacer en Railway

- **No borrar** ningún servicio, volumen o almacenamiento, ni el proyecto `recuca`.
- **No cambiar las variables** del servicio `recuca` sin saber qué hacen, en
  especial la clave de cifrado.
- **No poner un tope duro de gasto** (*hard limit*). Si se alcanza, Railway apaga el
  sistema.
- **No invitar** a personas que no lo necesiten.

## 7. Si algo falla

| Qué pasa | Qué hacer |
|---|---|
| Recuca no abre | Entre a railway.com → proyecto `recuca` → servicio `recuca`. Si está en rojo, use **Restart**. Revise también que la tarjeta no haya sido rechazada (Billing) |
| No llegan los correos (firmas, capacitaciones, recuperar contraseña) | Probablemente cambió la contraseña del correo de la empresa. Un técnico debe actualizarla en Railway: `RECUCA_SMTP_CLAVE` en `recuca` y `SMTP_PASS` en `opensign-servidor` |
| No llegan las marcaciones del reloj | Recuca las trae de Hik-Connect cada hora. En **Asistencia → Mapear identificador** hay un botón para sincronizar a mano. Si sigue sin funcionar, revise que la cuenta de Hik-Connect de la empresa esté activa |
| La primera conversión de un contrato a PDF tarda unos segundos | Es normal: el convertidor se apaga cuando nadie lo usa, para ahorrar, y tarda unos segundos en volver a encenderse |
| Llegó el correo de alerta de gasto | Revise **Billing → Usage** en Railway. Un mes con más uso puede pasar un poco de US$20 |

Para cualquier cambio técnico, la guía para el técnico está en el repositorio del
proyecto: `07_Construcción/recuca-app/puesta_en_marcha/railway/LEEME.md`.
