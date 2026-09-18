import { Ficha } from '../../../nucleo/empleados';

/**
 * Una ficha del Anexo D completa y coherente, para las pruebas.
 *
 * Vive aparte porque la usan dos suites —`ficha-form.spec.ts` (CU-007/CU-008)
 * y `atender-solicitud.spec.ts` (CU-014)— y una ficha de prueba duplicada se
 * desincroniza en el primer campo nuevo del Anexo D: una suite lo cubriría y
 * la otra no, en silencio. Es el mismo motivo por el que `CambiosDeLaFicha`
 * existe una sola vez en el backend.
 *
 * Los identificadores de catálogo son los de la carga inicial (V11) donde se
 * conocen; lo que importa de ellos aquí es que sean estables y distintos entre
 * sí, para que un mapeo cruzado se note.
 */
export const FICHA_DE_PRUEBA: Ficha = {
  identidad: {
    nombres: 'Ana',
    apellidos: 'Gómez Ruiz',
    fechaNacimiento: '1995-03-20',
    correo: 'ana.gomez@example.com',
    celular: '3001234567',
  },
  medica: {
    grupoSanguineo: 'O+',
    contactoNombre: 'Luis Gómez',
    contactoTelefono: '3007654321',
    parentesco: 'Padre',
  },
  laboral: {
    cargoId: 3,
    turnoElementoId: 12,
    salarioBase: 1800000,
    eps: 'SURA',
    arl: 'SURA',
    fondoPension: 'PORVENIR',
    cajaCompensacion: 'COLSUBSIDIO',
  },
  social: {
    generoElementoId: 3,
    etniaElementoId: 5,
    discapacidadElementoId: 18,
    estadoCivilElementoId: 24,
    tipoViviendaElementoId: 27,
    medioTransporteElementoId: 31,
    nivelEscolaridadElementoId: 42,
    nivelSisbenElementoId: 37,
    ciudadResidencia: 'Armenia',
    profesion: 'Contadora',
    personasACargo: 2,
    ingresosAdicionales: 250000,
    esCabezaDeFamilia: true,
  },
  informacionDeVida: {
    habitosVidaSalud: 'Ciclismo',
    desplazamientoCasaTrabajo: 'Bicicleta',
    hobby: 'Lectura',
  },
  tallas: {
    superior: 'M',
    inferior: 'M',
    calzado: '38',
  },
};

/** La misma ficha con todos los campos opcionales vacíos. */
export const FICHA_CON_OPCIONALES_VACIOS: Ficha = {
  ...FICHA_DE_PRUEBA,
  social: {
    ...FICHA_DE_PRUEBA.social,
    nivelSisbenElementoId: null,
    profesion: null,
    ingresosAdicionales: null,
  },
  informacionDeVida: { habitosVidaSalud: null, desplazamientoCasaTrabajo: null, hobby: null },
  tallas: { superior: null, inferior: null, calzado: null },
};
