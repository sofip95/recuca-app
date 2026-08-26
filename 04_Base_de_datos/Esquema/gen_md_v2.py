# -*- coding: utf-8 -*-
"""Renderiza el Diccionario de Datos v2.0 a partir del catálogo de PostgreSQL.
El documento NO se escribe a mano: se genera desde pg_catalog para que documento
y esquema no puedan divergir. Si una columna cambia en el DDL, cambia aquí."""
import json, re, collections

d = json.load(open('catalogo_v2.json'))

MOD = [
 ('compartido','Núcleo compartido (`compartido`)',
  'Bitácora de auditoría particionada y control de avisos ya emitidos. Es el único esquema, junto con `empleados`, del que cualquier módulo puede depender sin violar la regla de acoplamiento de Arquitectura.md §3. Cierre de ABIERTO-30 (DEC-045).'),
 ('seguridad','M01 — Seguridad, usuarios y control de acceso (`seguridad`)',
  'Cuentas de acceso, sesiones, recuperación de contraseña e historial de contraseñas. Requisitos RF-USR-01 a RF-USR-16; reglas RN-06, RN-07, RN-13, RN-14, RN-20.'),
 ('empleados','M02 — Gestión de empleados (`empleados`)',
  'Ficha del empleado, periodo laboral, catálogo de cargos, catálogos paramétricos y metadatos de los campos de la ficha. Agregado raíz del sistema. Requisitos RF-EMP-01 a RF-EMP-15; reglas RN-01, RN-04, RN-11, RN-21.'),
 ('documental','M03 — Gestión documental del empleado (`documental`)',
  'Tipos de documento, documentos del empleado, versionado no destructivo y matriz tipo-documento por cargo. Requisitos RF-DOC-01 a RF-DOC-08; reglas RN-05, RN-19.'),
 ('contratos','M04 — Gestión de contratos (`contratos`)',
  'Ciclo de vida contractual, plantillas versionadas y documentos generados. Requisitos RF-CON-01 a RF-CON-05; reglas RN-08, RN-09, RN-15.'),
 ('novedades','M05 — Novedades, ausentismo y tiempos (`novedades`)',
  'Novedad de ausentismo como entidad única —solicitud y novedad son lo mismo (DEC-032)—, soportes y saldo de vacaciones. Requisitos RF-AUS-01 a RF-AUS-13 y RF-TIE-01 a RF-TIE-04; reglas RN-10, RN-17, RN-18.'),
 ('asistencia','M07 — Control de asistencia (`asistencia`)',
  'Marcaciones importadas de Hikvision, mapeo de identidad, bitácora de sincronización y eventos no resueltos. Bitácora de consulta: no hay motor de reglas (RN-17, RN-18). Requisitos RF-ASI-01 a RF-ASI-03.'),
 ('seguridad_social','M08 — Consola de Seguridad Social — PILA (`seguridad_social`)',
  'Planillas PILA como soporte de pagos ya realizados y su cobertura por empleado. El sistema no liquida aportes. Requisitos RF-SS-01 a RF-SS-05.'),
 ('notificaciones','M14 — Notificaciones (`notificaciones`)',
  'Bandeja interna, configuración de anticipación, hitos y control de ejecución del proceso de vencimientos. Requisitos RF-NOT-01 a RF-NOT-07.'),
 ('biblioteca','M11 — Biblioteca documental genérica (`biblioteca`)',
  'Bibliotecas, carpetas, archivos y versiones. Mecanismo de escalabilidad documental del sistema. Requisitos RF-BIB-01 a RF-BIB-03; DEC-039.'),
 ('matrices','M12 — Edición tipo hoja de cálculo (`matrices`)',
  'Motor genérico de matrices dirigido por metadatos, con valor tipado por celda (cierre de ABIERTO-29, DEC-044). Requisitos RF-HOJ-01 y RF-HOJ-03.'),
 ('firma','M15 — Firma digital (`firma`)',
  'Solicitudes de firma, firmantes y evidencia de trazabilidad inmutable. Requisitos RF-FIR-01 a RF-FIR-03.'),
 ('capacitaciones','M09 — Capacitaciones y actividades (`capacitaciones`)',
  'Actividades, sesiones, control de asistencia por QR, cuestionarios, capacitaciones externas e inducción. Requisitos RF-CAP-01 a RF-CAP-11.'),
 ('sst','M10 — Sistema de Gestión de SST (`sst`)',
  'Profesiograma, evaluaciones médicas, seguimiento de salud, reuniones, investigación de eventos, indicadores, matriz de cambios y documentos controlados. Requisitos RF-SST-01 a RF-SST-23; Decreto 1072 de 2015 y Resolución 0312 de 2019.'),
 ('reportes','M13 — Reportes y consultas derivadas (`reportes`)',
  'Vistas de solo lectura. No contienen ninguna tabla: todo lo derivable se calcula, nunca se almacena (criterio C11). Requisitos RF-REP-01 a RF-REP-06.'),
]

