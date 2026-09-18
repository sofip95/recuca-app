// NOTA (3 sep 2026): este guion es el borrador previo a las correcciones.
// Antes de reejecutarlo, leer «Seis trampas de la API» en 00_Referencia_del_archivo.md:
// hay que fijar propiedades ANTES de appendChild y dar alto explicito a los Campo de texto.
// ─────────────────────────────────────────────────────────────────────────────
// Pantalla 04 · Bandeja de solicitudes de actualización  (CU-011, CU-012, CU-013)
// Crea el frame completo desde cero en la página Pantallas (0:1).
//
// Decisión de columnas: la tabla del sistema tiene anchos fijos por celda
// (140/280/220/180/140). El "Motivo" del prototipo HTML no cabe en 180 px sin
// truncarse, así que la bandeja muestra Fecha · Empleado · Campos habilitados ·
// Origen · Estado, y el motivo se lee en el detalle de cada solicitud. Ajustar
// el dato al ancho existente cuesta menos que abrir una variante de tabla nueva.
// ─────────────────────────────────────────────────────────────────────────────
const page = await figma.getNodeByIdAsync('0:1');
await figma.setCurrentPageAsync(page);
for (const st of ['Regular','SemiBold','Bold']) await figma.loadFontAsync({family:'Open Sans', style: st});

const V = async id => await figma.variables.getVariableByIdAsync(id);
const vApp=await V('VariableID:2:3'), vSup=await V('VariableID:2:4'), vBor=await V('VariableID:2:27');
const vPri=await V('VariableID:2:17'), vSec=await V('VariableID:2:18');
const sp={ xs:await V('VariableID:2:33'), sm:await V('VariableID:2:34'), md:await V('VariableID:2:35'), lg:await V('VariableID:2:36') };
const rMd=await V('VariableID:2:42');
const TS={ peqN:'S:da6db2b427ea46201cebb856208697b86779e467,' };
const EF={ sm:'S:0d3c5daf3215e50d47b2f0c0f678b9005c9a2fa4,' };
const paint = v => figma.variables.setBoundVariableForPaint({type:'SOLID',color:{r:0,g:0,b:0}},'color',v);
async function txt(chars, styleId, colorVar){
  const t=figma.createText(); t.characters=chars;
  await t.setTextStyleIdAsync(styleId); t.fills=[paint(colorVar)]; return t;
}

const cLateral = await figma.getNodeByIdAsync('19:12');
const cEncabez = await figma.getNodeByIdAsync('22:91');
const cTablaEnc = await figma.getNodeByIdAsync('12:2');
const setFila = await figma.getNodeByIdAsync('12:24');
const setPest = await figma.getNodeByIdAsync('11:26');
const setBoton = await figma.getNodeByIdAsync('9:18');

const marco = figma.createFrame();
marco.name = '04 · Bandeja de solicitudes';
marco.resize(1440, 1024);
marco.x = 4620; marco.y = 0;
marco.fills = [paint(vApp)];
marco.clipsContent = true;
page.appendChild(marco);

const lateral = cLateral.createInstance();
marco.appendChild(lateral);
lateral.x = 0; lateral.y = 0; lateral.resize(280, 1024);

// La barra lateral marca "Empleados" por defecto; aquí toca "Solicitudes".
for (const it of lateral.findAll(n => n.type==='INSTANCE' && n.name==='Navegacion / Item')){
  const t = it.findOne(n => n.type==='TEXT');
  const rotulo = t ? t.characters.trim() : '';
  it.setProperties({'Estado': rotulo === 'Solicitudes' ? 'Activo' : 'Inactivo'});
}

const area = figma.createFrame();
area.name = 'Area de trabajo';
area.fills = []; area.clipsContent = true;
marco.appendChild(area);
area.x = 280; area.y = 0; area.resize(1160, 1024);

const enc = cEncabez.createInstance();
area.appendChild(enc);
enc.x = 0; enc.y = 0;
enc.setProperties({
  'Titulo#24:0':'Solicitudes de actualización',
  'Subtitulo#24:1':'4 esperando aprobación · 2 vigentes sin atender'
});
const botEnc = enc.findAll(n => n.type==='INSTANCE' && n.name==='Boton').sort((a,b)=>a.x-b.x);
if (botEnc[0]) botEnc[0].setProperties({'Tipo':'Secundario','Rotulo#9:0':'Ver atendidas'});
if (botEnc[1]) botEnc[1].setProperties({'Tipo':'Primario','Rotulo#9:0':'Habilitar campos'});

