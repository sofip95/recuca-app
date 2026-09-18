// NOTA (3 sep 2026): este guion es el borrador previo a las correcciones.
// Antes de reejecutarlo, leer «Seis trampas de la API» en 00_Referencia_del_archivo.md:
// hay que fijar propiedades ANTES de appendChild y dar alto explicito a los Campo de texto.
// ─────────────────────────────────────────────────────────────────────────────
// Pantalla 03 · Formulario de la ficha  (CU-007, CU-008, CU-014)
// Crea el frame completo desde cero en la página Pantallas (0:1), a la derecha
// de las dos existentes. El alto se calcula al final: el formulario no cabe en
// 1024 px y se representa a alto completo, como una pantalla con desplazamiento.
// ─────────────────────────────────────────────────────────────────────────────
const page = await figma.getNodeByIdAsync('0:1');
await figma.setCurrentPageAsync(page);
for (const st of ['Regular','SemiBold','Bold']) await figma.loadFontAsync({family:'Open Sans', style: st});

const V = async id => await figma.variables.getVariableByIdAsync(id);
const vApp=await V('VariableID:2:3'), vSup=await V('VariableID:2:4'), vBor=await V('VariableID:2:27');
const vMarcaBg=await V('VariableID:2:10');
const vPri=await V('VariableID:2:17'), vSec=await V('VariableID:2:18'), vTen=await V('VariableID:2:19');
const sp={ xs:await V('VariableID:2:33'), sm:await V('VariableID:2:34'), md:await V('VariableID:2:35'), lg:await V('VariableID:2:36') };
const rMd=await V('VariableID:2:42');
const TS={ cFue:'S:d32fb556925e87c3b577242ac687183a3a2565d5,',
           cNor:'S:ec809fa34359006daa940497025c5d40abfb5d50,',
           peqN:'S:da6db2b427ea46201cebb856208697b86779e467,',
           micro:'S:ef690d442e3695146a485866edbc7a5392594d5b,' };
const paint = v => figma.variables.setBoundVariableForPaint({type:'SOLID',color:{r:0,g:0,b:0}},'color',v);
async function txt(chars, styleId, colorVar){
  const t=figma.createText(); t.characters=chars;
  await t.setTextStyleIdAsync(styleId); t.fills=[paint(colorVar)]; return t;
}

const cLateral = await figma.getNodeByIdAsync('19:12');       // Navegacion / Barra lateral
const cEncabez = await figma.getNodeByIdAsync('22:91');       // Encabezado de pagina
const setCampo = await figma.getNodeByIdAsync('10:27');       // Campo de texto
const setSelect = await figma.getNodeByIdAsync('11:17');      // Selector
const setBoton = await figma.getNodeByIdAsync('9:18');        // Boton

// ── Estructura
const marco = figma.createFrame();
marco.name = '03 · Formulario de la ficha';
marco.resize(1440, 1024);
marco.x = 3080; marco.y = 0;
marco.fills = [paint(vApp)];
marco.clipsContent = true;
page.appendChild(marco);

const lateral = cLateral.createInstance();
marco.appendChild(lateral);
lateral.x = 0; lateral.y = 0;

const area = figma.createFrame();
area.name = 'Area de trabajo';
area.fills = [];
area.clipsContent = true;
marco.appendChild(area);
area.x = 280; area.y = 0; area.resize(1160, 1024);

const enc = cEncabez.createInstance();
area.appendChild(enc);
enc.x = 0; enc.y = 0;
enc.setProperties({
  'Titulo#24:0':'Editar ficha',
  'Subtitulo#24:1':'Hilda Mora Restrepo · CC 1 037 645 210 · los campos con * son obligatorios'
});
const botEnc = enc.findAll(n => n.type==='INSTANCE' && n.name==='Boton').sort((a,b)=>a.x-b.x);
if (botEnc[0]) botEnc[0].setProperties({'Tipo':'Secundario','Rotulo#9:0':'Cancelar'});
if (botEnc[1]) botEnc[1].setProperties({'Tipo':'Primario','Rotulo#9:0':'Guardar cambios'});