cols  = collections.defaultdict(list)
for c in d['cols']: cols[(c['esquema'],c['tabla'])].append(c)
cons  = collections.defaultdict(list)
for c in d['cons']: cons[(c['esquema'],c['tabla'])].append(c)
idx   = collections.defaultdict(list)
for c in d['idx']: idx[(c['esquema'],c['tabla'])].append(c)
refs  = collections.defaultdict(list)
for c in d['refs']: refs[(c['esquema'],c['tabla'])].append(c['origen'])
tablas= collections.defaultdict(list)
for t in d['tablas']: tablas[t['esquema']].append(t)
vistas= collections.defaultdict(list)
for v in d['vistas']: vistas[v['esquema']].append(v)
funcs = collections.defaultdict(list)
for f in d['funcs']: funcs[f['esquema']].append(f)
part  = collections.defaultdict(list)
for p in d['part']: part[p['padre']].append(p)
priv  = {(p['esquema'],p['tabla']): p['app'] for p in d['priv']}

def longitud(tipo):
    m = re.search(r'\((\d+)(?:,(\d+))?\)', tipo)
    if not m:
        return '—'
    return m.group(1) if not m.group(2) else f"{m.group(1)},{m.group(2)}"

def tipo_base(tipo):
    return re.sub(r'\(\d+(,\d+)?\)','',tipo).strip()

def esc(s):
    return (s or '').replace('|','\\|').replace('\n',' ').strip()

def col_de_check(defi):
    """Extrae los valores admitidos de un CHECK ... = ANY (ARRAY[...])."""
    m = re.search(r"= ANY \(\(?ARRAY\[(.*?)\]", defi, re.S)
    if not m: return None
    vals = re.findall(r"'([^']+)'", m.group(1))
    return [v for v in vals if not v.startswith('character')]

out = []
w = out.append

# ---------------------------------------------------------------- resumen
w("\n---\n\n## 4. Mapa de esquemas y tablas\n")
w("Un esquema PostgreSQL por contexto delimitado. La dependencia entre esquemas solo puede ir hacia `empleados` y `compartido`; cualquier otra dirección sería acoplamiento entre módulos y está prohibida por Arquitectura.md §3.\n")
w("| # | Esquema | Módulo | Tablas | Vistas |")
w("|---:|---|---|---:|---:|")
for i,(e,t,_) in enumerate(MOD,1):
    w(f"| {i} | `{e}` | {t.split('—')[0].strip() if '—' in t else 'Núcleo'} | {len(tablas[e])} | {len(vistas[e])} |")
