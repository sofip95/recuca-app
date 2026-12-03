# Gotenberg: conversión del contrato a PDF (CU-034, DEC-202)

Recuca genera el contrato rellenando una plantilla de Word y lo convierte a PDF
antes de guardarlo, porque OpenSign firma PDF. La conversión la hace
[Gotenberg](https://gotenberg.dev), un contenedor con LibreOffice. Así el PDF
queda igual al Word.

## Levantarlo en desarrollo

```powershell
cd 07_Construcción\recuca-app\puesta_en_marcha\gotenberg
docker compose up -d
```

Queda en `http://localhost:3012`. En el `.env` de `recuca-app`:

```
RECUCA_GOTENBERG_URL=http://localhost:3012
```

Para comprobar que responde, abrir `http://localhost:3012/health`.

No tiene volúmenes ni secretos: se puede borrar y volver a crear sin perder
nada.

## Si falla

Si «Generar documento» responde 502 `CONVERSION_A_PDF_NO_DISPONIBLE`, el
contenedor está caído o tardó más de 60 s. Recuca no guarda nada en ese caso
(CU-034 FE-03), así que basta con levantarlo y volver a generar.

## En producción

Es un servicio más, igual que OpenSign: la misma imagen
`gotenberg/gotenberg:8`, sin exponerlo a internet. Solo el backend necesita
llegar a él, por la red interna.