const cuerpo = figma.createAutoLayout('VERTICAL', { name:'Cuerpo' });
cuerpo.setBoundVariable('itemSpacing', sp.lg);
area.appendChild(cuerpo);
cuerpo.x = 32; cuerpo.y = 156 + 24;
cuerpo.layoutSizingHorizontal='FIXED'; cuerpo.resize(1096, cuerpo.height);
cuerpo.layoutSizingVertical='HUG';

// ── Aviso de trazabilidad
const aviso = figma.createAutoLayout('HORIZONTAL', { name:'Aviso · bitácora' });
aviso.fills=[paint(vMarcaBg)];
for (const k of ['topLeftRadius','topRightRadius','bottomLeftRadius','bottomRightRadius']) aviso.setBoundVariable(k, rMd);
for (const p of ['paddingLeft','paddingRight','paddingTop','paddingBottom']) aviso.setBoundVariable(p, sp.md);
cuerpo.appendChild(aviso); aviso.layoutSizingHorizontal='FILL';
const avisoTxt = await txt('Toda modificación queda registrada en la bitácora con el valor anterior y el nuevo (RN-07). Los campos de salud se guardan cifrados y se enmascaran en el registro.', TS.peqN, vPri);
aviso.appendChild(avisoTxt); avisoTxt.layoutSizingHorizontal='FILL';

// ── Secciones
function seccionVacia(titulo, nota){
  const c = figma.createAutoLayout('VERTICAL', { name:'Seccion · '+titulo });
  c.fills=[paint(vSup)]; c.strokes=[paint(vBor)]; c.strokeWeight=1;
  for (const k of ['topLeftRadius','topRightRadius','bottomLeftRadius','bottomRightRadius']) c.setBoundVariable(k, rMd);
  for (const p of ['paddingLeft','paddingRight','paddingTop','paddingBottom']) c.setBoundVariable(p, sp.lg);
  c.setBoundVariable('itemSpacing', sp.md);
  cuerpo.appendChild(c); c.layoutSizingHorizontal='FILL';
  return c;
}
async function cabecera(c, titulo, nota){
  const cab = figma.createAutoLayout('VERTICAL', { name:'Cabecera' });
  cab.setBoundVariable('itemSpacing', sp.xs);
  c.appendChild(cab); cab.layoutSizingHorizontal='FILL';
  cab.appendChild(await txt(titulo, TS.cFue, vPri));
  if (nota){ const n = await txt(nota, TS.micro, vTen); cab.appendChild(n); n.layoutSizingHorizontal='FILL'; }
  const linea = figma.createFrame(); linea.name='Separador'; linea.fills=[paint(vBor)];
  c.appendChild(linea); linea.layoutSizingHorizontal='FILL'; linea.layoutSizingVertical='FIXED'; linea.resize(linea.width,1);
}
function rejilla(c){
  const r = figma.createAutoLayout('HORIZONTAL', { name:'Rejilla' });
  r.setBoundVariable('itemSpacing', sp.lg);
  r.counterAxisAlignItems='MIN';
  c.appendChild(r); r.layoutSizingHorizontal='FILL';
  return r;
}
// campo: ['campo'|'selector'|'hueco', etiqueta, valor, estado, ayuda]
async function poner(r, def){
  const [tipo, etiqueta, valor, estado, ayuda] = def;
  if (tipo === 'hueco'){
    const h = figma.createFrame(); h.name='Hueco'; h.fills=[];
    r.appendChild(h); h.layoutSizingHorizontal='FILL'; h.layoutSizingVertical='FIXED'; h.resize(h.width,1);
    return h;
  }
  const set = tipo === 'selector' ? setSelect : setCampo;
  const i = set.defaultVariant.createInstance();
  r.appendChild(i);
  i.layoutSizingHorizontal='FILL';
  if (tipo === 'selector') i.setProperties({'Etiqueta#11:0':etiqueta,'Valor#11:4':valor,'Estado':estado||'Normal'});
  else i.setProperties({'Etiqueta#10:0':etiqueta,'Valor#10:6':valor,'MostrarAyuda#10:12':!!ayuda,'Estado':estado||'Normal'});
  if (ayuda){
    // el texto de ayuda no es propiedad del componente: se escribe el nodo más pequeño
    const cand = i.findAll(n => n.type==='TEXT').filter(n => n.fontSize <= 12);
    const nodo = cand[cand.length-1];
    if (nodo){
      for (const s of nodo.getStyledTextSegments(['fontName'])) await figma.loadFontAsync(s.fontName);
      nodo.characters = ayuda;
    }
  }
  return i;
}