w(f"| | **Total** | | **{len(d['tablas'])}** | **{len(d['vistas'])}** |")
w("")
w("**Extensiones requeridas**\n")
w("| Extensión | Versión probada | Para qué se usa |")
w("|---|---|---|")
USO = {'citext':'Comparación insensible a mayúsculas en correos, cédulas y nombres de catálogo, sin duplicar columnas normalizadas.',
       'btree_gist':'Habilita `EXCLUDE USING gist` combinando igualdad (`periodo_laboral_id`) con solapamiento de rangos (`daterange`); es lo que impide dos contratos vigentes traslapados.',
       'pgcrypto':'Cifrado a nivel de columna de los datos de salud (Ley 1581 de 2012, art. 5).',
       'pg_trgm':'Índice GIN de trigramas para la búsqueda por nombre del empleado sin recorrido completo de la tabla.'}
for e in d['ext']:
    w(f"| `{e['extname']}` | {e['extversion']} | {USO.get(e['extname'],'')} |")
w("")

# ---------------------------------------------------------------- módulos
for esquema, titulo, desc in MOD:
    w(f"\n---\n\n## {titulo}\n")
    w(f"{desc}\n")
    ts = tablas[esquema]
    if ts:
        w(f"**Tablas ({len(ts)}):** " + ", ".join(f"`{t['tabla']}`" for t in ts) + "\n")
    else:
        w("**Tablas:** ninguna. Este esquema solo contiene vistas.\n")

    for t in ts:
        key = (esquema, t['tabla'])
        w(f"\n### `{esquema}.{t['tabla']}`\n")
        w(f"{t['comentario']}\n")
        if t['particionada']:
            _clave = esquema + '.' + t['tabla']
            _lista = ", ".join("`" + p['particion'] + "` (" + p['rango'] + ")" for p in part[_clave])
            w("> **Tabla particionada.** " + esc(t['clave_particion']) + ". Particiones definidas: " + _lista + ".\n")

        tag = collections.defaultdict(list)
        for c in cons[key]:
            cc = re.search(r'\(([^)]*)\)', c['definicion'])
            campos = [x.strip() for x in cc.group(1).split(',')] if cc and c['tipo'] in 'puf' else []
            if c['tipo']=='p':
                for x in campos: tag[x].append('PK')
            elif c['tipo']=='u':
                for x in campos: tag[x].append('UQ')
            elif c['tipo']=='f':
                ref = re.search(r'REFERENCES ([\w\.]+)\(', c['definicion'])
                for x in campos: tag[x].append('FK→' + (ref.group(1) if ref else '?'))
        for c in cons[key]:
            if c['tipo']=='c':
                for x in [cc['columna'] for cc in cols[key]]:
                    if re.search(r'\b'+re.escape(x)+r'\b', c['definicion']) and 'CK' not in tag[x]:
                        tag[x].append('CK')
            if c['tipo']=='x':
                for x in [cc['columna'] for cc in cols[key]]:
                    if re.search(r'\b'+re.escape(x)+r'\b', c['definicion']) and 'EX' not in tag[x]:
                        tag[x].append('EX')
        for i in idx[key]:
            if i['unico'] and not i['primaria'] and 'WHERE' in i['definicion']:
                m = re.search(r'\(([^)]*)\)', i['definicion'].split(' ON ')[1])
                if m:
                    for x in [s.strip() for s in m.group(1).split(',')]:
                        x = re.sub(r'\s.*','',x)
                        if x in [cc['columna'] for cc in cols[key]] and 'UQ*' not in tag[x]:
                            tag[x].append('UQ*')

        w("| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |")
        w("|---:|---|---|---|---|---|---|---|")
        for c in cols[key]:
            dflt = c['defecto'] or '—'
            if c['identidad']: dflt = 'IDENTITY (GENERATED ALWAYS)'
            elif c['generado']: dflt = 'GENERADA (STORED)'
            tg = ', '.join(dict.fromkeys(tag[c['columna']])) or '—'
            w(f"| {c['pos']} | `{c['columna']}` | `{tipo_base(c['tipo'])}` | {longitud(c['tipo'])} | "
              f"{'NOT NULL' if c['es_obligatoria'] else 'NULL'} | `{esc(str(dflt))}` | {tg} | {esc(c['comentario'])} |")

        pk = [c for c in cons[key] if c['tipo']=='p']
        fk = [c for c in cons[key] if c['tipo']=='f']
        uq = [c for c in cons[key] if c['tipo']=='u']
        ck = [c for c in cons[key] if c['tipo']=='c']
        ex = [c for c in cons[key] if c['tipo']=='x']
        upar = [i for i in idx[key] if i['unico'] and not i['primaria'] and 'WHERE' in i['definicion']]

        w("\n**Claves**\n")
        w("- **Primaria:** " + (f"`{esc(pk[0]['definicion'])}`" if pk else "— (tabla sin clave primaria propia)"))
        if uq:   w("- **Únicas:** " + " · ".join(f"`{esc(u['definicion'])}`" for u in uq))
        if upar: w("- **Únicas parciales (invariantes):** " + " · ".join(f"`{i['indice']}`" for i in upar))
        if fk:
            parts=[]
            for f_ in fk:
                m = re.search(r'FOREIGN KEY \(([^)]*)\) REFERENCES ([\w\.]+)', f_['definicion'])
                acc = 'ON DELETE ' + f_['definicion'].split('ON DELETE ')[1] if 'ON DELETE' in f_['definicion'] else ''
                parts.append(f"`{m.group(1)}` → `{m.group(2)}` {acc}".strip() if m else esc(f_['definicion']))
            w("- **Foráneas:** " + " · ".join(parts))
        entrantes = sorted(set(refs[key]))
        if entrantes:
            w(f"- **Referenciada por ({len(entrantes)}):** " + ", ".join(f"`{r}`" for r in entrantes))
        if priv.get(key) is not None:
            w(f"- **Privilegios de `recuca_app`:** {priv[key] or 'ninguno'}")

        # valores admitidos derivados de los CHECK de enumeración
        enum_rows = []
        for c in ck:
            vals = col_de_check(c['definicion'])
            if vals:
                m = re.match(r'CHECK \(\(?\(?([\w_]+)', c['definicion'])
                enum_rows.append((m.group(1) if m else c['nombre'], vals))
        if enum_rows:
            w("\n**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**\n")
            w("| Columna | Valores |")
            w("|---|---|")
            for col,vals in enum_rows:
                w(f"| `{col}` | " + " · ".join(f"`{v}`" for v in vals) + " |")

        if ck or ex:
            w("\n**Restricciones de integridad**\n")
            w("| Nombre | Definición |")
            w("|---|---|")
            for c in ck+ex:
                w(f"| `{c['nombre']}` | `{esc(c['definicion'])}` |")

        ii = [i for i in idx[key] if not i['primaria']]
        if ii:
            w("\n**Índices**\n")
            w("| Índice | Definición | Único |")
            w("|---|---|---|")
            for i in sorted(ii, key=lambda x: x['indice']):
                defi = i['definicion'].split(' ON ')[1] if ' ON ' in i['definicion'] else i['definicion']
                w(f"| `{i['indice']}` | `{esc(defi)}` | {'Sí' if i['unico'] else 'No'} |")
        w("")

    for v in vistas[esquema]:
        w(f"\n### Vista `{esquema}.{v['vista']}`\n")
        w(f"{v['comentario']}\n")
        w("| # | Columna | Tipo | Descripción |")
        w("|---:|---|---|---|")
        for i,c in enumerate(v['columnas'] or [],1):
            w(f"| {i} | `{c['columna']}` | `{tipo_base(c['tipo'])}` | {esc(c['comentario'])} |")
        w("\n<details><summary>Definición SQL</summary>\n")
        w("```sql")
        w(v['definicion'].strip())
        w("```")
        w("\n</details>\n")

    for f in funcs[esquema]:
        w(f"\n### Función `{f['firma']}`\n")
        w(f"{f['comentario']}\n")

open('cuerpo_v2.md','w').write("\n".join(out))
print("módulos:", len(MOD), "| tablas:", len(d['tablas']), "| vistas:", len(d['vistas']),
      "| líneas:", len(out))
