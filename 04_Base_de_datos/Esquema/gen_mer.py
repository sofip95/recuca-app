# -*- coding: utf-8 -*-
"""Genera los diagramas Mermaid del MER a partir del catálogo real de PostgreSQL.
Los diagramas no se dibujan a mano: se derivan del esquema, de modo que no puedan
mostrar una relación que la base no tiene ni omitir una que sí tiene."""
import json, re, collections, unicodedata, os

d = json.load(open('catalogo_v2.json'))
OUT = 'entrega/Diagramas/fuente'
os.makedirs(OUT, exist_ok=True)

cols = collections.defaultdict(list)
for c in d['cols']: cols[(c['esquema'], c['tabla'])].append(c)
cons = collections.defaultdict(list)
for c in d['cons']: cons[(c['esquema'], c['tabla'])].append(c)

def sinacentos(s):
    return ''.join(ch for ch in unicodedata.normalize('NFD', s)
                   if unicodedata.category(ch) != 'Mn')

# ---- relaciones a partir de las claves foráneas -----------------------------
REL = []   # (esq_origen, tabla_origen, esq_destino, tabla_destino, obligatoria, unica)
for (esq, tab), cs in cons.items():
    unicas = []
    for c in cs:
        if c['tipo'] == 'u':
            m = re.search(r'UNIQUE \(([^)]*)\)', c['definicion'])
            if m: unicas.append(tuple(x.strip() for x in m.group(1).split(',')))
    nn = {c['columna']: c['es_obligatoria'] for c in cols[(esq, tab)]}
    for c in cs:
        if c['tipo'] != 'f': continue
        m = re.search(r'FOREIGN KEY \(([^)]*)\) REFERENCES ([\w]+)\.([\w]+)', c['definicion'])
        if not m: continue
        campos = tuple(x.strip() for x in m.group(1).split(','))
        REL.append((esq, tab, m.group(2), m.group(3),
                    all(nn.get(x, False) for x in campos),
                    campos in unicas,
                    re.sub(r'_id$', '', campos[0])))

SIGNIF = ('nombre','codigo','estado','tipo','vigente','correo','identidad_numero',
          'fecha_inicio','fecha_fin','fecha_vencimiento','fecha_retiro','ocurrido_en',
          'numero','orden','accion','titulo')

def atributos(esq, tab):
    """PK real (puede ser compuesta), claves foraneas y columnas significativas."""
    fks, pks = set(), set()
    for c in cons[(esq, tab)]:
        if c['tipo'] == 'f':
            m = re.search(r'FOREIGN KEY \(([^)]*)\)', c['definicion'])
            if m: fks.update(x.strip() for x in m.group(1).split(','))
        elif c['tipo'] == 'p':
            m = re.search(r'PRIMARY KEY \(([^)]*)\)', c['definicion'])
            if m: pks.update(x.strip() for x in m.group(1).split(','))
    out = []
    for c in cols[(esq, tab)]:
        n = c['columna']
        tipo = re.sub(r'\(.*', '', c['tipo']).replace(' ', '_')
        marca = 'PK' if n in pks else ('FK' if n in fks else '')
        if n in pks and n in fks: marca = 'PK, FK'
        if marca:              out.append((tipo, n, marca))
        elif n in SIGNIF:      out.append((tipo, n, ''))
    return out[:10]

def cardinalidad(obligatoria, unica):
    izq = '||' if obligatoria else '|o'
    der = '||' if unica else '{'
    return izq + '--o' + ('|' if unica else '{')

def diagrama(titulo, grupos, incluir_externas=True):
    """grupos: lista de (esquema, [tablas]) que forman el diagrama."""
    dentro = set()
    for esq, ts in grupos:
        for t in ts: dentro.add((esq, t))
    L = ['---', 'title: "' + sinacentos(titulo) + '"', '---', 'erDiagram']
    for esq, ts in grupos:
        for t in sorted(ts):
            L.append('    %s {' % t)
            for tipo, n, k in atributos(esq, t):
                L.append('        %s %s%s' % (tipo, n, (' ' + k) if k else ''))
            L.append('    }')
    externas = set()
    vistas = set()
    for so, to, sd, td, oblig, uni, etiq in REL:
        if (so, to) not in dentro: continue
        if (sd, td) not in dentro:
            if not incluir_externas: continue
            externas.add((sd, td))
        clave = (td, to, cardinalidad(oblig, uni), etiq)
        if clave in vistas: continue
        vistas.add(clave)
        L.append('    %s %s %s : "%s"' % (td, cardinalidad(oblig, uni), to, sinacentos(etiq)))
    if externas:
        L.append('')
        L.append('    %% Entidades de otros contextos, mostradas solo como destino de la relacion:')
        for sd, td in sorted(externas):
            L.append('    %%%%   %s.%s' % (sd, td))
    return '\n'.join(L) + '\n'

TABLAS = collections.defaultdict(list)
for t in d['tablas']: TABLAS[t['esquema']].append(t['tabla'])

SST = sorted(TABLAS['sst'])
SST_SALUD = [t for t in SST if any(k in t for k in
             ('evaluacion','examen','profesiograma','salud','riesgo_cargo','peligro','epp'))]
SST_GESTION = [t for t in SST if t not in SST_SALUD]

PLAN = [
 ('MER_02_Empleados',            'MER - M02 Gestion de empleados',            [('empleados', TABLAS['empleados'])]),
 ('MER_03_Seguridad_Compartido', 'MER - M01 Seguridad y nucleo compartido',   [('seguridad', TABLAS['seguridad']), ('compartido', TABLAS['compartido'])]),
 ('MER_04_Documental',           'MER - M03 Gestion documental',              [('documental', TABLAS['documental'])]),
 ('MER_05_Contratos',            'MER - M04 Gestion de contratos',            [('contratos', TABLAS['contratos'])]),
 ('MER_06_Novedades',            'MER - M05 Novedades y ausentismo',          [('novedades', TABLAS['novedades'])]),
 ('MER_07_Asistencia',           'MER - M07 Control de asistencia',           [('asistencia', TABLAS['asistencia'])]),
 ('MER_08_SeguridadSocial',      'MER - M08 Seguridad social PILA',           [('seguridad_social', TABLAS['seguridad_social'])]),
 ('MER_09_Capacitaciones',       'MER - M09 Capacitaciones y actividades',    [('capacitaciones', TABLAS['capacitaciones'])]),
 ('MER_10_SST_Salud',            'MER - M10 SST: salud ocupacional',          [('sst', SST_SALUD)]),
 ('MER_11_SST_Gestion',          'MER - M10 SST: gestion del sistema',        [('sst', SST_GESTION)]),
 ('MER_12_Biblioteca',           'MER - M11 Biblioteca documental',           [('biblioteca', TABLAS['biblioteca'])]),
 ('MER_13_Matrices',             'MER - M12 Matrices tipo hoja de calculo',   [('matrices', TABLAS['matrices'])]),
 ('MER_14_Notificaciones',       'MER - M14 Notificaciones',                  [('notificaciones', TABLAS['notificaciones'])]),
 ('MER_15_Firma',                'MER - M15 Firma digital',                   [('firma', TABLAS['firma'])]),
]

for nombre, titulo, grupos in PLAN:
    open(os.path.join(OUT, nombre + '.mmd'), 'w').write(diagrama(titulo, grupos))
    print('escrito', nombre)
print('total tablas cubiertas:',
      sum(len(ts) for _,_,gs in PLAN for _,ts in gs), 'de', len(d['tablas']))