const s1 = seccionVacia('Identificación');
await cabecera(s1, 'Identificación', 'El tipo y el número de documento no se pueden cambiar una vez creada la ficha: son la llave con la que se cruzan las marcaciones biométricas y los aportes a seguridad social.');
const s1r1 = rejilla(s1);
await poner(s1r1, ['campo','Tipo de documento *','Cédula de ciudadanía','SoloLectura']);
await poner(s1r1, ['campo','Número de documento *','1 037 645 210','SoloLectura']);
await poner(s1r1, ['campo','Fecha de expedición','14/03/2009','Normal']);
const s1r2 = rejilla(s1);
await poner(s1r2, ['campo','Nombres *','Hilda','Normal']);
await poner(s1r2, ['campo','Apellidos *','Mora Restrepo','Normal']);
await poner(s1r2, ['campo','Fecha de nacimiento *','07/03/2012','Error','La persona tendría 14 años, fuera de la banda admisible de 15 a 100 (RN-02).']);

const s2 = seccionVacia('Contacto y residencia');
await cabecera(s2, 'Contacto y residencia', 'El correo personal es el canal de las notificaciones del sistema (M14).');
const s2r1 = rejilla(s2);
await poner(s2r1, ['campo','Correo personal','hilda.mora@gmail.com','Normal']);
await poner(s2r1, ['campo','Teléfono *','300 415 88 20','Normal']);
await poner(s2r1, ['selector','Municipio de residencia *','Envigado','Normal']);
const s2r2 = rejilla(s2);
await poner(s2r2, ['campo','Dirección *','Calle 37 Sur # 41-18','Normal']);
await poner(s2r2, ['selector','Tipo de vivienda','Propia','Normal']);
await poner(s2r2, ['hueco']);

const s3 = seccionVacia('Perfil sociodemográfico');
await cabecera(s3, 'Perfil sociodemográfico', 'Alimenta el perfil que se descarga para el Programa de Vigilancia Laboral (CU-019). Los hábitos de vida y salud son dato sensible y se guardan cifrados.');
const s3r1 = rejilla(s3);
await poner(s3r1, ['selector','Nivel educativo','Profesional','Normal']);
await poner(s3r1, ['campo','Personas a cargo','2','Normal']);
await poner(s3r1, ['selector','Medio de transporte','Bus','Normal']);
const s3r2 = rejilla(s3);
await poner(s3r2, ['campo','Hábitos de vida y salud','Fuma ocasionalmente','Normal','Se almacena cifrado y se enmascara en la bitácora.']);
await poner(s3r2, ['campo','Uso del tiempo libre','Leer','Normal']);
await poner(s3r2, ['hueco']);

// ── Pie con el contador de cambios y las acciones
const pie = figma.createAutoLayout('HORIZONTAL', { name:'Pie de formulario' });
pie.primaryAxisAlignItems='SPACE_BETWEEN'; pie.counterAxisAlignItems='CENTER';
cuerpo.appendChild(pie); pie.layoutSizingHorizontal='FILL';
pie.appendChild(await txt('3 campos modificados desde que abrió el formulario', TS.peqN, vSec));
const acc = figma.createAutoLayout('HORIZONTAL', { name:'Acciones' });
acc.setBoundVariable('itemSpacing', sp.sm);
pie.appendChild(acc);
const bCan = setBoton.defaultVariant.createInstance(); acc.appendChild(bCan);
bCan.setProperties({'Tipo':'Secundario','Estado':'Normal','Rotulo#9:0':'Cancelar'});
const bGua = setBoton.defaultVariant.createInstance(); acc.appendChild(bGua);
bGua.setProperties({'Tipo':'Primario','Estado':'Normal','Rotulo#9:0':'Guardar cambios'});

// ── Alto final: el formulario manda
const alto = Math.round(156 + 24 + cuerpo.height + 24);
area.resize(1160, alto);
marco.resize(1440, alto);
lateral.resize(280, alto);

return { createdNodeIds:[marco.id, area.id, cuerpo.id], alto, cuerpoAlto: Math.round(cuerpo.height) };
