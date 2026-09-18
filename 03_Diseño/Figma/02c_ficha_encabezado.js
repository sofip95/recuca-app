// ─────────────────────────────────────────────────────────────────────────────
// Pantalla 02 · Ficha del empleado — encabezado y pestañas
// Unifica la persona de la ficha con la del listado: Hilda Mora Restrepo.
// Hoy el encabezado dice "Restrepo Gómez, Laura", que no existe en ningún otro
// artefacto del proyecto.
//
// Ojo: el título y el subtítulo de ese encabezado tienen sobrescritura directa
// de texto, así que setProperties no basta. Se escriben los nodos.
// ─────────────────────────────────────────────────────────────────────────────
const page = await figma.getNodeByIdAsync('0:1');
await figma.setCurrentPageAsync(page);
for (const st of ['Regular','SemiBold','Bold']) await figma.loadFontAsync({family:'Open Sans', style: st});

const mutated = [];
const hdr = await figma.getNodeByIdAsync('49:529');

async function escribir(nodo, texto){
  for (const s of nodo.getStyledTextSegments(['fontName'])) await figma.loadFontAsync(s.fontName);
  nodo.characters = texto;
  mutated.push(nodo.id);
}

// El título es el texto más grande del encabezado; el subtítulo se llama "Subtitulo".
const textos = hdr.findAll(n => n.type === 'TEXT');
const titulo = textos.filter(n => n.fontSize >= 24).sort((a,b)=>b.fontSize-a.fontSize)[0];
const sub = hdr.findOne(n => n.type === 'TEXT' && n.name === 'Subtitulo');
if (titulo) await escribir(titulo, 'Hilda Mora Restrepo');
if (sub) await escribir(sub, 'CC 1 037 645 210 · Analista de perfiles · Administración · Vínculo n.º 1');

// Botones del encabezado: acción secundaria a la izquierda, principal a la derecha.
const botones = hdr.findAll(n => n.type === 'INSTANCE' && n.name === 'Boton').sort((a,b)=>a.x-b.x);
if (botones[0]) { botones[0].setProperties({'Tipo':'Secundario','Rotulo#9:0':'Registrar retiro'}); mutated.push(botones[0].id); }
if (botones[1]) { botones[1].setProperties({'Tipo':'Primario','Rotulo#9:0':'Editar ficha'}); mutated.push(botones[1].id); }

// Pestañas: la primera activa, el resto inactivas, con los rótulos del inventario.
const rotulos = ['Datos personales','Documentos','Contratos','Novedades','Historial de cambios'];
const pest = (await figma.getNodeByIdAsync('49:547')).children
  .filter(n => n.type === 'INSTANCE' && n.name === 'Pestana').sort((a,b)=>a.x-b.x);
pest.forEach((p,i) => {
  p.setProperties({'Estado': i===0 ? 'Activa' : 'Inactiva', 'Rotulo#11:8': rotulos[i] || p.name});
  mutated.push(p.id);
});

return { mutatedNodeIds: mutated, pestanas: pest.length };
