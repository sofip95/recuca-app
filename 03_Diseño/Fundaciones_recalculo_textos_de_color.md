# Recálculo de las variantes «-texto» de los colores de estado

**Proyecto:** SG de SST y RRHH – Recuca · **Fecha:** 3 de septiembre de 2026
**Cierra:** el pendiente abierto de DEC-099
**Afecta a:** Sistema de diseño de Recuca — fundaciones v1.0, §2

---

## El problema

Las cuatro variantes «-texto» se calcularon bajando la luminosidad hasta
alcanzar **exactamente 4.5:1 sobre blanco**. Exactamente significa sin margen:
sobre cualquier fondo aunque sea un punto más oscuro, dejan de cumplir.

Y el sistema tiene dos fondos claros además del blanco:

| Token | Valor | Para qué |
|---|---|---|
| `fondo/superficie` | #FFFFFF | Tarjetas, tablas, diálogos |
| `fondo/app` | #F6FAF9 | Fondo de la aplicación |
| `fondo/sutil` | #EDF3F1 | Filas alternas y zonas de apoyo |

Un mensaje de error bajo un campo, o un enlace, puede caer sobre cualquiera de
los tres. Sobre filas alternas —donde de hecho aparecen las etiquetas de estado
de las tablas— los cuatro daban entre 4.01 y 4.07.

## El recálculo

Se rebajó cada color hasta alcanzar 4.5:1 **sobre `fondo/sutil`**, que es el más
oscuro de los tres. El ajuste se hizo escalando los canales en espacio lineal,
que conserva el tono exacto: son los mismos cuatro colores, un punto más
oscuros.

| Token | Antes | Después | Sobre blanco | Sobre fondo/app | Sobre fondo/sutil |
|---|---|---|---|---|---|
| `estado/rojo-texto` | #ED0000 | **#E00000** | 4.56 → 5.06 | 4.34 → 4.81 | 4.06 → **4.50** |
| `estado/verde-texto` | #13882D | **#11802A** | 4.58 → 5.07 | 4.35 → 4.82 | 4.07 → **4.51** |
| `estado/azul-texto` | #176EF8 | **#1567E9** | 4.54 → 5.06 | 4.32 → 4.81 | 4.04 → **4.51** |
| `estado/amarillo-texto` | #9D6E00 | **#936600** | 4.50 → 5.07 | 4.28 → 4.82 | 4.01 → **4.51** |

Los valores están redondeados a enteros de 8 bits y verificados **después** del
redondeo, no antes: redondear puede quitar la centésima que faltaba.

## Qué se gana

Los cuatro colores pasan a ser seguros sobre cualquier fondo claro del sistema.
Deja de existir la regla «solo sobre blanco», que era una restricción que había
que recordar en cada pantalla y que ya se había incumplido una vez sin que nadie
lo notara —los enlaces de las tres pantallas de acceso móviles—.

## Qué cambia además

`color/fondo/peligro` apunta a `estado/rojo-texto`, así que el botón de acciones
destructivas pasa de #ED0000 a #E00000. El texto blanco encima sube de 4.56 a
5.06: mejora.

## Qué queda desactualizado

La tabla del apartado 2 del **Sistema de diseño v1.0** conserva los valores
viejos. Este documento la sustituye en esos cuatro valores; el resto del
documento sigue vigente.