// ── Pestañas de estado
const pestanas = figma.createAutoLayout('HORIZONTAL', { name:'Pestanas' });
pestanas.setBoundVariable('itemSpacing', sp.xs);
area.appendChild(pestanas);
pestanas.x = 32; pestanas.y = 166;
const rotulos = ['Por aprobar · 4','Vigentes','Atendidas','Rechazadas'];
rotulos.forEach((r,i) => {
  const p = setPest.defaultVariant.createInstance();
  pestanas.appendChild(p);
  p.setProperties({'Estado': i===0 ? 'Activa' : 'Inactiva', 'Rotulo#11:8': r});
});

// ── Cuerpo
const cuerpo = figma.createAutoLayout('VERTICAL', { name:'Cuerpo' });
cuerpo.setBoundVariable('itemSpacing', sp.lg);
area.appendChild(cuerpo);
cuerpo.x = 32; cuerpo.y = 247;
cuerpo.layoutSizingHorizontal='FIXED'; cuerpo.resize(1096, cuerpo.height);
cuerpo.layoutSizingVertical='HUG';

const tabla = figma.createAutoLayout('VERTICAL', { name:'Tabla' });
tabla.fills=[paint(vSup)]; tabla.strokes=[paint(vBor)]; tabla.strokeWeight=1;
for (const k of ['topLeftRadius','topRightRadius','bottomLeftRadius','bottomRightRadius']) tabla.setBoundVariable(k, rMd);
for (const p of ['paddingLeft','paddingRight','paddingTop','paddingBottom']) tabla.setBoundVariable(p, sp.sm);
tabla.itemSpacing = 0;
await tabla.setEffectStyleIdAsync(EF.sm);
cuerpo.appendChild(tabla); tabla.layoutSizingHorizontal='FILL';

const cab = cTablaEnc.createInstance();
tabla.appendChild(cab); cab.layoutSizingHorizontal='FILL';
cab.setProperties({
  'Celda 1#12:0':'Fecha','Celda 2#12:1':'Empleado','Celda 3#12:2':'Campos habilitados',
  'Celda 4#12:3':'Origen','Celda 5#12:4':'Estado'
});

const datos = [
  ['26/08/2026','Giraldo Vélez, Omar','Dirección · Teléfono','Empleado','POR APROBAR','Informacion'],
  ['25/08/2026','Patiño Cardona, Luz','Correo personal','Empleado','POR APROBAR','Informacion'],
  ['24/08/2026','Mora Restrepo, Hilda','Hábitos · Personas a cargo','Administrador','VIGENTE','Advertencia'],
  ['21/08/2026','Betancur Loaiza, Andrés','Dirección','Empleado','ATENDIDA','Exito'],
  ['18/08/2026','Quintero Ospina, Jaime','Cargo','Empleado','RECHAZADA','Error'],
  ['02/07/2026','Vanegas Ruiz, Carolina','Teléfono','Administrador','CANCELADA','Neutro']
];
const filas = [];
for (let i=0; i<datos.length; i++){
  const d = datos[i];
  const f = setFila.defaultVariant.createInstance();
  tabla.appendChild(f); f.layoutSizingHorizontal='FILL';
  f.setProperties({
    'Celda 1#12:5':d[0],'Celda 2#12:8':d[1],'Celda 3#12:11':d[2],'Celda 4#12:14':d[3],
    'Fondo': i % 2 === 0 ? 'Blanco' : 'Alterna'
  });
  const chip = f.findOne(n => n.type==='INSTANCE' && n.name==='Etiqueta de estado');
  if (chip) chip.setProperties({'Estado':d[5],'Rotulo#7:0':d[4]});
  filas.push(f.id);
}

// ── Paginación
const pag = figma.createAutoLayout('HORIZONTAL', { name:'Paginacion' });
pag.primaryAxisAlignItems='SPACE_BETWEEN'; pag.counterAxisAlignItems='CENTER';
cuerpo.appendChild(pag); pag.layoutSizingHorizontal='FILL';
pag.appendChild(await txt('6 solicitudes · las canceladas y rechazadas se conservan (RN-19)', TS.peqN, vSec));
const nav = figma.createAutoLayout('HORIZONTAL', { name:'Paginas' });
nav.setBoundVariable('itemSpacing', sp.sm);
pag.appendChild(nav);
for (const r of ['Anterior','Siguiente']){
  const b = setBoton.defaultVariant.createInstance();
  nav.appendChild(b);
  b.setProperties({'Tipo':'Secundario','Estado': r==='Anterior' ? 'Deshabilitado' : 'Normal','Rotulo#9:0':r});
}

return { createdNodeIds:[marco.id, area.id, cuerpo.id, tabla.id, ...filas],
         alto: Math.round(cuerpo.y + cuerpo.height) };
