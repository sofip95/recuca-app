// NOTA (3 sep 2026): este guion es el borrador previo a las correcciones.
// Antes de reejecutarlo, leer «Seis trampas de la API» en 00_Referencia_del_archivo.md:
// hay que fijar propiedades ANTES de appendChild y dar alto explicito a los Campo de texto.
// ─────────────────────────────────────────────────────────────────────────────
// Pantalla 02 · Ficha del empleado — las dos tarjetas de datos
// Se ejecuta con use_figma sobre fileKey 3f8mZHl4QfI2va7SeJhi6M
//
// Estado previo que asume: la pantalla 02 (frame 48:380) ya tiene barra lateral,
// encabezado, pestañas y el bloque "Resumen del vinculo" dentro del auto-layout
// vertical "Cuerpo" (2021:202). Este script le añade la fila de dos tarjetas.
//
// Si "Cuerpo" cambió de id, sustituirlo abajo. Comprobar con:
//   const c = (await figma.getNodeByIdAsync('60:202')).findOne(n => n.name === 'Cuerpo');
// ─────────────────────────────────────────────────────────────────────────────
const page = await figma.getNodeByIdAsync('0:1');
await figma.setCurrentPageAsync(page);
for (const st of ['Regular','SemiBold','Bold']) await figma.loadFontAsync({family:'Open Sans', style: st});

const V = async id => await figma.variables.getVariableByIdAsync(id);
const vSup=await V('VariableID:2:4'), vBor=await V('VariableID:2:27');
const vPri=await V('VariableID:2:17'), vSec=await V('VariableID:2:18'), vTen=await V('VariableID:2:19');
const sp={ xs:await V('VariableID:2:33'), sm:await V('VariableID:2:34'), md:await V('VariableID:2:35'), lg:await V('VariableID:2:36') };
const rMd=await V('VariableID:2:42');
const TS={ cFue:'S:d32fb556925e87c3b577242ac687183a3a2565d5,',
           peqN:'S:da6db2b427ea46201cebb856208697b86779e467,',
           peqF:'S:0df2a91d8eefbb7c526c35d0464528c88e148ce5,',
           micro:'S:ef690d442e3695146a485866edbc7a5392594d5b,' };

const paint = v => figma.variables.setBoundVariableForPaint({type:'SOLID',color:{r:0,g:0,b:0}},'color',v);
async function txt(chars, styleId, colorVar){
  const t = figma.createText();
  t.characters = chars;
  await t.setTextStyleIdAsync(styleId);
  t.fills = [paint(colorVar)];
  return t;
}

const cuerpo = await figma.getNodeByIdAsync('2021:202');
const fila = figma.createAutoLayout('HORIZONTAL', { name: 'Tarjetas de datos' });
fila.setBoundVariable('itemSpacing', sp.lg);
cuerpo.appendChild(fila);
fila.layoutSizingHorizontal = 'FILL';
fila.counterAxisAlignItems = 'STRETCH';

async function tarjeta(titulo, nota, campos){
  const c = figma.createAutoLayout('VERTICAL', { name: 'Tarjeta · '+titulo });
  c.fills=[paint(vSup)]; c.strokes=[paint(vBor)]; c.strokeWeight=1;
  for (const k of ['topLeftRadius','topRightRadius','bottomLeftRadius','bottomRightRadius']) c.setBoundVariable(k, rMd);
  for (const p of ['paddingLeft','paddingRight','paddingTop','paddingBottom']) c.setBoundVariable(p, sp.lg);
  c.setBoundVariable('itemSpacing', sp.md);
  fila.appendChild(c);
  c.layoutSizingHorizontal = 'FILL';

  const cab = figma.createAutoLayout('VERTICAL', { name:'Cabecera' });
  cab.setBoundVariable('itemSpacing', sp.xs);
  c.appendChild(cab); cab.layoutSizingHorizontal='FILL';
  cab.appendChild(await txt(titulo, TS.cFue, vPri));
  const t2 = await txt(nota, TS.micro, vTen);
  cab.appendChild(t2); t2.layoutSizingHorizontal='FILL';

  const linea = figma.createFrame();
  linea.name='Separador'; linea.fills=[paint(vBor)];
  c.appendChild(linea);
  linea.layoutSizingHorizontal='FILL'; linea.layoutSizingVertical='FIXED';
  linea.resize(linea.width, 1);

  for (const [lab,val] of campos){
    const r = figma.createAutoLayout('HORIZONTAL', { name:'Campo · '+lab });
    r.setBoundVariable('itemSpacing', sp.sm);
    r.counterAxisAlignItems='MIN';
    c.appendChild(r); r.layoutSizingHorizontal='FILL';
    r.appendChild(await txt(lab, TS.peqN, vSec));
    const v = await txt(val, TS.peqF, vPri);
    r.appendChild(v);
    v.layoutSizingHorizontal='FILL';        // que envuelva si el valor es largo
    v.textAlignHorizontal='RIGHT';          // etiqueta a la izquierda, dato a la derecha
  }
  return c;
}

const a = await tarjeta('Identificación y contacto', 'Última modificación: 12/08/2026 por María Ochoa', [
  ['Tipo y número de documento','CC 1 037 645 210'],
  ['Fecha de nacimiento','7 de marzo de 1991 · 35 años'],
  ['Sexo','Femenino'],
  ['Estado civil','Soltera'],
  ['Correo personal','hilda.mora@gmail.com'],
  ['Teléfono','300 415 88 20'],
  ['Dirección de residencia','Calle 37 Sur # 41-18, Envigado'],
  ['Tipo de vivienda','Propia']
]);

const b = await tarjeta('Perfil sociodemográfico', 'Contiene datos sensibles · Ley 1581 de 2012', [
  ['Nivel educativo','Profesional'],
  ['Personas a cargo','2'],
  ['Medio de transporte','Bus · 45 minutos'],
  ['Etnia','Ninguna'],
  ['Discapacidad','Ninguna'],
  ['Nivel de Sisbén','Sin registrar'],
  ['Hábitos de vida y salud','Fuma ocasionalmente · natación 2 veces por semana'],
  ['Uso del tiempo libre','Leer']
]);

return { createdNodeIds:[fila.id, a.id, b.id],
         alto: { a: Math.round(a.height), b: Math.round(b.height), cuerpo: Math.round(cuerpo.height) } };
