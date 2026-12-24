<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'

const API_BASE = `http://${window.location.hostname}:8080`

const editandoEntradaId = ref(null)
const cancionEntradaEdicion = ref('')
const estadoAnimoEdicion = ref('')
const notaEdicion = ref('')
const calificacionEdicion = ref(5)
const calificacion = ref(5)

const entradas = ref([])
const cancionSeleccionada = ref('')
const estadoAnimo = ref('')
const notaDiario = ref('')
const notaNuevaElemento = ref(null)
const momentoBorrador = ref(null)
const mensajeEntrada = ref('')
const guardandoEntrada = ref(false)

// La primera línea reservada viaja con la nota en Oracle y en los respaldos.
function leerNotaDiario(nota = '') {
  const contenido = nota || ''
  const marca = contenido.match(/^⟦Momento (\d{1,7})⟧(?:\r?\n|$)/)
  return marca
    ? { segundo: Number(marca[1]), texto: contenido.slice(marca[0].length) }
    : { segundo: null, texto: contenido }
}

function guardarNotaConMomento(texto, segundo) {
  return segundo === null ? texto : ['⟦Momento ' + segundo + '⟧', texto].join('\n')
}

const momentoNuevaEntrada = computed(() =>
  String(momentoBorrador.value?.cancionId) === String(cancionSeleccionada.value)
    ? momentoBorrador.value.segundo : null
)
const momentoEntradaEditada = computed(() => {
  const entrada = entradas.value.find(({ id }) => id === editandoEntradaId.value)
  return entrada && String(entrada.cancionId) === String(cancionEntradaEdicion.value)
    ? leerNotaDiario(entrada.nota).segundo : null
})
const limiteNotaNueva = computed(() => 4000 - guardarNotaConMomento('', momentoNuevaEntrada.value).length)
const limiteNotaEditada = computed(() => 4000 - guardarNotaConMomento('', momentoEntradaEditada.value).length)

const saltoRecuerdo = ref(0)
const hoyRecuerdo = new Date()
const diaRecuerdo = Math.floor(Date.UTC(hoyRecuerdo.getFullYear(), hoyRecuerdo.getMonth(), hoyRecuerdo.getDate()) / 86400000)
const recuerdos = computed(() => {
  const hoy = claveFechaCalendario(hoyRecuerdo)
  return entradas.value.filter((entrada) => {
    const fecha = entrada.fechaEscucha?.slice(0, 10)
    return fecha && fecha < hoy
  })
})
const recuerdo = computed(() =>
  recuerdos.value.length ? recuerdos.value[(diaRecuerdo + saltoRecuerdo.value) % recuerdos.value.length] : null
)

function abrirRecuerdo(entrada) {
  const clave = entrada.fechaEscucha.slice(0, 10)
  const [anio, mes] = clave.split('-').map(Number)
  mesCalendario.value = new Date(anio, mes - 1, 1)
  fechaSeleccionadaCalendario.value = clave
}

const album = ref('')
const imagen = ref('')
const spotifyUrl = ref('')
const consultaSpotify = ref('')
const resultadosSpotify = ref([])
const buscandoSpotify = ref(false)

const editandoId = ref(null)
const tituloEdicion = ref('')
const artistaEdicion = ref('')

const textoFiltro = ref('')
const filtroAnimo = ref('')
const fechaDesde = ref('')
const fechaHasta = ref('')

const diasSemanaCalendario = [
  'Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'
]

const mesCalendario = ref(
    new Date(new Date().getFullYear(), new Date().getMonth(), 1)
)
const fechaSeleccionadaCalendario = ref('')

const tituloMesCalendario = computed(() =>
    mesCalendario.value.toLocaleDateString('es-MX', {
      month: 'long',
      year: 'numeric'
    })
)

const entradasAgrupadasPorFecha = computed(() => {
  const grupos = {}

  for (const entrada of entradas.value) {
    const fecha = (entrada.fechaEscucha || '').slice(0, 10)
    if (!fecha) continue

    if (!grupos[fecha]) grupos[fecha] = []
    grupos[fecha].push(entrada)
  }

  return grupos
})

function claveFechaCalendario(fecha) {
  const anio = fecha.getFullYear()
  const mes = String(fecha.getMonth() + 1).padStart(2, '0')
  const dia = String(fecha.getDate()).padStart(2, '0')

  return `${anio}-${mes}-${dia}`
}

const fechaHoyCalendario = computed(() =>
    claveFechaCalendario(new Date())
)

function claseAnimoCalendario(animo) {
  const clases = {
    Feliz: 'animo-feliz',
    Tranquilo: 'animo-tranquilo',
    Motivado: 'animo-motivado',
    Melancólico: 'animo-melancolico',
    Enérgico: 'animo-energico',
    Reflexivo: 'animo-reflexivo'
  }

  return clases[animo] || 'animo-otro'
}

const diasCalendario = computed(() => {
  const anio = mesCalendario.value.getFullYear()
  const mes = mesCalendario.value.getMonth()
  const desplazamiento = (new Date(anio, mes, 1).getDay() + 6) % 7
  const cantidadDias = new Date(anio, mes + 1, 0).getDate()
  const cantidadCeldas = Math.ceil((desplazamiento + cantidadDias) / 7) * 7

  return Array.from({ length: cantidadCeldas }, (_, indice) => {
    const dia = indice - desplazamiento + 1

    if (dia < 1 || dia > cantidadDias) return null

    const clave =
        `${anio}-${String(mes + 1).padStart(2, '0')}-` +
        String(dia).padStart(2, '0')

    const entradasDelDia = entradasAgrupadasPorFecha.value[clave] || []

    return {
      clave,
      dia,
      cantidad: entradasDelDia.length,
      animos: [...new Set(
          entradasDelDia
              .map((entrada) => entrada.estadoAnimo)
              .filter(Boolean)
      )]
    }
  })
})



const entradasDelDiaSeleccionado = computed(() =>
    entradasAgrupadasPorFecha.value[fechaSeleccionadaCalendario.value] || []
)

const fechaSeleccionadaTexto = computed(() => {
  if (!fechaSeleccionadaCalendario.value) return ''

  const [anio, mes, dia] = fechaSeleccionadaCalendario.value
      .split('-')
      .map(Number)

  return new Date(anio, mes - 1, dia).toLocaleDateString('es-MX', {
    day: 'numeric',
    month: 'long',
    year: 'numeric'
  })
})

function cambiarMesCalendario(cambio) {
  const fecha = mesCalendario.value

  mesCalendario.value = new Date(
      fecha.getFullYear(),
      fecha.getMonth() + cambio,
      1
  )

  fechaSeleccionadaCalendario.value = ''
}

function irAHoyCalendario() {
  const hoy = new Date()

  mesCalendario.value = new Date(
      hoy.getFullYear(),
      hoy.getMonth(),
      1
  )

  fechaSeleccionadaCalendario.value = claveFechaCalendario(hoy)
}

function seleccionarDiaCalendario(fecha) {
  if (fecha) fechaSeleccionadaCalendario.value = fecha.clave
}

function verFechaSeleccionadaEnDiario() {
  if (!fechaSeleccionadaCalendario.value) return

  fechaDesde.value = fechaSeleccionadaCalendario.value
  fechaHasta.value = fechaSeleccionadaCalendario.value
  textoFiltro.value = ''
  filtroAnimo.value = ''
  paginaEntradas.value = 1

  document.getElementById('diario')?.scrollIntoView({
    behavior: 'smooth'
  })
}



const canciones = ref([])
const titulo = ref('')
const artista = ref('')
const mensaje = ref('')
const guardando = ref(false)

const filtroCanciones = ref('')
const fragmentoDiario = ref(window.location.hash)
const vistaEscuchar = computed(() => fragmentoDiario.value === '#escuchar')
const vistaAtlas = computed(() => fragmentoDiario.value === '#atlas')
const filtroEscuchar = ref('')
const temasVisuales = [
  { id: 'esmeralda', nombre: 'Esmeralda' },
  { id: 'ambar', nombre: 'Ámbar' },
  { id: 'violeta', nombre: 'Violeta' },
  { id: 'oceano', nombre: 'Océano' }
]

function preferenciaVisual(clave, inicial, opciones) {
  let guardado
  try {
    guardado = localStorage.getItem(clave)
  } catch {
    // La preferencia aún se puede cambiar durante esta visita.
  }
  const valor = ref(opciones.includes(guardado) ? guardado : inicial)
  watch(valor, (nuevo) => {
    try {
      localStorage.setItem(clave, nuevo)
    } catch {
      // El navegador puede bloquear el almacenamiento local.
    }
  })
  return valor
}

const idsTemas = temasVisuales.map(({ id }) => id)
const temaEscuchar = preferenciaVisual('diario.temaEscuchar', 'esmeralda', idsTemas)
const temaDiario = preferenciaVisual('diario.temaDiario', 'clasico', ['clasico', ...idsTemas])
const disenoEscuchar = preferenciaVisual('diario.disenoEscuchar', 'escenario', ['escenario', 'portadas', 'letra'])
const ordenEscuchar = preferenciaVisual('diario.ordenEscuchar', 'original', [
  'original', 'titulo', 'artista', 'recientes', 'antiguas'
])
const comparadorEscuchar = new Intl.Collator('es-MX', { sensitivity: 'base', numeric: true })

function ordenarCancionesEscuchar(lista) {
  const orden = ordenEscuchar.value
  if (orden === 'original') return lista

  const ordenPorId = (a, b) => Number(a.id) - Number(b.id)
  if (orden === 'recientes') return [...lista].sort((a, b) => ordenPorId(b, a))
  if (orden === 'antiguas') return [...lista].sort(ordenPorId)

  const segundoCampo = orden === 'titulo' ? 'artista' : 'titulo'
  return [...lista].sort((a, b) =>
    comparadorEscuchar.compare(a[orden], b[orden]) ||
    comparadorEscuchar.compare(a[segundoCampo], b[segundoCampo]) ||
    ordenPorId(a, b)
  )
}

const fondoPortada = preferenciaVisual('diario.fondoPortada', 'si', ['si', 'no'])
const mostrarBiblioteca = ref(true)
const concentracion = ref(false)
const disenoVisibleEscuchar = computed(() => concentracion.value ? 'escenario' : disenoEscuchar.value)
const colecciones = ref([])
const coleccionActivaNombre = ref('')
const nombreColeccion = ref('')
const mensajeColecciones = ref('')
const claveColecciones = 'diario.colecciones'

const claveAtlas = 'diario.atlas'
const capitulosAtlas = ref([])
const capituloAtlasId = ref('')
const editandoCapituloAtlas = ref(false)
const editandoMomentoAtlasId = ref('')
const borradorCapituloAtlas = ref(nuevoCapituloAtlas())
const borradorMomentoAtlas = ref(nuevoMomentoAtlas())
const mostrarEditorMomentoAtlas = ref(false)
const editorMomentoAtlas = ref(null)
const mensajeAtlas = ref('')
const avisoAlmacenamientoAtlas = ref('')

function nuevoCapituloAtlas() {
  return { titulo: '', desde: '', hasta: '', reflexion: '' }
}

function nuevoMomentoAtlas() {
  return { tipo: 'momento', origen: '', titulo: '', fecha: '', nota: '', reflexion: '' }
}

function idAtlas() {
  return window.crypto?.randomUUID?.() ?? [Date.now().toString(36), Math.random().toString(36).slice(2)].join('-')
}

function textoAtlas(valor, longitud) {
  return typeof valor === 'string' ? valor.slice(0, longitud) : ''
}

function fechaAtlas(valor) {
  return typeof valor === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(valor) ? valor : ''
}

function fusionarAtlas(datos) {
  if (!Array.isArray(datos)) return
  const capitulos = new Map(capitulosAtlas.value.map((capitulo) => [capitulo.id, capitulo]))

  for (const dato of datos) {
    const id = textoAtlas(dato?.id, 100)
    const titulo = textoAtlas(dato?.titulo, 100).trim()
    if (!id || !titulo || capitulos.has(id)) continue

    const momentos = new Map()
    for (const momento of Array.isArray(dato.momentos) ? dato.momentos : []) {
      const idMomento = textoAtlas(momento?.id, 100)
      const tituloMomento = textoAtlas(momento?.titulo, 180).trim()
      if (!idMomento || !tituloMomento || momentos.has(idMomento)) continue

      momentos.set(idMomento, {
        id: idMomento,
        tipo: ['entrada', 'cancion'].includes(momento.tipo) ? momento.tipo : 'momento',
        titulo: tituloMomento,
        artista: textoAtlas(momento.artista, 250),
        fecha: fechaAtlas(momento.fecha),
        nota: textoAtlas(momento.nota, 4000),
        reflexion: textoAtlas(momento.reflexion, 4000),
        uri: typeof momento.uri === 'string' && /^spotify:track:[A-Za-z0-9]+$/.test(momento.uri) ? momento.uri : '',
        segundo: Number.isInteger(momento.segundo) && momento.segundo >= 0 ? momento.segundo : null
      })
    }

    capitulos.set(id, {
      id, titulo,
      desde: fechaAtlas(dato.desde),
      hasta: fechaAtlas(dato.hasta),
      reflexion: textoAtlas(dato.reflexion, 4000),
      momentos: [...momentos.values()]
    })
  }

  capitulosAtlas.value = [...capitulos.values()]
  if (!capituloAtlasId.value) capituloAtlasId.value = capitulosAtlas.value[0]?.id || ''
}

try {
  fusionarAtlas(JSON.parse(localStorage.getItem(claveAtlas) || '[]'))
} catch {
  avisoAlmacenamientoAtlas.value = 'No se pudo recuperar el Atlas guardado en este navegador.'
}

watch(capitulosAtlas, (valor) => {
  try {
    localStorage.setItem(claveAtlas, JSON.stringify(valor))
    avisoAlmacenamientoAtlas.value = ''
  } catch {
    avisoAlmacenamientoAtlas.value = 'El navegador no pudo guardar el Atlas. Exporta un respaldo para conservar los cambios.'
  }
})

const capitulosAtlasOrdenados = computed(() => [...capitulosAtlas.value].sort((a, b) =>
  (b.desde || '0000').localeCompare(a.desde || '0000') || a.titulo.localeCompare(b.titulo, 'es')
))
const capituloAtlas = computed(() => capitulosAtlas.value.find(({ id }) => id === capituloAtlasId.value))
const momentosAtlasOrdenados = computed(() => [...(capituloAtlas.value?.momentos || [])].sort((a, b) =>
  (a.fecha || '9999').localeCompare(b.fecha || '9999')
))
const recuerdosPorPaginaAtlas = 3
const paginaAtlas = ref(1)
const totalPaginasAtlas = computed(() =>
  Math.max(1, Math.ceil(momentosAtlasOrdenados.value.length / recuerdosPorPaginaAtlas))
)
const recuerdosAtlasPaginados = computed(() => {
  const desde = (paginaAtlas.value - 1) * recuerdosPorPaginaAtlas
  return momentosAtlasOrdenados.value.slice(desde, desde + recuerdosPorPaginaAtlas)
})
watch(totalPaginasAtlas, (total) => {
  paginaAtlas.value = Math.min(paginaAtlas.value, total)
})

const cancionesAtlasPorUri = computed(() =>
  new Map(canciones.value.filter((cancion) => spotifyTrackUri(cancion.spotifyUrl))
    .map((cancion) => [spotifyTrackUri(cancion.spotifyUrl), cancion]))
)

function cancelarCapituloAtlas() {
  editandoCapituloAtlas.value = false
  borradorCapituloAtlas.value = nuevoCapituloAtlas()
  mensajeAtlas.value = ''
}

function cancelarMomentoAtlas() {
  editandoMomentoAtlasId.value = ''
  mostrarEditorMomentoAtlas.value = false
  borradorMomentoAtlas.value = nuevoMomentoAtlas()
  mensajeAtlas.value = ''
}

function seleccionarCapituloAtlas(id) {
  capituloAtlasId.value = id
  paginaAtlas.value = 1
  cancelarCapituloAtlas()
  cancelarMomentoAtlas()
}

function abrirEditorCapituloAtlas() {
  cancelarMomentoAtlas()
  if (!capituloAtlas.value) return
  const { titulo, desde, hasta, reflexion } = capituloAtlas.value
  borradorCapituloAtlas.value = { titulo, desde, hasta, reflexion }
  editandoCapituloAtlas.value = true
}

function actualizarCapituloAtlas(capitulo) {
  capitulosAtlas.value = capitulosAtlas.value.map((actual) => actual.id === capitulo.id ? capitulo : actual)
}

function guardarCapituloAtlas() {
  const { titulo, desde, hasta, reflexion } = borradorCapituloAtlas.value
  if (!titulo.trim()) {
    mensajeAtlas.value = 'Escribe un nombre para el capítulo.'
    return
  }
  if (desde && hasta && hasta < desde) {
    mensajeAtlas.value = 'La fecha final debe ser igual o posterior a la inicial.'
    return
  }

  const datos = { titulo: titulo.trim(), desde, hasta, reflexion: reflexion.trim() }
  if (editandoCapituloAtlas.value && capituloAtlas.value) {
    actualizarCapituloAtlas({ ...capituloAtlas.value, ...datos })
    cancelarCapituloAtlas()
  } else {
    const id = idAtlas()
    capitulosAtlas.value = [...capitulosAtlas.value, { id, ...datos, momentos: [] }]
    seleccionarCapituloAtlas(id)
  }
  mensajeAtlas.value = 'Capítulo guardado.'
}

function eliminarCapituloAtlas() {
  const capitulo = capituloAtlas.value
  if (!capitulo || !window.confirm('¿Borrar «' + capitulo.titulo + '» y sus recuerdos del Atlas?')) return
  capitulosAtlas.value = capitulosAtlas.value.filter(({ id }) => id !== capitulo.id)
  seleccionarCapituloAtlas(capitulosAtlasOrdenados.value[0]?.id || '')
  mensajeAtlas.value = 'Capítulo eliminado.'
}

function abrirEditorMomentoAtlas(momento = null) {
  cancelarCapituloAtlas()
  cancelarMomentoAtlas()
  mostrarEditorMomentoAtlas.value = true
  nextTick(() => {
    editorMomentoAtlas.value?.scrollIntoView({ block: 'nearest' })
    editorMomentoAtlas.value?.querySelector('input, select')?.focus({ preventScroll: true })
  })
  if (!momento) return
  editandoMomentoAtlasId.value = momento.id
  const { tipo, titulo, fecha, nota, reflexion } = momento
  borradorMomentoAtlas.value = { tipo, origen: '', titulo, fecha, nota, reflexion }
}

function origenMomentoAtlas({ tipo, origen }) {
  if (tipo === 'momento') return { artista: '', uri: '', segundo: null }
  const entrada = tipo === 'entrada' ? entradas.value.find(({ id }) => String(id) === origen) : null
  const cancionId = tipo === 'entrada' ? entrada?.cancionId : origen
  const cancion = canciones.value.find(({ id }) => String(id) === String(cancionId))
  const datos = entrada || cancion
  if (!datos) return null

  const { texto, segundo } = leerNotaDiario(entrada?.nota)
  return {
    titulo: datos.titulo,
    artista: datos.artista || '',
    uri: spotifyTrackUri(cancion?.spotifyUrl),
    segundo,
    fecha: fechaAtlas(entrada?.fechaEscucha?.slice(0, 10)),
    nota: texto
  }
}

function guardarMomentoAtlas() {
  const capitulo = capituloAtlas.value
  if (!capitulo) return

  const borrador = borradorMomentoAtlas.value
  const actual = capitulo.momentos.find(({ id }) => id === editandoMomentoAtlasId.value)
  const origen = actual || origenMomentoAtlas(borrador)
  if (!origen) {
    mensajeAtlas.value = 'Elige la canción o entrada que quieres añadir.'
    return
  }
  const titulo = borrador.titulo.trim() || origen.titulo
  if (!titulo) {
    mensajeAtlas.value = 'Escribe un nombre para el recuerdo.'
    return
  }

  const momento = {
    id: actual?.id || idAtlas(),
    tipo: borrador.tipo,
    titulo,
    artista: origen.artista,
    uri: origen.uri,
    segundo: origen.segundo,
    fecha: actual ? borrador.fecha : borrador.fecha || origen.fecha || '',
    nota: actual ? borrador.nota.trim() : borrador.nota.trim() || origen.nota || '',
    reflexion: borrador.reflexion.trim()
  }

  actualizarCapituloAtlas({
    ...capitulo,
    momentos: actual
      ? capitulo.momentos.map((item) => item.id === actual.id ? momento : item)
      : [...capitulo.momentos, momento]
  })
  const indice = momentosAtlasOrdenados.value.findIndex(({ id }) => id === momento.id)
  if (indice >= 0) paginaAtlas.value = Math.floor(indice / recuerdosPorPaginaAtlas) + 1
  cancelarMomentoAtlas()
  mensajeAtlas.value = 'Recuerdo guardado.'
}

function eliminarMomentoAtlas(momento) {
  const capitulo = capituloAtlas.value
  if (!capitulo || !window.confirm('¿Quitar «' + momento.titulo + '» de este capítulo?')) return
  actualizarCapituloAtlas({ ...capitulo, momentos: capitulo.momentos.filter(({ id }) => id !== momento.id) })
  cancelarMomentoAtlas()
  mensajeAtlas.value = 'Recuerdo quitado del capítulo.'
}

function escucharMomentoAtlas(momento) {
  const cancion = cancionesAtlasPorUri.value.get(momento.uri)
  if (!cancion) return
  coleccionActivaNombre.value = ''
  editarColeccion.value = false
  window.location.hash = '#escuchar'
  void abrirReproductorFlotante(cancion, true, momento.segundo)
}

function fusionarColecciones(lista) {
  if (!Array.isArray(lista)) return
  const existentes = new Map(colecciones.value.map((coleccion) => [coleccion.nombre.toLocaleLowerCase(), coleccion]))
  for (const coleccion of lista) {
    const nombre = typeof coleccion?.nombre === 'string' ? coleccion.nombre.trim().slice(0, 50) : ''
    if (!nombre || !Array.isArray(coleccion.uris)) continue
    const clave = nombre.toLocaleLowerCase()
    const existente = existentes.get(clave)
    const uris = coleccion.uris.filter((uri) => typeof uri === 'string' && /^spotify:track:[A-Za-z0-9]+$/.test(uri))
    existentes.set(clave, { nombre: existente?.nombre || nombre, uris: [...new Set([...(existente?.uris || []), ...uris])] })
  }
  colecciones.value = [...existentes.values()]
}

try {
  fusionarColecciones(JSON.parse(localStorage.getItem(claveColecciones) || '[]'))
} catch {
  mensajeColecciones.value = 'No se pudieron leer tus colecciones guardadas.'
}

watch(colecciones, (lista) => {
  try {
    localStorage.setItem(claveColecciones, JSON.stringify(lista))
  } catch {
    mensajeColecciones.value = 'No se pudieron guardar en este navegador. Exporta un respaldo para conservarlas.'
  }
})

const coleccionActiva = computed(() =>
  colecciones.value.find(({ nombre }) => nombre === coleccionActivaNombre.value)
)

function crearColeccion() {
  const nombre = nombreColeccion.value.trim()
  if (!nombre) return
  if (colecciones.value.some((coleccion) => coleccion.nombre.toLocaleLowerCase() === nombre.toLocaleLowerCase())) {
    mensajeColecciones.value = 'Ya existe una colección con ese nombre.'
    return
  }
  mensajeColecciones.value = ''
  colecciones.value = [...colecciones.value, { nombre, uris: [] }]
  coleccionActivaNombre.value = nombre
  editarColeccion.value = true
  filtroEscuchar.value = ''
  nombreColeccion.value = ''
}

function alternarCancionColeccion(cancion) {
  const activa = coleccionActiva.value
  if (!activa) return
  const uri = spotifyTrackUri(cancion.spotifyUrl)
  if (!uri) return
  const uris = activa.uris.includes(uri) ? activa.uris.filter((actual) => actual !== uri) : [...activa.uris, uri]
  colecciones.value = colecciones.value.map((coleccion) =>
    coleccion.nombre === activa.nombre ? { ...coleccion, uris } : coleccion
  )
}

function eliminarColeccion() {
  const activa = coleccionActiva.value
  if (!activa || !window.confirm('¿Eliminar la colección «' + activa.nombre + '»?')) return
  colecciones.value = colecciones.value.filter(({ nombre }) => nombre !== activa.nombre)
  coleccionActivaNombre.value = ''
  editarColeccion.value = false
}

function alternarConcentracion() {
  concentracion.value = !concentracion.value
  if (concentracion.value) {
    mostrarSpotify.value = false
    window.scrollTo(0, 0)
  }
}

async function anotarMomento() {
  const cancion = cancionReproductor.value
  if (!cancion || duracionSegundos.value <= 0) return

  cancionSeleccionada.value = cancion.id
  momentoBorrador.value = { cancionId: cancion.id, segundo: Math.floor(posicionCancionSegundos.value) }
  window.location.hash = '#nueva-entrada'
  actualizarVistaDiario()
  await nextTick()
  notaNuevaElemento.value?.closest('section')?.scrollIntoView({ block: 'start' })
  notaNuevaElemento.value?.focus({ preventScroll: true })
}

function reproducirMomento(entrada) {
  const { segundo } = leerNotaDiario(entrada.nota)
  const cancion = cancionesEscuchar.value.find(({ id }) => String(id) === String(entrada.cancionId))
  if (!cancion || segundo === null) return

  coleccionActivaNombre.value = ''
  editarColeccion.value = false
  window.location.hash = '#escuchar'
  void abrirReproductorFlotante(cancion, true, segundo)
}
const mostrarSpotify = ref(false)
const controladorDisponible = ref(false)
const pausada = ref(true)
const duracionSegundos = ref(0)

let pausaManualEscuchar = false

function alternarReproduccion() {
  pausaManualEscuchar = !pausada.value
  spotifyEmbedController?.togglePlay()
}

function avanzarAlTerminar(datos, estadoAnterior) {
  if (!vistaEscuchar.value || pausaManualEscuchar || datos.isBuffering ||
      datos.isPaused !== true || estadoAnterior.pausada) return

  const posicion = posicionCancionSegundos.value
  const duracion = duracionSegundos.value
  // Spotify puede reportar el final o devolver la posición al inicio.
  const llegoAlFinal = duracion > 0 && posicion >= duracion - 0.2
  const volvioAlInicio = posicion <= 0.2 &&
    estadoAnterior.duracion > 0 &&
    estadoAnterior.posicion >= estadoAnterior.duracion - 1.5

  if (llegoAlFinal || volvioAlInicio) cambiarCancionEscuchar(1)
}

function buscarPosicionCancion(evento) {
  const segundos = evento.currentTarget.valueAsNumber
  if (!spotifyEmbedController || !Number.isFinite(segundos) || duracionSegundos.value <= 0) return

  const posicion = Math.min(Math.floor(duracionSegundos.value), Math.max(0, segundos))
  spotifyEmbedController.seek(posicion)
}

function tiempoCancion(segundos) {
  const total = Math.floor(segundos)
  return [Math.floor(total / 60), String(total % 60).padStart(2, '0')].join(':')
}

async function alternarControlesSpotify() {
  mostrarSpotify.value = !mostrarSpotify.value
  if (!mostrarSpotify.value) return

  await nextTick()
  spotifyEmbedContainer.value?.scrollIntoView({ block: 'center' })
}
const cancionesEscuchar = computed(() =>
  canciones.value.filter((cancion) => spotifyTrackUri(cancion.spotifyUrl))
)
const colaEscuchar = computed(() => {
  const activa = coleccionActiva.value
  const lista = activa
    ? activa.uris.map((uri) => cancionesEscuchar.value.find((cancion) => spotifyTrackUri(cancion.spotifyUrl) === uri)).filter(Boolean)
    : cancionesEscuchar.value
  return ordenarCancionesEscuchar(lista)
})
const editarColeccion = ref(false)
const cancionesEscucharFiltradas = computed(() => {
  const filtro = filtroEscuchar.value.trim().toLocaleLowerCase()
  const fuente = editarColeccion.value ? ordenarCancionesEscuchar(cancionesEscuchar.value) : colaEscuchar.value
  return fuente.filter((cancion) =>
    [cancion.titulo, cancion.artista, cancion.album].join(' ').toLocaleLowerCase().includes(filtro)
  )
})
const cancionesPorPaginaEscuchar = 24
const paginaEscuchar = ref(1)
const totalPaginasEscuchar = computed(() =>
  Math.max(1, Math.ceil(cancionesEscucharFiltradas.value.length / cancionesPorPaginaEscuchar))
)
const inicioPaginaEscuchar = computed(() => (paginaEscuchar.value - 1) * cancionesPorPaginaEscuchar)
const cancionesEscucharPaginadas = computed(() => {
  const inicio = inicioPaginaEscuchar.value
  return cancionesEscucharFiltradas.value.slice(inicio, inicio + cancionesPorPaginaEscuchar)
})

watch([filtroEscuchar, coleccionActivaNombre, editarColeccion, ordenEscuchar], () => {
  paginaEscuchar.value = 1
})
watch(totalPaginasEscuchar, (total) => {
  paginaEscuchar.value = Math.min(paginaEscuchar.value, total)
})

const aleatorioEscuchar = ref(false)
const ordenAleatorioEscuchar = ref([])

function mezclarColaEscuchar() {
  const actual = cancionReproductor.value?.id
  const ids = colaEscuchar.value.map(({ id }) => id)
  const pendientes = ids.filter((id) => id !== actual)

  for (let i = pendientes.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1))
    const id = pendientes[i]
    pendientes[i] = pendientes[j]
    pendientes[j] = id
  }

  ordenAleatorioEscuchar.value = ids.includes(actual) ? [actual, ...pendientes] : pendientes
}

function alternarAleatorioEscuchar() {
  aleatorioEscuchar.value = !aleatorioEscuchar.value
  if (aleatorioEscuchar.value) mezclarColaEscuchar()
}

watch([
  coleccionActivaNombre,
  () => colaEscuchar.value.map(({ id }) => String(id)).sort().join(',')
], () => {
  if (aleatorioEscuchar.value) mezclarColaEscuchar()
})

const colaReproduccionEscuchar = computed(() => {
  if (!aleatorioEscuchar.value) return colaEscuchar.value
  const porId = new Map(colaEscuchar.value.map((cancion) => [cancion.id, cancion]))
  return ordenAleatorioEscuchar.value.map((id) => porId.get(id)).filter(Boolean)
})
const indiceCancionEscuchar = computed(() =>
  colaReproduccionEscuchar.value.findIndex((cancion) => cancion.id === cancionReproductor.value?.id)
)

const portadasVecinas = computed(() =>
  [-1, 1].map((paso) => ({
    paso,
    cancion: indiceCancionEscuchar.value < 0
      ? null
      : colaReproduccionEscuchar.value[indiceCancionEscuchar.value + paso]
  }))
)

function cambiarCancionEscuchar(paso) {
  const cancion = colaReproduccionEscuchar.value[indiceCancionEscuchar.value + paso]
  if (cancion) void seleccionarCancionEscuchar(cancion)
}

function seleccionarCancionEscuchar(cancion) {
  if (aleatorioEscuchar.value && indiceCancionEscuchar.value < 0 && ordenAleatorioEscuchar.value.includes(cancion.id)) {
    ordenAleatorioEscuchar.value = [cancion.id, ...ordenAleatorioEscuchar.value.filter((id) => id !== cancion.id)]
  }
  return abrirReproductorFlotante(cancion, true)
}

function actualizarVistaDiario() {
  const anterior = fragmentoDiario.value
  const siguiente = window.location.hash
  if (anterior === siguiente) return

  fragmentoDiario.value = siguiente
  if (!vistaEscuchar.value) concentracion.value = false
  if (vistaAtlas.value || vistaEscuchar.value || !siguiente) {
    nextTick(() => window.scrollTo(0, 0))
  } else if (anterior === '#atlas' || anterior === '#escuchar') {
    nextTick(() => document.getElementById(siguiente.slice(1))?.scrollIntoView({ block: 'start' }))
  }
}
const cancionReproductor = ref(null)
const vistaReproductor = ref('portada')
const letrasVisibles = computed(() => vistaEscuchar.value
  ? disenoVisibleEscuchar.value !== 'portadas'
  : vistaReproductor.value === 'letra')
const letrasNormales = ref('')
const letrasSincronizadas = ref('')
const cargandoLetras = ref(false)
const errorLetras = ref('')
const posicionCancionSegundos = ref(0)



const panelLetrasElemento = ref(null)
const lineasSincronizadas = computed(() => {
  if (!letrasSincronizadas.value) return []

  const lineas = []

  for (const linea of letrasSincronizadas.value.split(/\r?\n/)) {
    const marcas = [...linea.matchAll(/\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\]/g)]
    const texto = linea.replace(/\[[^\]]+\]/g, '').trim()

    if (!texto) continue

    for (const marca of marcas) {
      const minutos = Number(marca[1])
      const segundos = Number(marca[2])
      const fraccion = marca[3] || ''
      const decimales = fraccion ? Number(`0.${fraccion}`) : 0

      lineas.push({
        tiempo: minutos * 60 + segundos + decimales,
        texto
      })
    }
  }

  return lineas.sort((a, b) => a.tiempo - b.tiempo)
})

const indiceLineaActual = computed(() => {
  let indice = -1

  for (let i = 0; i < lineasSincronizadas.value.length; i++) {
    if (lineasSincronizadas.value[i].tiempo <= posicionCancionSegundos.value) {
      indice = i
    } else {
      break
    }
  }

  return indice
})

watch([letrasVisibles, indiceLineaActual, vistaEscuchar, disenoVisibleEscuchar], async ([visible, indice]) => {
  if (!visible || indice < 0) return

  await nextTick()

  const panel = panelLetrasElemento.value
  const lineaActual = panel?.querySelector('.linea-letra-actual')

  if (!panel || !lineaActual) return

  const posicion =
      lineaActual.offsetTop -
      panel.clientHeight * 0.4 +
      lineaActual.clientHeight / 2

  panel.scrollTo({
    top: posicion,
    behavior: 'smooth'
  })
})


const spotifyEmbedContainer = ref(null)
let spotifyEmbedController = null
let spotifyApiPromise = null
let solicitudLetras = null
let creandoReproductor = false
let sesionReproductor = 0
const errorReproductor = ref('')
const reproductorElemento = ref(null)
const posicionReproductor = ref(null)
let desplazamientoReproductor = null

const estiloReproductor = computed(() => {
  if (!posicionReproductor.value) return {}

  return {
    left: `${posicionReproductor.value.x}px`,
    top: `${posicionReproductor.value.y}px`,
    right: 'auto',
    bottom: 'auto'
  }
})


const cancionesFiltradas = computed(() => {
  const texto = filtroCanciones.value.trim().toLocaleLowerCase()

  return canciones.value.filter((cancion) =>
      `${cancion.titulo} ${cancion.artista} ${cancion.album || ''}`
          .toLocaleLowerCase()
          .includes(texto)
  )
})

const entradasFiltradas = computed(() => {
  const texto = textoFiltro.value.trim().toLocaleLowerCase()

  return entradas.value.filter((entrada) => {
    const fecha = (entrada.fechaEscucha || '').slice(0, 10)
    const contenido = [
      entrada.titulo,
      entrada.artista,
      entrada.nota || ''
    ].join(' ').toLocaleLowerCase()

    return (!texto || contenido.includes(texto))
        && (!filtroAnimo.value || entrada.estadoAnimo === filtroAnimo.value)
        && (!fechaDesde.value || fecha >= fechaDesde.value)
        && (!fechaHasta.value || fecha <= fechaHasta.value)
  })
})

const paginaCanciones = ref(1)
const paginaEntradas = ref(1)
const elementosPorPagina = 10

const totalPaginasCanciones = computed(() =>
    Math.max(1, Math.ceil(cancionesFiltradas.value.length / elementosPorPagina))
)

const cancionesPaginadas = computed(() => {
  const inicio = (paginaCanciones.value - 1) * elementosPorPagina
  return cancionesFiltradas.value.slice(inicio, inicio + elementosPorPagina)
})

const totalPaginasEntradas = computed(() =>
    Math.max(1, Math.ceil(entradasFiltradas.value.length / elementosPorPagina))
)

const entradasPaginadas = computed(() => {
  const inicio = (paginaEntradas.value - 1) * elementosPorPagina
  return entradasFiltradas.value.slice(inicio, inicio + elementosPorPagina)
})

watch(cancionesFiltradas, () => {
  paginaCanciones.value = 1
})

watch(entradasFiltradas, () => {
  paginaEntradas.value = 1
})


const resumen = computed(() => {
  const total = entradas.value.length

  const promedio = total
      ? (
          entradas.value.reduce(
              (suma, entrada) => suma + Number(entrada.calificacion || 0),
              0
          ) / total
      ).toFixed(1)
      : '0.0'

  const conteoAnimos = {}
  const conteoArtistas = {}

  for (const entrada of entradas.value) {
    conteoAnimos[entrada.estadoAnimo] =
        (conteoAnimos[entrada.estadoAnimo] || 0) + 1

    conteoArtistas[entrada.artista] =
        (conteoArtistas[entrada.artista] || 0) + 1
  }

  const animoFrecuente = Object.entries(conteoAnimos)
      .sort((a, b) => b[1] - a[1])[0]?.[0] || '—'

  const artistaFrecuente = Object.entries(conteoArtistas)
      .sort((a, b) => b[1] - a[1])[0]?.[0] || '—'

  return { total, promedio, animoFrecuente, artistaFrecuente }
})

async function cargarCanciones() {
  const respuesta = await fetch(`${API_BASE}/api/canciones`)
  if (!respuesta.ok) throw new Error(`Error HTTP ${respuesta.status}`)
  canciones.value = await respuesta.json()
}

async function agregarCancion() {
  mensaje.value = ''
  guardando.value = true

  try {
    const respuesta = await fetch(`${API_BASE}/api/canciones`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        titulo: titulo.value,
        artista: artista.value,
        album: album.value || null,
        imagen: imagen.value || null,
        spotifyUrl: spotifyUrl.value || null
      })
    })

    if (!respuesta.ok) {
      throw new Error('No se pudo guardar la canción')
    }

    titulo.value = ''
    artista.value = ''
    album.value = ''
    imagen.value = ''
    spotifyUrl.value = ''
    mensaje.value = 'Canción guardada'

    filtroCanciones.value = ''
    await cargarCanciones()
    await nextTick()

    paginaCanciones.value = totalPaginasCanciones.value
    return true
  } catch (error) {
    mensaje.value = error.message
    return false
  } finally {
    guardando.value = false
  }
}

async function eliminarCancion(id) {
  const confirmar = window.confirm(
      '¿Seguro que quieres eliminar esta canción de tu biblioteca?'
  )

  if (!confirmar) return

  mensaje.value = ''

  try {
    const respuesta = await fetch(`${API_BASE}/api/canciones/${id}`, {
      method: 'DELETE'
    })

    if (!respuesta.ok) {
      throw new Error('No se pudo eliminar la canción')
    }

    mensaje.value = 'Canción eliminada'
    await cargarCanciones()
  } catch (error) {
    mensaje.value = error.message
  }
}
function iniciarEdicion(cancion) {
  editandoId.value = cancion.id
  tituloEdicion.value = cancion.titulo
  artistaEdicion.value = cancion.artista
}

function cancelarEdicion() {
  editandoId.value = null
  tituloEdicion.value = ''
  artistaEdicion.value = ''
}

async function guardarEdicion(id) {
  mensaje.value = ''

  try {
    const respuesta = await fetch(`${API_BASE}/api/canciones/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        titulo: tituloEdicion.value,
        artista: artistaEdicion.value
      })
    })

    if (!respuesta.ok) {
      throw new Error('No se pudo actualizar la canción')
    }

    cancelarEdicion()
    mensaje.value = 'Canción actualizada'
    await cargarCanciones()
  } catch (error) {
    mensaje.value = error.message
  }
}

async function buscarSpotify() {
  const consulta = consultaSpotify.value.trim()
  if (!consulta) return

  buscandoSpotify.value = true
  mensaje.value = ''

  try {
    const respuesta = await fetch(
        `${API_BASE}/api/spotify/buscar?q=${encodeURIComponent(consulta)}`
    )

    if (!respuesta.ok) {
      throw new Error(`Error HTTP ${respuesta.status}`)
    }

    resultadosSpotify.value = await respuesta.json()
  } catch (error) {
    console.error('Error buscando en Spotify:', error)
    mensaje.value = `No se pudo buscar en Spotify: ${error.message}`
  } finally {
    buscandoSpotify.value = false
  }
}

async function guardarDesdeSpotify(cancion) {
  titulo.value = cancion.titulo
  artista.value = cancion.artista
  album.value = cancion.album
  imagen.value = cancion.imagen
  spotifyUrl.value = cancion.spotifyUrl

  const guardada = await agregarCancion()

  if (guardada) {
    resultadosSpotify.value = []
    consultaSpotify.value = ''
  }
}

async function cargarEntradas() {
  const respuesta = await fetch(`${API_BASE}/api/diario`)
  if (!respuesta.ok) throw new Error(`Error HTTP ${respuesta.status}`)
  entradas.value = await respuesta.json()
}

async function guardarEntrada() {
  if (guardandoEntrada.value) return
  mensaje.value = ''
  mensajeEntrada.value = ''
  if (notaDiario.value.length > limiteNotaNueva.value) {
    mensajeEntrada.value = 'Acorta la nota a ' + limiteNotaNueva.value + ' caracteres para guardar el momento.'
    return
  }

  guardandoEntrada.value = true
  try {
    const respuesta = await fetch(`${API_BASE}/api/diario`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        cancionId: Number(cancionSeleccionada.value),
        estadoAnimo: estadoAnimo.value,
        nota: guardarNotaConMomento(notaDiario.value, momentoNuevaEntrada.value),
        calificacion: calificacion.value
      })
    })

    if (!respuesta.ok) {
      throw new Error('No se pudo guardar la entrada')
    }

    mensaje.value = 'Entrada guardada en tu diario'
    mensajeEntrada.value = mensaje.value
    estadoAnimo.value = ''
    notaDiario.value = ''
    momentoBorrador.value = null
    calificacion.value = 5
    await cargarEntradas()
  } catch (error) {
    mensajeEntrada.value = error.message
  } finally {
    guardandoEntrada.value = false
  }
}

async function cargarLetras(cancion) {
  solicitudLetras?.abort()
  const solicitud = new AbortController()
  solicitudLetras = solicitud
  cargandoLetras.value = true
  errorLetras.value = ''
  letrasNormales.value = ''
  letrasSincronizadas.value = ''

  try {
    const parametros = new URLSearchParams({
      titulo: cancion.titulo,
      artista: cancion.artista
    })

    if (cancion.album) {
      parametros.set('album', cancion.album)
    }

    const respuesta = await fetch(
        `${API_BASE}/api/letras?${parametros.toString()}`,
        { signal: solicitud.signal }
    )

    if (!respuesta.ok) {
      if (respuesta.status === 404) {
        throw new Error('No se encontraron letras para esta canción')
      }

      throw new Error(`Error al buscar letras: HTTP ${respuesta.status}`)
    }

    const datos = await respuesta.json()
    if (solicitud.signal.aborted) return
    letrasNormales.value = datos.plainLyrics || ''
    letrasSincronizadas.value = datos.syncedLyrics || ''

    if (!letrasNormales.value && !letrasSincronizadas.value) {
      errorLetras.value = 'Esta canción no tiene letras disponibles.'
    }
  } catch (error) {
    if (!solicitud.signal.aborted) {
      errorLetras.value = error.message || 'No se pudieron cargar las letras.'
    }
  } finally {
    if (solicitudLetras === solicitud) {
      solicitudLetras = null
      cargandoLetras.value = false
    }
  }
}


function spotifyEmbedUrl(url) {
  if (!url) return ''

  const coincidencia = url.match(
      /open\.spotify\.com\/track\/([A-Za-z0-9]+)/
  )

  return coincidencia
      ? `https://open.spotify.com/embed/track/${coincidencia[1]}`
      : ''
}

function spotifyTrackUri(url) {
  const coincidencia = url?.match(
      /open\.spotify\.com\/track\/([A-Za-z0-9]+)/
  )

  return coincidencia ? `spotify:track:${coincidencia[1]}` : ''
}

function obtenerSpotifyIframeApi() {
  if (!spotifyApiPromise) {
    spotifyApiPromise = new Promise((resolve, reject) => {
      window.onSpotifyIframeApiReady = (api) => resolve(api)

      const script = document.createElement('script')
      script.src = 'https://open.spotify.com/embed/iframe-api/v1'
      script.async = true
      script.onerror = () => {
        script.remove()
        spotifyApiPromise = null
        reject(new Error('No se pudo cargar el reproductor de Spotify'))
      }

      document.body.appendChild(script)
    })
  }

  return spotifyApiPromise
}

let momentoPendiente = null

async function abrirReproductorFlotante(cancion, mantenerVista = false, segundo = null) {
  const uri = spotifyTrackUri(cancion.spotifyUrl)
  if (!uri) {
    mensaje.value = 'Esta canción no tiene un enlace de Spotify válido'
    return
  }
  if (mantenerVista && cancionReproductor.value?.id === cancion.id && !errorReproductor.value) {
    if (segundo !== null) {
      if (spotifyEmbedController && duracionSegundos.value > 0) {
        spotifyEmbedController.seek(Math.min(segundo, Math.floor(duracionSegundos.value)))
        spotifyEmbedController.play()
      } else {
        momentoPendiente = { uri, segundo }
      }
    }
    return
  }

  momentoPendiente = segundo === null ? null : { uri, segundo }
  cancionReproductor.value = cancion
  pausaManualEscuchar = false
  if (!mantenerVista) vistaReproductor.value = 'portada'
  errorReproductor.value = ''
  posicionCancionSegundos.value = 0
  duracionSegundos.value = 0
  pausada.value = true
  void cargarLetras(cancion)

  if (spotifyEmbedController) {
    spotifyEmbedController.loadUri(uri)
    spotifyEmbedController.play()
    return
  }
  if (creandoReproductor) return
  creandoReproductor = true
  const sesion = sesionReproductor

  await nextTick()
  try {
    const api = await obtenerSpotifyIframeApi()
    if (sesion !== sesionReproductor || !spotifyEmbedContainer.value) return

    const uriInicial = spotifyTrackUri(cancionReproductor.value.spotifyUrl)
    const destino = document.createElement('div')
    spotifyEmbedContainer.value.replaceChildren(destino)

    api.createController(destino, { uri: uriInicial, width: '100%', height: 152 }, (controlador) => {
      if (sesion !== sesionReproductor) {
        controlador.destroy()
        return
      }

      creandoReproductor = false
      spotifyEmbedController = controlador
      controladorDisponible.value = true
      controlador.addListener('playback_update', (evento) => {
        const datos = evento.data
        if (spotifyEmbedController !== controlador || !datos) return
        if (datos.playingURI && datos.playingURI !== spotifyTrackUri(cancionReproductor.value?.spotifyUrl)) return
        const estadoAnterior = {
          posicion: posicionCancionSegundos.value,
          duracion: duracionSegundos.value,
          pausada: pausada.value
        }
        posicionCancionSegundos.value = Number(datos.position || 0) / 1000
        duracionSegundos.value = Number(datos.duration || 0) / 1000
        pausada.value = datos.isPaused !== false

        if (pausada.value && pausaManualEscuchar && !datos.isBuffering) {
          pausaManualEscuchar = false
          return
        }
        if (momentoPendiente && datos.playingURI === momentoPendiente.uri && duracionSegundos.value > 0 && !pausada.value) {
          const destino = Math.min(momentoPendiente.segundo, Math.floor(duracionSegundos.value))
          momentoPendiente = null
          controlador.seek(destino)
          return
        }

        avanzarAlTerminar(datos, estadoAnterior)
      })

      const uriActual = spotifyTrackUri(cancionReproductor.value.spotifyUrl)
      if (uriActual !== uriInicial) controlador.loadUri(uriActual)
      controlador.play()
    })
  } catch {
    if (sesion === sesionReproductor) {
      creandoReproductor = false
      errorReproductor.value = 'No se pudo cargar Spotify. Vuelve a seleccionar la canción.'
    }
  }
}

function cerrarReproductorFlotante() {
  sesionReproductor += 1
  momentoPendiente = null
  creandoReproductor = false
  solicitudLetras?.abort()
  const controlador = spotifyEmbedController
  spotifyEmbedController = null
  controladorDisponible.value = false
  mostrarSpotify.value = false
  cancionReproductor.value = null
  controlador?.destroy()
}

function iniciarMovimientoReproductor(evento) {
  if (evento.target.closest('button')) return

  const tarjeta = reproductorElemento.value
  if (!tarjeta) return

  const rectangulo = tarjeta.getBoundingClientRect()

  posicionReproductor.value = {
    x: rectangulo.left,
    y: rectangulo.top
  }

  desplazamientoReproductor = {
    x: evento.clientX - rectangulo.left,
    y: evento.clientY - rectangulo.top
  }

  evento.currentTarget.setPointerCapture(evento.pointerId)
}

function moverReproductor(evento) {
  if (!desplazamientoReproductor || !reproductorElemento.value) return

  const tarjeta = reproductorElemento.value
  const xMaximo = Math.max(0, window.innerWidth - tarjeta.offsetWidth)
  const yMaximo = Math.max(0, window.innerHeight - tarjeta.offsetHeight)

  posicionReproductor.value = {
    x: Math.min(
        Math.max(0, evento.clientX - desplazamientoReproductor.x),
        xMaximo
    ),
    y: Math.min(
        Math.max(0, evento.clientY - desplazamientoReproductor.y),
        yMaximo
    )
  }
}

function terminarMovimientoReproductor() {
  desplazamientoReproductor = null
}


function iniciarEdicionEntrada(entrada) {
  editandoEntradaId.value = entrada.id
  cancionEntradaEdicion.value = String(entrada.cancionId)
  estadoAnimoEdicion.value = entrada.estadoAnimo
  notaEdicion.value = leerNotaDiario(entrada.nota).texto
  calificacionEdicion.value = Number(entrada.calificacion || 5)
}

function cancelarEdicionEntrada() {
  editandoEntradaId.value = null
  cancionEntradaEdicion.value = ''
  estadoAnimoEdicion.value = ''
  notaEdicion.value = ''
  calificacionEdicion.value = 5
}

async function guardarEdicionEntrada(id) {
  mensaje.value = ''
  if (notaEdicion.value.length > limiteNotaEditada.value) {
    mensaje.value = 'La nota supera el límite de caracteres.'
    return
  }

  try {
    const respuesta = await fetch(`${API_BASE}/api/diario/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        cancionId: Number(cancionEntradaEdicion.value),
        estadoAnimo: estadoAnimoEdicion.value,
        nota: guardarNotaConMomento(notaEdicion.value, momentoEntradaEditada.value),
        calificacion: calificacionEdicion.value
      })
    })

    if (!respuesta.ok) {
      throw new Error('No se pudo actualizar la entrada')
    }

    cancelarEdicionEntrada()
    mensaje.value = 'Entrada actualizada'
    await cargarEntradas()
  } catch (error) {
    mensaje.value = error.message
  }
}

async function eliminarEntrada(id) {
  if (!window.confirm('¿Quieres eliminar esta entrada del diario?')) return

  mensaje.value = ''

  try {
    const respuesta = await fetch(`${API_BASE}/api/diario/${id}`, {
      method: 'DELETE'
    })

    if (!respuesta.ok) {
      throw new Error('No se pudo eliminar la entrada')
    }

    mensaje.value = 'Entrada eliminada'
    await cargarEntradas()
  } catch (error) {
    mensaje.value = error.message
  }
}

function descargarArchivo(nombre, contenido) {
  const archivo = new Blob(
      [JSON.stringify(contenido, null, 2)],
      { type: 'application/json' }
  )

  const url = URL.createObjectURL(archivo)
  const enlace = document.createElement('a')
  enlace.href = url
  enlace.download = nombre
  enlace.click()
  URL.revokeObjectURL(url)
}

function exportarDiario() {
  const respaldo = {
    formato: 'diario-musical',
    version: 1,
    exportadoEn: new Date().toISOString(),
    colecciones: colecciones.value,
    atlas: capitulosAtlas.value,
    canciones: canciones.value.map((cancion) => ({
      titulo: cancion.titulo,
      artista: cancion.artista,
      album: cancion.album || '',
      imagen: cancion.imagen || '',
      spotifyUrl: cancion.spotifyUrl || ''
    })),
    entradas: entradas.value.map((entrada) => ({
      cancionTitulo: entrada.titulo,
      cancionArtista: entrada.artista,
      fechaEscucha: entrada.fechaEscucha,
      estadoAnimo: entrada.estadoAnimo,
      nota: entrada.nota || '',
      calificacion: Number(entrada.calificacion)
    }))
  }

  const fecha = new Date().toISOString().slice(0, 10)
  descargarArchivo(`respaldo-diario-musical-${fecha}.json`, respaldo)
  mensaje.value = 'Respaldo descargado'
}

async function importarDiario(evento) {
  const archivo = evento.target.files?.[0]
  if (!archivo) return

  let entradasImportadas = 0

  try {
    const respaldo = JSON.parse(await archivo.text())

    if (
        respaldo.formato !== 'diario-musical' ||
        respaldo.version !== 1 ||
        !Array.isArray(respaldo.canciones) ||
        !Array.isArray(respaldo.entradas)
    ) {
      throw new Error('El archivo no tiene el formato de respaldo esperado')
    }

    const confirmar = window.confirm(
        `El respaldo contiene ${respaldo.entradas.length} entradas. ` +
        'Se agregarán al diario; no se borrarán las actuales. ' +
        'Si ya importaste este archivo, podrías crear duplicados. ¿Continuar?'
    )

    if (!confirmar) return

    mensaje.value = 'Importando respaldo...'

    const normalizar = (texto) =>
        String(texto || '').trim().toLocaleLowerCase()

    // Crear solamente canciones del respaldo que todavía no estén guardadas.
    for (const cancion of respaldo.canciones) {
      if (!cancion.titulo || !cancion.artista) {
        throw new Error('El respaldo contiene una canción sin título o artista')
      }

      const yaExiste = canciones.value.some(
          (actual) =>
              normalizar(actual.titulo) === normalizar(cancion.titulo) &&
              normalizar(actual.artista) === normalizar(cancion.artista)
      )

      if (!yaExiste) {
        const respuesta = await fetch(`${API_BASE}/api/canciones`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            titulo: cancion.titulo,
            artista: cancion.artista,
            album: cancion.album || null,
            imagen: cancion.imagen || null,
            spotifyUrl: cancion.spotifyUrl || null
          })
        })

        if (!respuesta.ok) {
          throw new Error(`No se pudo importar la canción "${cancion.titulo}"`)
        }
      }
    }

    await cargarCanciones()

    for (const entrada of respaldo.entradas) {
      const cancion = canciones.value.find(
          (actual) =>
              normalizar(actual.titulo) === normalizar(entrada.cancionTitulo) &&
              normalizar(actual.artista) === normalizar(entrada.cancionArtista)
      )

      if (!cancion) {
        throw new Error(
            `No se encontró la canción "${entrada.cancionTitulo}" para una entrada`
        )
      }

      const calificacionImportada = Number(entrada.calificacion)

      if (
          !entrada.estadoAnimo ||
          calificacionImportada < 1 ||
          calificacionImportada > 5 ||
          !Number.isInteger(calificacionImportada)
      ) {
        throw new Error('El respaldo contiene una entrada con datos inválidos')
      }

      const respuesta = await fetch(`${API_BASE}/api/diario`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          cancionId: Number(cancion.id),
          estadoAnimo: entrada.estadoAnimo,
          nota: entrada.nota || '',
          calificacion: calificacionImportada,
          fechaEscucha: entrada.fechaEscucha
        })
      })

      if (!respuesta.ok) {
        throw new Error('El servidor rechazó una entrada del respaldo')
      }

      entradasImportadas++
    }

    await cargarEntradas()
    fusionarColecciones(respaldo.colecciones)
    fusionarAtlas(respaldo.atlas)
    mensaje.value = `Respaldo importado: ${entradasImportadas} entradas agregadas`
  } catch (error) {
    mensaje.value = entradasImportadas > 0
        ? `Importación parcial: se agregaron ${entradasImportadas} entradas. ${error.message}`
        : `No se pudo importar el respaldo: ${error.message}`
  } finally {
    evento.target.value = ''
  }
}

onUnmounted(() => {
  window.removeEventListener('hashchange', actualizarVistaDiario)
  cerrarReproductorFlotante()
})

onMounted(async () => {
  window.addEventListener('hashchange', actualizarVistaDiario)
  obtenerSpotifyIframeApi().catch(() => {})
  try {
    await cargarCanciones()
    await cargarEntradas()
  } catch (error) {
    mensaje.value = `No se pudieron cargar los datos: ${error.message}`
  }
})
</script>

<template>
  <main
    :class="!vistaEscuchar && temaDiario !== 'clasico' ? ['diario-personalizado', 'tema-' + temaDiario] : null"
  >
    <div
      v-show="!vistaEscuchar && !vistaAtlas"
      class="contenido-diario"
    >
      <header class="cabecera-diario">
        <h1>Diario musical</h1>
        <label>Tema del diario
          <select v-model="temaDiario">
            <option value="clasico">Clásico</option>
            <option
              v-for="tema in temasVisuales"
              :key="tema.id"
              :value="tema.id"
            >{{ tema.nombre }}</option>
          </select>
        </label>
      </header>

      <nav
        class="barra-navegacion"
        aria-label="Navegación principal"
      >
        <a href="#estadisticas">Estadísticas</a>
        <a href="#calendario">Calendario</a>
        <a href="#atlas">Atlas</a>
        <a href="#respaldo">Respaldo</a>
        <a href="#spotify">Spotify</a>
        <a href="#biblioteca">Mis canciones</a>
        <a href="#nueva-entrada">Nueva entrada</a>
        <a href="#diario">Mi diario</a>
        <a href="#escuchar">Escuchar</a>
      </nav>

      <section id="estadisticas">
        <h2>Tu resumen</h2>

        <div class="estadisticas">
          <article class="tarjeta-estadistica">
            <span>Entradas</span>
            <strong>{{ resumen.total }}</strong>
          </article>

          <article class="tarjeta-estadistica">
            <span>Calificación promedio</span>
            <strong>{{ resumen.promedio }} / 5 ★</strong>
          </article>

          <article class="tarjeta-estadistica">
            <span>Ánimo más frecuente</span>
            <strong>{{ resumen.animoFrecuente }}</strong>
          </article>

          <article class="tarjeta-estadistica">
            <span>Artista más anotado</span>
            <strong>{{ resumen.artistaFrecuente }}</strong>
          </article>
        </div>
      </section>

      <section
        v-if="recuerdo"
        class="tarjeta-recuerdo"
      >
        <h2>Una entrada de hace tiempo</h2>
        <p><strong>{{ recuerdo.titulo }}</strong> · {{ recuerdo.artista }} · {{ recuerdo.fechaEscucha.slice(0, 10) }}</p>
        <p
          v-if="leerNotaDiario(recuerdo.nota).texto"
          class="nota-recuerdo"
        >{{ leerNotaDiario(recuerdo.nota).texto }}</p>
        <div class="acciones-recuerdo">
          <a
            href="#calendario"
            @click="abrirRecuerdo(recuerdo)"
          >Ver entrada en el calendario</a>
          <button
            v-if="recuerdos.length > 1"
            type="button"
            @click="saltoRecuerdo++"
          >Otro recuerdo</button>
        </div>
      </section>

      <section id="calendario">
        <h2>Calendario musical</h2>

        <div class="calendario-cabecera">
          <button
            type="button"
            @click="cambiarMesCalendario(-1)"
          >
          Mes anterior
          </button>

          <h3>{{ tituloMesCalendario }}</h3>

          <button
            type="button"
            @click="cambiarMesCalendario(1)"
          >
          Mes siguiente
          </button>

          <button
            type="button"
            @click="irAHoyCalendario"
          >
          Hoy
          </button>

        </div>

        <div class="calendario-grid">
          <span
            v-for="diaSemana in diasSemanaCalendario"
            :key="diaSemana"
            class="calendario-dia-semana"
          >
            {{ diaSemana }}
          </span>

          <button
            v-for="(fecha, indice) in diasCalendario"
            :key="fecha ? fecha.clave : 'vacio-' + indice"
            type="button"
            class="dia-calendario"
            :class="{
        'dia-con-entradas': fecha && fecha.cantidad > 0,
        seleccionado:
          fecha && fecha.clave === fechaSeleccionadaCalendario
      }"
            :disabled="!fecha"
            @click="seleccionarDiaCalendario(fecha)"
          >
            <span>{{ fecha ? fecha.dia : '' }}</span>
            <small v-if="fecha && fecha.cantidad">
              {{ fecha.cantidad }} ♪
            </small>

            <span
              v-if="fecha && fecha.animos.length"
              class="marcadores-animo"
            >
              <span
                v-for="animo in fecha.animos"
                :key="animo"
                class="punto-animo"
                :class="claseAnimoCalendario(animo)"
                :title="animo"
              ></span>
            </span>

          </button>
        </div>

        <div class="leyenda-animos">
          <span><i class="punto-animo animo-feliz"></i> Feliz</span>
          <span><i class="punto-animo animo-tranquilo"></i> Tranquilo</span>
          <span><i class="punto-animo animo-motivado"></i> Motivado</span>
          <span><i class="punto-animo animo-melancolico"></i> Melancólico</span>
          <span><i class="punto-animo animo-energico"></i> Enérgico</span>
          <span><i class="punto-animo animo-reflexivo"></i> Reflexivo</span>
        </div>


        <div
          v-if="fechaSeleccionadaCalendario"
          class="detalle-dia-calendario"
        >
          <h3>Entradas del {{ fechaSeleccionadaTexto }}</h3>

          <p v-if="entradasDelDiaSeleccionado.length === 0">
          No hay entradas para este día.
          </p>

          <ul v-else>
            <li
              v-for="entrada in entradasDelDiaSeleccionado"
              :key="entrada.id"
            >
              <strong>{{ entrada.titulo }}</strong> — {{ entrada.artista }}
              <span> · {{ entrada.estadoAnimo }}</span>
              <span class="calificacion-mostrada">
                {{ '★'.repeat(Number(entrada.calificacion || 0)) }}
              </span>
              <p v-if="leerNotaDiario(entrada.nota).texto">{{ leerNotaDiario(entrada.nota).texto }}</p>
              <template v-if="leerNotaDiario(entrada.nota).segundo !== null">
                <button
                  v-if="cancionesEscuchar.some(({ id }) => String(id) === String(entrada.cancionId))"
                  type="button"
                  @click="reproducirMomento(entrada)"
                >
                Escuchar desde {{ tiempoCancion(leerNotaDiario(entrada.nota).segundo) }}
                </button>
                <span v-else>Momento · {{ tiempoCancion(leerNotaDiario(entrada.nota).segundo) }}</span>
              </template>
            </li>
          </ul>

          <button
            v-if="entradasDelDiaSeleccionado.length"
            type="button"
            @click="verFechaSeleccionadaEnDiario"
          >
          Ver estas entradas en Mi diario
          </button>
        </div>
      </section>

      <section id="respaldo">
        <h2>Respaldo del diario</h2>

        <button
          type="button"
          @click="exportarDiario"
        >
        Exportar respaldo JSON
        </button>

        <label>
        Importar respaldo JSON
          <input
            type="file"
            accept=".json,application/json"
            @change="importarDiario"
          />
        </label>
      </section>

      <section id="spotify">
        <h2>Buscar en Spotify</h2>

        <form @submit.prevent="buscarSpotify">
          <input
            v-model="consultaSpotify"
            placeholder="Canción o artista"
            required
          />
          <button
            type="submit"
            :disabled="buscandoSpotify"
          >
            {{ buscandoSpotify ? 'Buscando...' : 'Buscar' }}
          </button>
        </form>

        <ul>
          <li
            v-for="resultado in resultadosSpotify"
            :key="resultado.id"
          >
            <img
              v-if="resultado.imagen"
              :src="resultado.imagen"
              :alt="`Portada de ${resultado.album || resultado.titulo}`"
              width="60"
            />
            <strong>{{ resultado.titulo }}</strong> — {{ resultado.artista }}
            <span v-if="resultado.album"> · {{ resultado.album }}</span>
            <a
              v-if="resultado.spotifyUrl"
              :href="resultado.spotifyUrl"
              target="_blank"
              rel="noopener noreferrer"
            >
            Abrir en Spotify
            </a>
            <button
              type="button"
              @click="guardarDesdeSpotify(resultado)"
            >
            Guardar en mi biblioteca
            </button>
          </li>
        </ul>
      </section>

      <section>
        <h2>Agregar canción manualmente</h2>

        <form @submit.prevent="agregarCancion">
          <label>
          Canción
            <input
              v-model="titulo"
              required
              placeholder="Título"
            />
          </label>

          <label>
          Artista
            <input
              v-model="artista"
              required
              placeholder="Artista"
            />
          </label>

          <button
            type="submit"
            :disabled="guardando"
          >
            {{ guardando ? 'Guardando...' : 'Agregar canción' }}
          </button>
        </form>
      </section>

      <p
        v-if="mensaje"
        class="mensaje-diario"
      >{{ mensaje }}</p>

      <section id="biblioteca">
        <h2>Mis canciones</h2>

        <input
          v-model="filtroCanciones"
          class="busqueda-canciones"
          placeholder="Buscar en mi biblioteca"
        />

        <ul>
          <li
            v-for="cancion in cancionesPaginadas"
            :key="cancion.id"
          >
            <template v-if="editandoId === cancion.id">
              <input
                v-model="tituloEdicion"
                aria-label="Título"
              />
              <input
                v-model="artistaEdicion"
                aria-label="Artista"
              />
              <button
                type="button"
                @click="guardarEdicion(cancion.id)"
              >
              Guardar
              </button>
              <button
                type="button"
                @click="cancelarEdicion"
              >
              Cancelar
              </button>
            </template>

            <template v-else>
              <div class="cancion-fila">
                <div class="cancion-portada">
                  <img
                    v-if="cancion.imagen"
                    :src="cancion.imagen"
                    :alt="`Portada de ${cancion.album || cancion.titulo}`"
                  />
                </div>

                <div class="cancion-detalle">
                  <div class="cancion-texto">
                    <strong>{{ cancion.titulo }}</strong>
                    <span> — {{ cancion.artista }}</span>
                    <span v-if="cancion.album"> · {{ cancion.album }}</span>
                  </div>

                  <a
                    v-if="cancion.spotifyUrl"
                    :href="cancion.spotifyUrl"
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                  Abrir en Spotify
                  </a>
                </div>

                <div class="cancion-acciones">
                  <button
                    type="button"
                    @click="iniciarEdicion(cancion)"
                  >
                  Editar
                  </button>

                  <button
                    type="button"
                    @click="eliminarCancion(cancion.id)"
                  >
                  Eliminar
                  </button>

                  <button
                    v-if="spotifyEmbedUrl(cancion.spotifyUrl)"
                    type="button"
                    @click="abrirReproductorFlotante(cancion)"
                  >
                  Abrir reproductor flotante
                  </button>
                </div>
              </div>
            </template>
          </li>
        </ul>

        <div class="paginacion">
          <button
            type="button"
            :disabled="paginaCanciones <= 1"
            @click="paginaCanciones--"
          >
          Anterior
          </button>

          <span>
    Página {{ paginaCanciones }} de {{ totalPaginasCanciones }}
          </span>

          <button
            type="button"
            :disabled="paginaCanciones >= totalPaginasCanciones"
            @click="paginaCanciones++"
          >
          Siguiente
          </button>
        </div>

      </section>

      <section id="nueva-entrada">
        <h2>Nueva entrada del diario</h2>

        <form
          @submit.prevent="guardarEntrada"
          class="formulario-entrada"
        >
          <label>
          Canción
            <select
              v-model="cancionSeleccionada"
              required
            >
              <option
                disabled
                value=""
              >Elige una canción</option>
              <option
                v-for="cancion in canciones"
                :key="cancion.id"
                :value="cancion.id"
              >
                {{ cancion.titulo }} — {{ cancion.artista }}
              </option>
            </select>
          </label>

          <label>
          ¿Cómo te sientes?
            <select
              v-model="estadoAnimo"
              required
            >
              <option
                disabled
                value=""
              >Elige un estado de ánimo</option>
              <option>Feliz</option>
              <option>Tranquilo</option>
              <option>Motivado</option>
              <option>Melancólico</option>
              <option>Enérgico</option>
              <option>Reflexivo</option>
            </select>
          </label>

          <label>
          Nota
            <textarea
              ref="notaNuevaElemento"
              v-model="notaDiario"
              :maxlength="limiteNotaNueva"
              placeholder="¿Qué te hizo sentir esta canción?"
            ></textarea>
          </label>

          <label>Calificación</label>
          <div aria-label="Calificación de una a cinco estrellas">
            <button
              v-for="estrella in 5"
              :key="estrella"
              type="button"
              class="estrella"
              :class="{ activa: estrella <= calificacion }"
              :aria-label="`${estrella} estrellas`"
              :aria-pressed="estrella === calificacion"
              @click="calificacion = estrella"
            >
              {{ estrella <= calificacion ? '★' : '☆' }}
            </button>
          </div>

          <div
            v-if="momentoNuevaEntrada !== null"
            class="aviso-momento"
          >
            <span>Momento guardado al enviar · {{ tiempoCancion(momentoNuevaEntrada) }}</span>
            <button
              type="button"
              @click="momentoBorrador = null"
            >Quitar minuto</button>
          </div>
          <p
            v-if="mensajeEntrada"
            class="aviso-momento"
            role="status"
          >{{ mensajeEntrada }}</p>
          <button
            type="submit"
            :disabled="guardandoEntrada"
          >{{ guardandoEntrada ? 'Guardando…' : 'Guardar entrada' }}</button>
        </form>
      </section>

      <section id="diario">
        <h2>Mi diario</h2>

        <div class="filtros">
          <input
            v-model="textoFiltro"
            placeholder="Buscar canción, artista o nota"
          />

          <select v-model="filtroAnimo">
            <option value="">Todos los estados de ánimo</option>
            <option>Feliz</option>
            <option>Tranquilo</option>
            <option>Motivado</option>
            <option>Melancólico</option>
            <option>Enérgico</option>
            <option>Reflexivo</option>
          </select>

          <label>
          Desde
            <input
              v-model="fechaDesde"
              type="date"
            />
          </label>

          <label>
          Hasta
            <input
              v-model="fechaHasta"
              type="date"
            />
          </label>

          <button
            type="button"
            @click="textoFiltro = ''; filtroAnimo = ''; fechaDesde = ''; fechaHasta = ''"
          >
          Limpiar filtros
          </button>
        </div>

        <ul>
          <li
            v-for="entrada in entradasPaginadas"
            :key="entrada.id"
          >
            <template v-if="editandoEntradaId === entrada.id">
              <select
                v-model="cancionEntradaEdicion"
                required
              >
                <option
                  v-for="cancion in canciones"
                  :key="cancion.id"
                  :value="String(cancion.id)"
                >
                  {{ cancion.titulo }} — {{ cancion.artista }}
                </option>
              </select>

              <select
                v-model="estadoAnimoEdicion"
                required
              >
                <option>Feliz</option>
                <option>Tranquilo</option>
                <option>Motivado</option>
                <option>Melancólico</option>
                <option>Enérgico</option>
                <option>Reflexivo</option>
              </select>

              <textarea
                v-model="notaEdicion"
                :maxlength="limiteNotaEditada"
              ></textarea>

              <div>
                <button
                  v-for="estrella in 5"
                  :key="estrella"
                  type="button"
                  class="estrella"
                  :class="{ activa: estrella <= calificacionEdicion }"
                  @click="calificacionEdicion = estrella"
                >
                  {{ estrella <= calificacionEdicion ? '★' : '☆' }}
                </button>
              </div>

              <button
                type="button"
                @click="guardarEdicionEntrada(entrada.id)"
              >
              Guardar cambios
              </button>
              <button
                type="button"
                @click="cancelarEdicionEntrada"
              >
              Cancelar
              </button>
            </template>

            <template v-else>
              <strong>{{ entrada.titulo }}</strong> — {{ entrada.artista }}
              <span> · {{ entrada.estadoAnimo }} · {{ entrada.fechaEscucha }}</span>
              <span class="calificacion-mostrada">
                {{ '★'.repeat(entrada.calificacion) }}
              </span>
              <p v-if="leerNotaDiario(entrada.nota).texto">{{ leerNotaDiario(entrada.nota).texto }}</p>
              <template v-if="leerNotaDiario(entrada.nota).segundo !== null">
                <button
                  v-if="cancionesEscuchar.some(({ id }) => String(id) === String(entrada.cancionId))"
                  type="button"
                  @click="reproducirMomento(entrada)"
                >
                Escuchar desde {{ tiempoCancion(leerNotaDiario(entrada.nota).segundo) }}
                </button>
                <span v-else>Momento · {{ tiempoCancion(leerNotaDiario(entrada.nota).segundo) }}</span>
              </template>

              <button
                type="button"
                @click="iniciarEdicionEntrada(entrada)"
              >
              Editar entrada
              </button>
              <button
                type="button"
                @click="eliminarEntrada(entrada.id)"
              >
              Eliminar entrada
              </button>
            </template>
          </li>
        </ul>

        <div class="paginacion">
          <button
            type="button"
            :disabled="paginaEntradas <= 1"
            @click="paginaEntradas--"
          >
          Anterior
          </button>

          <span>
    Página {{ paginaEntradas }} de {{ totalPaginasEntradas }}
          </span>

          <button
            type="button"
            :disabled="paginaEntradas >= totalPaginasEntradas"
            @click="paginaEntradas++"
          >
          Siguiente
          </button>
        </div>

        <p v-if="entradasFiltradas.length === 0">
        No hay entradas que coincidan con esos filtros.
        </p>
      </section>

    </div>

    <section
      v-show="vistaAtlas"
      id="atlas"
      class="atlas"
      :class="{ 'atlas-con-reproductor': cancionReproductor }"
    >
      <header class="atlas-cabecera">
        <div>
          <a href="#">← Volver al diario</a>
          <h1>Atlas musical</h1>
        </div>
        <button
          type="button"
          v-if="capituloAtlas"
          @click="seleccionarCapituloAtlas('')"
        >Nuevo capítulo</button>
      </header>

      <div class="atlas-distribucion">
        <nav
          v-if="capitulosAtlas.length"
          class="atlas-capitulos"
          aria-label="Capítulos del Atlas"
        >
          <button
            v-for="capitulo in capitulosAtlasOrdenados"
            :key="capitulo.id"
            type="button"
            :aria-current="capitulo.id === capituloAtlasId ? 'true' : undefined"
            @click="seleccionarCapituloAtlas(capitulo.id)"
          >
            <strong>{{ capitulo.titulo }}</strong>
            <small v-if="capitulo.desde">{{ capitulo.desde }}<span v-if="capitulo.hasta"> · {{ capitulo.hasta }}</span></small>
            <small v-else>{{ capitulo.momentos.length }} {{ capitulo.momentos.length === 1 ? 'recuerdo' : 'recuerdos' }}</small>
          </button>
        </nav>

        <div class="atlas-detalle">
          <form
            v-if="!capituloAtlas || editandoCapituloAtlas"
            class="atlas-formulario"
            @submit.prevent="guardarCapituloAtlas"
          >
            <h3>{{ editandoCapituloAtlas ? 'Editar capítulo' : 'Nuevo capítulo' }}</h3>
            <label>Nombre del capítulo
              <input
                v-model="borradorCapituloAtlas.titulo"
                required
                maxlength="100"
                placeholder="Ej. Mi primer año de universidad"
              >
            </label>
            <div class="atlas-fechas">
              <label>Desde <input v-model="borradorCapituloAtlas.desde" type="date"></label>
              <label>Hasta <input v-model="borradorCapituloAtlas.hasta" type="date" :min="borradorCapituloAtlas.desde || undefined"></label>
            </div>
            <label>¿Qué significa esta etapa para ti hoy?
              <textarea
                v-model="borradorCapituloAtlas.reflexion"
                rows="3"
                maxlength="4000"
              ></textarea>
            </label>
            <div class="atlas-acciones">
              <button type="submit">Guardar capítulo</button>
              <button
                v-if="editandoCapituloAtlas"
                type="button"
                @click="cancelarCapituloAtlas"
              >Cancelar</button>
            </div>
          </form>

          <template v-else>
            <header class="atlas-capitulo">
              <p
                v-if="capituloAtlas.desde || capituloAtlas.hasta"
                class="atlas-fecha"
              >
                <span v-if="capituloAtlas.desde">{{ capituloAtlas.desde }}</span>
                <span v-if="capituloAtlas.hasta"> · Hasta {{ capituloAtlas.hasta }}</span>
              </p>
              <h3>{{ capituloAtlas.titulo }}</h3>
              <p
                v-if="capituloAtlas.reflexion"
                class="atlas-texto"
              >{{ capituloAtlas.reflexion }}</p>
              <div class="atlas-acciones">
                <button
                  type="button"
                  @click="abrirEditorMomentoAtlas()"
                >Añadir recuerdo</button>
                <button
                  type="button"
                  @click="abrirEditorCapituloAtlas"
                >Editar capítulo</button>
                <button
                  type="button"
                  @click="eliminarCapituloAtlas"
                >Eliminar capítulo</button>
              </div>
            </header>

            <form
              v-if="mostrarEditorMomentoAtlas"
              ref="editorMomentoAtlas"
              class="atlas-formulario"
              @submit.prevent="guardarMomentoAtlas"
            >
              <h4>{{ editandoMomentoAtlasId ? 'Editar recuerdo' : 'Añadir recuerdo' }}</h4>
              <template v-if="!editandoMomentoAtlasId">
                <label>Qué quieres guardar
                  <select
                    v-model="borradorMomentoAtlas.tipo"
                    @change="borradorMomentoAtlas.origen = ''"
                  >
                    <option value="momento">Un momento de mi vida</option>
                    <option value="cancion">Una canción guardada</option>
                    <option value="entrada">Una entrada del diario</option>
                  </select>
                </label>
                <label v-if="borradorMomentoAtlas.tipo === 'cancion'">Canción
                  <select
                    v-model="borradorMomentoAtlas.origen"
                    required
                  >
                    <option
                      disabled
                      value=""
                    >Elige una canción</option>
                    <option
                      v-for="cancion in canciones"
                      :key="cancion.id"
                      :value="String(cancion.id)"
                    >
                      {{ cancion.titulo }} · {{ cancion.artista }}
                    </option>
                  </select>
                </label>
                <label v-if="borradorMomentoAtlas.tipo === 'entrada'">Entrada
                  <select
                    v-model="borradorMomentoAtlas.origen"
                    required
                  >
                    <option
                      disabled
                      value=""
                    >Elige una entrada</option>
                    <option
                      v-for="entrada in entradas"
                      :key="entrada.id"
                      :value="String(entrada.id)"
                    >
                      {{ entrada.fechaEscucha }} · {{ entrada.titulo }}
                    </option>
                  </select>
                </label>
              </template>
              <label>Título
                <input
                  v-model="borradorMomentoAtlas.titulo"
                  maxlength="180"
                  :required="borradorMomentoAtlas.tipo === 'momento'"
                  :placeholder="borradorMomentoAtlas.tipo === 'momento' ? '¿Qué quieres recordar?' : 'Si lo dejas vacío, se usará el título guardado'"
                >
              </label>
              <label>Fecha <input v-model="borradorMomentoAtlas.fecha" type="date"></label>
              <label>Qué pasó o qué escribiste
                <textarea
                  v-model="borradorMomentoAtlas.nota"
                  maxlength="4000"
                  rows="3"
                  :placeholder="borradorMomentoAtlas.tipo === 'entrada' && !editandoMomentoAtlasId ? 'Si lo dejas vacío, se copiará la nota de la entrada' : ''"
                ></textarea>
              </label>
              <label>Qué significa para ti hoy
                <textarea
                  v-model="borradorMomentoAtlas.reflexion"
                  maxlength="4000"
                  rows="3"
                ></textarea>
              </label>
              <div class="atlas-acciones">
                <button type="submit">Guardar recuerdo</button>
                <button
                  type="button"
                  @click="cancelarMomentoAtlas"
                >Cancelar</button>
              </div>
            </form>

            <p v-if="!momentosAtlasOrdenados.length && !mostrarEditorMomentoAtlas">Este capítulo aún no tiene recuerdos.</p>
            <nav
              v-if="totalPaginasAtlas > 1"
              class="atlas-paginacion"
              aria-label="Páginas de recuerdos del capítulo"
            >
              <button
                type="button"
                :disabled="paginaAtlas <= 1"
                @click="paginaAtlas--"
              >Anterior</button>
              <span aria-live="polite">Página {{ paginaAtlas }} de {{ totalPaginasAtlas }} · {{ momentosAtlasOrdenados.length }} recuerdos</span>
              <button
                type="button"
                :disabled="paginaAtlas >= totalPaginasAtlas"
                @click="paginaAtlas++"
              >Siguiente</button>
            </nav>
            <ol
              v-if="recuerdosAtlasPaginados.length"
              class="atlas-linea"
            >
              <li
                v-for="momento in recuerdosAtlasPaginados"
                :key="momento.id"
                class="atlas-recuerdo"
              >
                <time
                  v-if="momento.fecha"
                  :datetime="momento.fecha"
                >{{ momento.fecha }}</time>
                <h4>{{ momento.titulo }}</h4>
                <p
                  v-if="momento.artista"
                  class="atlas-artista"
                >{{ momento.artista }}</p>
                <p
                  v-if="momento.nota"
                  class="atlas-texto"
                >{{ momento.nota }}</p>
                <blockquote
                  v-if="momento.reflexion"
                  class="atlas-reflexion"
                >
                  <strong>Lo que significa hoy</strong>
                  <p class="atlas-texto">{{ momento.reflexion }}</p>
                </blockquote>
                <div class="atlas-acciones">
                  <button
                    v-if="cancionesAtlasPorUri.has(momento.uri)"
                    type="button"
                    @click="escucharMomentoAtlas(momento)"
                  >
                    {{ momento.segundo === null ? 'Escuchar' : 'Escuchar desde ' + tiempoCancion(momento.segundo) }}
                  </button>
                  <span v-else-if="momento.segundo !== null">Momento · {{ tiempoCancion(momento.segundo) }}</span>
                  <button
                    type="button"
                    @click="abrirEditorMomentoAtlas(momento)"
                  >Editar recuerdo</button>
                  <button
                    type="button"
                    @click="eliminarMomentoAtlas(momento)"
                  >Quitar del Atlas</button>
                </div>
              </li>
            </ol>
          </template>

          <p
            v-if="mensajeAtlas"
            role="status"
          >{{ mensajeAtlas }}</p>
          <p
            v-if="avisoAlmacenamientoAtlas"
            role="status"
          >{{ avisoAlmacenamientoAtlas }}</p>
        </div>
      </div>
    </section>

    <div
      :class="vistaEscuchar ? ['escuchar', 'tema-' + temaEscuchar, { concentracion }] : 'marco-flotante'"
    >
      <header
        v-if="vistaEscuchar"
        class="escuchar-cabecera"
      >
        <div>
          <a href="#">← Volver al diario</a>
          <h1>Escuchar</h1>
        </div>
        <div class="opciones-escuchar">
          <button
            v-if="!concentracion"
            type="button"
            class="boton-cristal boton-aleatorio"
            :aria-pressed="aleatorioEscuchar"
            :disabled="!aleatorioEscuchar && colaEscuchar.length < 2"
            @click="alternarAleatorioEscuchar"
          >
            Aleatorio
          </button>
          <button
            v-if="cancionReproductor"
            type="button"
            class="boton-cristal"
            :aria-pressed="concentracion"
            @click="alternarConcentracion"
          >
            {{ concentracion ? 'Salir de concentración' : 'Concentración' }}
          </button>
          <button
            v-if="cancionReproductor && !concentracion"
            type="button"
            class="boton-cristal"
            aria-controls="biblioteca-escuchar"
            :aria-expanded="mostrarBiblioteca"
            @click="mostrarBiblioteca = !mostrarBiblioteca"
          >Biblioteca</button>
          <details
            v-if="!concentracion"
            class="ajustes-escuchar"
          >
            <summary>Apariencia</summary>
            <div class="ajustes-panel">
              <label>Diseño
                <select v-model="disenoEscuchar">
                  <option value="escenario">Escenario</option>
                  <option value="portadas">Portadas</option>
                  <option value="letra">Letra</option>
                </select>
              </label>
              <label>Tema
                <select v-model="temaEscuchar">
                  <option
                    v-for="tema in temasVisuales"
                    :key="tema.id"
                    :value="tema.id"
                  >{{ tema.nombre }}</option>
                </select>
              </label>
              <label>
                <input
                  v-model="fondoPortada"
                  type="checkbox"
                  true-value="si"
                  false-value="no"
                >
                Fondo con portada
              </label>
            </div>
          </details>
        </div>
      </header>

      <div
        v-if="vistaEscuchar"
        v-show="!concentracion && (mostrarBiblioteca || !cancionReproductor)"
        id="biblioteca-escuchar"
        class="escuchar-biblioteca"
      >
        <h2>Mi biblioteca</h2>
        <div class="colecciones-escuchar">
          <label>Colección
            <select
              v-model="coleccionActivaNombre"
              @change="editarColeccion = false"
            >
              <option value="">Todas las canciones</option>
              <option
                v-for="coleccion in colecciones"
                :key="coleccion.nombre"
                :value="coleccion.nombre"
              >{{ coleccion.nombre }}</option>
            </select>
          </label>
          <form @submit.prevent="crearColeccion">
            <input
              v-model="nombreColeccion"
              maxlength="50"
              required
              placeholder="Nombre de la colección"
              aria-label="Nombre de la colección"
            >
            <button
              type="submit"
              class="boton-cristal"
            >Crear colección</button>
          </form>
          <div
            v-if="coleccionActiva"
            class="acciones-coleccion"
          >
            <button
              type="button"
              class="boton-cristal"
              :aria-pressed="editarColeccion"
              @click="editarColeccion = !editarColeccion"
            >
              {{ editarColeccion ? 'Terminar edición' : 'Editar canciones' }}
            </button>
            <button
              type="button"
              class="boton-cristal"
              @click="eliminarColeccion"
            >Eliminar colección</button>
          </div>
          <p
            v-if="mensajeColecciones"
            role="status"
          >{{ mensajeColecciones }}</p>
        </div>
        <div class="filtros-escuchar">
          <input
            v-model="filtroEscuchar"
            type="search"
            placeholder="Título, artista o álbum"
            aria-label="Buscar en mi biblioteca de reproducción"
          >
          <label>Ordenar por
            <select v-model="ordenEscuchar">
              <option value="original">Orden original</option>
              <option value="titulo">Título (A–Z)</option>
              <option value="artista">Artista (A–Z)</option>
              <option value="recientes">Agregadas recientemente</option>
              <option value="antiguas">Agregadas primero</option>
            </select>
          </label>
        </div>
        <p v-if="!cancionesEscuchar.length">Agrega una canción de Spotify en el diario para escucharla aquí.</p>
        <p v-else-if="coleccionActiva && !editarColeccion && !colaEscuchar.length">La colección está vacía. Usa Editar canciones para agregar las que quieras.</p>
        <p v-else-if="!cancionesEscucharFiltradas.length">No hay canciones que coincidan.</p>
        <template v-else>
          <nav
            class="paginacion-escuchar"
            aria-label="Páginas de la biblioteca de Escuchar"
          >
            <span aria-live="polite">
              {{ inicioPaginaEscuchar + 1 }}–{{ inicioPaginaEscuchar + cancionesEscucharPaginadas.length }}
              de {{ cancionesEscucharFiltradas.length }} canciones
            </span>
            <div v-if="totalPaginasEscuchar > 1">
              <button
                type="button"
                class="boton-cristal"
                :disabled="paginaEscuchar === 1"
                @click="paginaEscuchar--"
              >Anterior</button>
              <span>Página {{ paginaEscuchar }} de {{ totalPaginasEscuchar }}</span>
              <button
                type="button"
                class="boton-cristal"
                :disabled="paginaEscuchar === totalPaginasEscuchar"
                @click="paginaEscuchar++"
              >Siguiente</button>
            </div>
          </nav>
          <ul class="cuadricula-escuchar">
            <li
              v-for="cancion in cancionesEscucharPaginadas"
              :key="cancion.id"
            >
              <button
                type="button"
                :aria-current="cancion.id === cancionReproductor?.id ? 'true' : undefined"
                :title="[cancion.titulo, cancion.artista].filter(Boolean).join(' · ')"
                @click="seleccionarCancionEscuchar(cancion)"
              >
                <img
                  v-if="cancion.imagen"
                  :src="cancion.imagen"
                  alt=""
                  loading="lazy"
                >
                <span
                  v-else
                  class="escuchar-miniatura"
                  aria-hidden="true"
                >♪</span>
                <span class="datos-cancion-escuchar"><strong>{{ cancion.titulo }}</strong><small>{{ cancion.artista }}</small></span>
              </button>
              <label
                v-if="coleccionActiva && editarColeccion"
                class="pertenece-coleccion"
              >
                <input
                  type="checkbox"
                  :checked="coleccionActiva.uris.includes(spotifyTrackUri(cancion.spotifyUrl))"
                  @change="alternarCancionColeccion(cancion)"
                >
              En la colección
              </label>
            </li>
          </ul>
        </template>
      </div>

      <div
        v-if="vistaEscuchar && !cancionReproductor"
        class="escuchar-vacio"
      >
        <span aria-hidden="true">♫</span>
        <p>Elige una canción de tu biblioteca.</p>
      </div>

      <aside
        v-if="cancionReproductor"
        ref="reproductorElemento"
        :style="vistaEscuchar ? null : estiloReproductor"
        :class="vistaEscuchar ? ['escuchar-reproductor', 'diseno-' + disenoVisibleEscuchar] : 'reproductor-flotante'"
        aria-label="Reproductor de Spotify"
      >
        <img
          v-if="vistaEscuchar && fondoPortada === 'si' && cancionReproductor.imagen"
          class="escuchar-ambiente"
          :src="cancionReproductor.imagen"
          alt=""
          aria-hidden="true"
        >
        <div
          v-if="!vistaEscuchar"
          class="reproductor-flotante-cabecera"
          @pointerdown="iniciarMovimientoReproductor"
          @pointermove="moverReproductor"
          @pointerup="terminarMovimientoReproductor"
          @pointercancel="terminarMovimientoReproductor"
        >
          <div>
            <strong>{{ cancionReproductor.titulo }}</strong>
            <span>{{ cancionReproductor.artista }}</span>
          </div>

          <button
            type="button"
            aria-label="Cerrar reproductor"
            @click="cerrarReproductorFlotante"
          >
          Cerrar
          </button>
        </div>

        <div
          v-if="vistaEscuchar"
          class="escuchar-cancion"
        >
          <h2>{{ cancionReproductor.titulo }}</h2>
          <p>{{ cancionReproductor.artista }}<span v-if="cancionReproductor.album"> · {{ cancionReproductor.album }}</span></p>
        </div>

        <div
          v-if="!vistaEscuchar"
          class="controles-vista-reproductor"
        >
          <button
            type="button"
            :class="{ seleccionada: vistaReproductor === 'portada' }"
            :aria-pressed="vistaReproductor === 'portada'"
            @click="vistaReproductor = 'portada'"
          >
          Portada
          </button>

          <button
            type="button"
            :class="{ seleccionada: vistaReproductor === 'letra' }"
            :aria-pressed="vistaReproductor === 'letra'"
            @click="vistaReproductor = 'letra'"
          >
          Letra
          </button>
        </div>

        <div
          v-if="vistaEscuchar && disenoVisibleEscuchar !== 'letra'"
          class="escuchar-portadas"
        >
          <template
            v-for="{ paso, cancion } in portadasVecinas"
            :key="paso"
          >
            <button
              v-if="cancion"
              type="button"
              class="escuchar-portada-vecina"
              :class="paso < 0 ? 'portada-anterior' : 'portada-siguiente'"
              :aria-label="'Seleccionar ' + cancion.titulo"
              @click="seleccionarCancionEscuchar(cancion)"
            >
              <img
                v-if="cancion.imagen"
                :src="cancion.imagen"
                alt=""
              >
              <span
                v-else
                aria-hidden="true"
              >♪</span>
              <small>{{ cancion.titulo }}</small>
            </button>
          </template>
          <div class="escuchar-portada">
            <img
              v-if="cancionReproductor.imagen"
              :src="cancionReproductor.imagen"
              alt=""
            >
            <span
              v-else
              aria-hidden="true"
            >♫</span>
          </div>
        </div>

        <p
          v-if="errorReproductor"
          role="status"
        >{{ errorReproductor }}</p>
        <div
          v-show="!errorReproductor && (vistaEscuchar || vistaReproductor === 'portada')"
          id="spotify-integrado"
          class="spotify-embed-clip"
          :class="{ 'spotify-plegado': vistaEscuchar && !mostrarSpotify }"
          :inert="vistaEscuchar && !mostrarSpotify"
          :aria-hidden="vistaEscuchar && !mostrarSpotify ? 'true' : undefined"
        >
          <div
            ref="spotifyEmbedContainer"
            class="spotify-embed-container"
          ></div>
        </div>

        <div
          v-if="letrasVisibles"
          ref="panelLetrasElemento"
          class="panel-letras"
          tabindex="0"
          aria-label="Letra de la canción"
        >
          <p
            v-if="cargandoLetras"
            class="estado-letras"
          >
          Buscando letras...
          </p>

          <template v-else-if="lineasSincronizadas.length">
            <p
              v-for="(linea, indice) in lineasSincronizadas"
              :key="`${indice}-${linea.tiempo}`"
              class="linea-letra"
              :class="{ 'linea-letra-actual': indice === indiceLineaActual }"
              :aria-current="indice === indiceLineaActual ? 'true' : undefined"
            >
              {{ linea.texto }}
            </p>
          </template>

          <p
            v-else-if="letrasNormales"
            class="letra-normal"
          >
            {{ letrasNormales }}
          </p>

          <p
            v-else
            class="estado-letras"
          >
            {{ errorLetras || 'No hay letras disponibles.' }}
          </p>
        </div>

      </aside>
      <div
        v-if="vistaEscuchar && cancionReproductor"
        class="barra-escuchar"
        role="group"
        aria-label="Reproducción"
      >
        <div class="barra-cancion">
          <strong>{{ cancionReproductor.titulo }}</strong>
          <small>{{ cancionReproductor.artista }}</small>
        </div>
        <div
          v-if="duracionSegundos > 0"
          class="barra-posicion"
        >
          <span aria-hidden="true">{{ tiempoCancion(posicionCancionSegundos) }}</span>
          <input
            type="range"
            min="0"
            :max="Math.floor(duracionSegundos)"
            step="1"
            :value="Math.floor(posicionCancionSegundos)"
            :aria-valuetext="tiempoCancion(posicionCancionSegundos)"
            aria-label="Posición en la canción"
            @change="buscarPosicionCancion"
          >
        </div>
        <div class="botones-reproduccion">
          <button
            type="button"
            class="boton-cristal"
            aria-label="Canción anterior"
            :disabled="indiceCancionEscuchar <= 0"
            @click="cambiarCancionEscuchar(-1)"
          >⏮</button>
          <button
            type="button"
            class="boton-play"
            :disabled="!controladorDisponible"
            :aria-label="pausada ? 'Reproducir' : 'Pausar'"
            @click="alternarReproduccion"
          >{{ pausada ? '▶' : 'Ⅱ' }}</button>
          <button
            type="button"
            class="boton-cristal"
            aria-label="Canción siguiente"
            :disabled="indiceCancionEscuchar >= colaReproduccionEscuchar.length - 1"
            @click="cambiarCancionEscuchar(1)"
          >⏭</button>
          <button
            type="button"
            class="boton-cristal"
            :disabled="duracionSegundos <= 0"
            @click="anotarMomento"
          >Anotar momento</button>
          <button
            type="button"
            class="boton-cristal"
            aria-controls="spotify-integrado"
            :aria-expanded="mostrarSpotify"
            @click="alternarControlesSpotify"
          >Spotify</button>
        </div>
      </div>
    </div>

  </main>
</template>

<style scoped>
.estrella {
  border: 0;
  background: transparent;
  color: #777;
  cursor: pointer;
  font-size: 1.8rem;
  padding: 0 0.1rem;
}

.estrella.activa,
.calificacion-mostrada {
  color: #f5b301;
}

.barra-navegacion {
  position: sticky;
  top: 10px;
  z-index: 10;
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin: 0 auto 24px;
  padding: 10px;
  border: 1px solid #33483a;
  border-radius: 999px;
  background: rgb(20 28 23 / 94%);
  box-shadow: 0 8px 24px rgb(0 0 0 / 25%);
  backdrop-filter: blur(12px);
}

.barra-navegacion a {
  padding: 9px 14px;
  border-radius: 999px;
  color: #d4e2d8;
  text-decoration: none;
}

.barra-navegacion a:hover {
  background: #1d9e55;
  color: white;
}

:global(html) {
  scroll-behavior: smooth;
  scroll-padding-top: 90px;
}

section[id] {
  scroll-margin-top: 90px;
}

.paginacion {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin: 16px 0 24px;
}

.paginacion button:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

@media (max-width: 700px) {
  main {
    width: auto;
    max-width: none;
    margin: 0;
    padding: 14px;
  }

  h1 {
    font-size: 2.2rem;
    line-height: 1.1;
    margin: 18px 0;
  }

  h2 {
    font-size: 1.35rem;
  }

  section {
    margin: 20px 0;
    padding: 14px;
    border-radius: 14px;
  }

  .barra-navegacion {
    top: 4px;
    justify-content: flex-start;
    gap: 4px;
    padding: 6px;
    border-radius: 14px;
  }

  .barra-navegacion a {
    padding: 9px 10px;
    font-size: 0.9rem;
  }

  .estadisticas {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }

  form {
    display: grid;
    gap: 12px;
  }

  form label {
    display: grid;
    gap: 6px;
  }

  input,
  select,
  textarea {
    box-sizing: border-box;
    width: 100%;
    min-height: 44px;
    font-size: 16px;
  }

  textarea {
    min-height: 110px;
  }

  button {
    min-height: 44px;
    padding: 9px 13px;
  }

  .filtros {
    display: grid;
    grid-template-columns: 1fr;
    gap: 10px;
  }

  #biblioteca ul,
  #diario ul,
  #spotify ul {
    padding: 0;
    list-style: none;
  }

  #biblioteca li,
  #diario li,
  #spotify li {
    margin: 12px 0;
    padding: 14px;
    border: 1px solid rgb(255 255 255 / 12%);
    border-radius: 14px;
    text-align: left;
    overflow-wrap: anywhere;
  }

  #biblioteca li img,
  #spotify li img {
    vertical-align: middle;
    border-radius: 8px;
    margin-right: 8px;
  }

  iframe {
    display: block;
    box-sizing: border-box;
    width: 100% !important;
    max-width: 400px;
    margin-top: 12px;
  }

  .paginacion {
    flex-wrap: wrap;
    gap: 8px;
  }

  #diario li p {
    white-space: pre-wrap;
    overflow-wrap: anywhere;
  }
}

.reproductor-flotante {
  position: fixed;
  right: 18px;
  bottom: 18px;
  z-index: 50;
  width: min(360px, calc(100vw - 24px));
  padding: 12px;
  border: 1px solid rgb(255 255 255 / 18%);
  border-radius: 16px;
  background: #181818;
  box-shadow: 0 8px 30px rgb(0 0 0 / 45%);
}

.reproductor-flotante-cabecera {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 8px;
  text-align: left;
}

.reproductor-flotante-cabecera div {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.reproductor-flotante-cabecera strong,
.reproductor-flotante-cabecera span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.reproductor-flotante iframe {
  display: block;
  width: 100%;
  height: 152px;
  border: 0;
  border-radius: 12px;
}

@media (max-width: 700px) {
  .reproductor-flotante {
    right: 12px;
    bottom: 12px;
    width: calc(100vw - 48px);
  }
}

.formulario-entrada {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  width: min(100%, 860px);
  margin: 0 auto;
  text-align: left;
}

.formulario-entrada label {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 8px;
}

.formulario-entrada label:first-of-type,
.formulario-entrada label:nth-of-type(3),
.formulario-entrada > button[type="submit"] {
  grid-column: 1 / -1;
}

.formulario-entrada textarea {
  box-sizing: border-box;
  width: 100%;
  min-height: 220px;
  padding: 12px;
  resize: vertical;
  font: inherit;
}

.reproductor-flotante-cabecera {
  cursor: grab;
  touch-action: none;
  user-select: none;
}

.reproductor-flotante-cabecera:active {
  cursor: grabbing;
}

@media (max-width: 700px) {
  .formulario-entrada {
    grid-template-columns: 1fr;
  }

  .formulario-entrada label:first-of-type,
  .formulario-entrada label:nth-of-type(3),
  .formulario-entrada > button[type="submit"] {
    grid-column: 1;
  }

  .formulario-entrada textarea {
    min-height: 180px;
  }
}


.spotify-embed-clip {
  width: 100%;
  height: 152px;
  overflow: hidden;
  border-radius: 16px;
  line-height: 0;
}

.spotify-embed-container {
  width: 100%;
  height: 100%;
}

.spotify-embed-clip :deep(iframe) {
  display: block;
  width: 100%;
  height: 152px;
  border: 0 !important;
  border-radius: 16px;
}

.spotify-embed-container :deep(iframe) {
  display: block;
  width: 100%;
  height: 152px;
  border: 0 !important;
  transform: scale(1.04);
  transform-origin: center;
}

.controles-vista-reproductor {
  display: flex;
  gap: 8px;
  margin: 8px 0;
}

.controles-vista-reproductor button {
  flex: 1;
  padding: 7px 10px;
  border: 1px solid rgb(255 255 255 / 18%);
  border-radius: 999px;
  background: #252525;
  color: #eee;
  cursor: pointer;
}

.controles-vista-reproductor button.seleccionada {
  background: #1d9e55;
  color: white;
}

.panel-letras {
  box-sizing: border-box;
  height: 240px;
  overflow-y: auto;
  padding: 14px;
  border-radius: 12px;
  background: #202020;
  text-align: center;
  position: relative;
}

.linea-letra {
  margin: 10px 0;
  color: #aaa;
  transition: color 0.2s, transform 0.2s;
}

.linea-letra-actual {
  color: white;
  font-weight: 700;
  transform: scale(1.03);
}

.letra-normal {
  margin: 0;
  color: white;
  line-height: 1.7;
  white-space: pre-wrap;
  text-align: left;
}

.estado-letras {
  color: #bbb;
}

.cancion-fila {
  display: grid;
  grid-template-columns: 150px minmax(0, 1fr);
  grid-template-rows: auto auto;
  align-items: center;
  gap: 12px 16px;
  width: 100%;
}

.cancion-portada {
  grid-column: 1;
  grid-row: 1 / 3;
  width: 150px;
  height: 150px;
  overflow: hidden;
  border-radius: 12px;
  background: #202820;
}

.cancion-portada img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cancion-detalle {
  grid-column: 2;
  grid-row: 1;
  min-width: 0;
  text-align: left;
  overflow-wrap: anywhere;
}

.cancion-texto {
  margin-bottom: 8px;
}

.cancion-acciones {
  grid-column: 2;
  grid-row: 2;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  width: 100%;
}

@media (max-width: 700px) {
  .cancion-fila {
    grid-template-columns: 96px minmax(0, 1fr);
    gap: 10px 12px;
  }

  .cancion-portada {
    width: 96px;
    height: 96px;
    border-radius: 9px;
  }

  .cancion-acciones {
    gap: 8px;
  }
}

.calendario-cabecera {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: 14px;
  margin-bottom: 16px;
}

.calendario-cabecera h3 {
  min-width: 170px;
  margin: 0;
  text-transform: capitalize;
}

.calendario-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 6px;
}

.calendario-dia-semana {
  padding: 8px 2px;
  color: #b9c8be;
  font-size: 0.9rem;
  font-weight: 700;
  text-align: center;
}

.dia-calendario {
  display: flex;
  min-width: 0;
  min-height: 68px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 6px 2px;
  border: 1px solid #34483a;
  border-radius: 10px;
  background: #111a14;
  color: #e7efe9;
}

.dia-calendario:disabled {
  border-color: transparent;
  background: transparent;
  cursor: default;
  opacity: 0.25;
}

.dia-calendario.dia-con-entradas {
  border-color: #1d9e55;
  background: #173323;
}

.dia-calendario.seleccionado {
  outline: 2px solid #8debb4;
  outline-offset: 1px;
}

.dia-calendario small {
  color: #8debb4;
  font-size: 0.75rem;
}

.detalle-dia-calendario {
  margin-top: 20px;
  text-align: left;
}

.detalle-dia-calendario li {
  margin: 8px 0;
  overflow-wrap: anywhere;
}

.detalle-dia-calendario p {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

@media (max-width: 700px) {
  .calendario-grid {
    gap: 4px;
  }

  .dia-calendario {
    min-height: 52px;
    font-size: 0.9rem;
  }

  .dia-calendario small {
    font-size: 0.68rem;
  }

  .calendario-cabecera {
    gap: 8px;
  }

  .calendario-cabecera h3 {
    min-width: 130px;
    font-size: 1rem;
  }
}

.dia-calendario.hoy {
  border: 2px solid #f5c542;
}

.marcadores-animo {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 3px;
}

.punto-animo {
  display: inline-block;
  width: 9px;
  height: 9px;
  flex: 0 0 9px;
  border-radius: 50%;
}

.animo-feliz {
  background: #f5c542;
}

.animo-tranquilo {
  background: #58a6ff;
}

.animo-motivado {
  background: #ff9f43;
}

.animo-melancolico {
  background: #bd8cff;
}

.animo-energico {
  background: #ff5c5c;
}

.animo-reflexivo {
  background: #48d1b5;
}

.animo-otro {
  background: #b9c8be;
}

.leyenda-animos {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 10px 16px;
  margin-top: 16px;
}

.leyenda-animos span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 0.9rem;
}

.leyenda-animos .punto-animo {
  flex: 0 0 9px;
}



.contenido-diario,
.marco-flotante {
  display: contents;
}

.mensaje-diario {
  margin: 16px 0;
  color: #7ce6a4;
  text-align: center;
}

.escuchar, .diario-personalizado {
  --escuchar-acento: #a2f0cb;
  --escuchar-fondo: #244e43;
  --escuchar-base: #0e201c;
  --escuchar-panel: rgb(17 43 36 / 76%);
}

.escuchar {
  position: relative;
  isolation: isolate;
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  grid-template-areas: "cabecera" "reproductor" "biblioteca";
  gap: clamp(12px, 2vw, 22px);
  align-items: start;
}

.escuchar::before, .diario-personalizado::before {
  content: "";
  position: fixed;
  z-index: -1;
  inset: 0;
  background: radial-gradient(ellipse at 35% 14%, var(--escuchar-fondo), transparent 75%),
              var(--escuchar-base);
}

.tema-ambar {
  --escuchar-acento: #ffe0aa;
  --escuchar-fondo: #6c4126;
  --escuchar-base: #291912;
  --escuchar-panel: rgb(60 34 24 / 78%);
}

.tema-violeta {
  --escuchar-acento: #e2ceff;
  --escuchar-fondo: #574077;
  --escuchar-base: #241b33;
  --escuchar-panel: rgb(44 31 63 / 78%);
}

.escuchar-cabecera {
  grid-area: cabecera;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.escuchar-cabecera h1 {
  margin: 6px 0 0;
  text-align: left;
  font-size: clamp(2rem, 5vw, 3.3rem);
}

.escuchar-cabecera a {
  color: var(--escuchar-acento);
}

.escuchar-cabecera label {
  display: flex;
  gap: 8px;
  align-items: center;
}

.escuchar-cabecera select,
.escuchar-biblioteca input {
  color: inherit;
  background: var(--escuchar-base);
  border-color: rgb(255 255 255 / 19%);
}

.escuchar-biblioteca, .escuchar-reproductor, .escuchar-vacio {
  min-width: 0;
  padding: clamp(12px, 2vw, 22px);
  border: 1px solid rgb(255 255 255 / 14%);
  border-radius: 22px;
  background: var(--escuchar-panel);
}

.escuchar-biblioteca {
  grid-area: biblioteca;
  text-align: left;
}

.escuchar-biblioteca h2 {
  margin: 0 0 12px;
  font-size: 1.13rem;
}
.escuchar-biblioteca input {
  width: 100%;
}

.escuchar-biblioteca ul {
  display: grid;
  gap: 4px;
  max-height: min(58vh, 560px);
  overflow-y: auto;
  overscroll-behavior: contain;
  margin: 10px 0 0;
  padding: 3px;
  list-style: none;
}

.escuchar-biblioteca li {
  min-width: 0;
  margin: 0;
  padding: 0;
  border: 0;
  background: transparent;
}

.escuchar-biblioteca li button {
  display: flex;
  align-items: center;
  gap: 9px;
  width: 100%;
  padding: 7px;
  text-align: left;
  border: 1px solid transparent;
  border-radius: 10px;
  color: inherit;
  background: transparent;
}

.escuchar-biblioteca li button:hover,
.escuchar-biblioteca li button[aria-current="true"] {
  border-color: var(--escuchar-acento);
  background: rgb(255 255 255 / 9%);
}

.escuchar-biblioteca img, .escuchar-miniatura {
  flex: none;
  width: 40px;
  height: 40px;
  border-radius: 7px;
  object-fit: cover;
}

.escuchar-miniatura {
  display: grid;
  place-items: center;
  background: var(--escuchar-fondo);
}
.escuchar-biblioteca strong, .escuchar-biblioteca small {
  display: block;
  overflow-wrap: anywhere;
}
.escuchar-biblioteca small {
  color: #ded9e3;
}

.escuchar-reproductor, .escuchar-vacio {
  grid-area: reproductor;
}
.escuchar-reproductor {
  position: relative;
  isolation: isolate;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.escuchar-ambiente {
  position: absolute;
  z-index: -1;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: .22;
  filter: blur(52px);
  transform: scale(1.18);
  pointer-events: none;
}

.escuchar-vacio {
  display: grid;
  place-content: center;
  min-height: 280px;
  text-align: center;
}

.escuchar-vacio span, .escuchar-portada span {
  font-size: 4rem;
  color: var(--escuchar-acento);
}
.escuchar-cancion {
  text-align: center;
  overflow-wrap: anywhere;
}
.escuchar-cancion h2 {
  margin: 0 0 4px;
  font-size: clamp(1.35rem, 3vw, 2rem);
}
.escuchar-cancion p {
  margin: 0;
  color: #f2eaf4;
}

.escuchar-portadas {
  display: grid;
  grid-template-columns: minmax(0, .7fr) minmax(0, 1.4fr) minmax(0, .7fr);
  align-items: center;
  gap: clamp(8px, 2vw, 20px);
  width: min(100%, 650px);
  margin: clamp(16px, 3vw, 30px) auto;
}

.escuchar-portada, .escuchar-portada-vecina {
  overflow: hidden;
  border-radius: 15px;
  background: var(--escuchar-fondo);
}

.escuchar-portada {
  grid-area: 1 / 2;
  display: grid;
  place-items: center;
  aspect-ratio: 1;
  box-shadow: 0 18px 36px rgb(0 0 0 / 40%);
}

.escuchar-portada img, .escuchar-portada-vecina img {
  display: block;
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
}

.escuchar-portada-vecina {
  min-width: 0;
  padding: 0;
  border: 1px solid rgb(255 255 255 / 20%);
  color: #fff;
  opacity: .72;
}

.escuchar-portada-vecina:hover, .escuchar-portada-vecina:focus-visible {
  background: var(--escuchar-fondo);
  opacity: 1;
}

.escuchar-portada-vecina span {
  display: grid;
  place-items: center;
  aspect-ratio: 1;
}
.escuchar-portada-vecina small {
  display: block;
  overflow: hidden;
  padding: 5px 6px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.portada-anterior {
  grid-area: 1 / 1;
}
.portada-siguiente {
  grid-area: 1 / 3;
}

.tema-oceano {
  --escuchar-acento: #c3e8ff;
  --escuchar-fondo: #2a537d;
  --escuchar-base: #14263e;
  --escuchar-panel: rgb(25 46 70 / 76%);
}

.cabecera-diario {
  margin-bottom: 20px;
}
.cabecera-diario h1 {
  margin-bottom: 12px;
}
.cabecera-diario label {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 8px;
}
.diario-personalizado {
  position: relative;
  isolation: isolate;
}
.diario-personalizado .contenido-diario :is(section, .barra-navegacion) {
  background: var(--escuchar-panel);
  border-color: rgb(255 255 255 / 16%);
}
.diario-personalizado .barra-navegacion {
  backdrop-filter: blur(16px);
}
.diario-personalizado .contenido-diario :is(li, input, select, textarea) {
  background: color-mix(in srgb, var(--escuchar-base) 76%, transparent);
  border-color: rgb(255 255 255 / 16%);
}
.diario-personalizado .contenido-diario :is(a, .mensaje-diario) {
  color: var(--escuchar-acento);
}
.diario-personalizado .contenido-diario button[type="submit"] {
  background: var(--escuchar-acento);
  color: #201829;
}

.opciones-escuchar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.ajustes-escuchar {
  position: relative;
  z-index: 3;
}
.ajustes-escuchar summary, .escuchar .boton-cristal {
  padding: 8px 12px;
  border: 1px solid rgb(255 255 255 / 24%);
  border-radius: 999px;
  background: rgb(255 255 255 / 11%);
  color: #fff;
  cursor: pointer;
}
.ajustes-panel {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  width: min(248px, calc(100vw - 36px));
  display: grid;
  gap: 10px;
  padding: 14px;
  border: 1px solid rgb(255 255 255 / 22%);
  border-radius: 16px;
  background: color-mix(in srgb, var(--escuchar-base) 89%, transparent);
  backdrop-filter: blur(22px);
  box-shadow: 0 12px 30px rgb(0 0 0 / 35%);
}

.escuchar:has(.barra-escuchar) {
  padding-bottom: 115px;
}
.escuchar-reproductor {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: clamp(14px, 3vw, 34px);
  row-gap: clamp(12px, 2vw, 22px);
  align-items: center;
  overflow: clip;
  background: color-mix(in srgb, var(--escuchar-panel) 55%, transparent);
}
.escuchar-reproductor .escuchar-ambiente {
  opacity: .4;
}
.escuchar-cancion {
  grid-column: 1;
  grid-row: 1;
  min-width: 0;
}
.escuchar-reproductor > [role="status"] {
  grid-column: 1 / -1;
}
.escuchar-cancion h2 {
  font-size: clamp(1.4rem, 3vw, 2.35rem);
  line-height: 1.15;
  overflow-wrap: anywhere;
}
.escuchar-portadas {
  grid-column: 1;
  grid-row: 2;
  margin: 0 auto;
}
.diseno-escenario .panel-letras {
  grid-column: 2;
  grid-row: 1 / span 2;
}
.escuchar-reproductor:is(.diseno-portadas, .diseno-letra) {
  grid-template-columns: minmax(0, 1fr);
}

.escuchar-reproductor .panel-letras {
  width: min(100%, 760px);
  height: clamp(240px, 46vh, 430px);
  margin: 0 auto;
  background: rgb(17 12 24 / 42%);
  border: 1px solid rgb(255 255 255 / 17%);
  backdrop-filter: blur(14px);
  box-shadow: 0 12px 28px rgb(0 0 0 / 22%);
  scrollbar-color: var(--escuchar-acento) transparent;
}
.escuchar-reproductor .linea-letra {
  color: #e8e0ec;
  font-size: clamp(1rem, 2vw, 1.4rem);
  line-height: 1.45;
  overflow-wrap: anywhere;
}
.escuchar-reproductor .linea-letra-actual {
  color: var(--escuchar-acento);
  font-size: clamp(1.15rem, 2.25vw, 1.58rem);
  font-weight: 800;
  paint-order: stroke fill;
  -webkit-text-stroke: 1px #000;
  text-shadow: 0 1px 2px #000;
  transform: none;
}
.escuchar-reproductor .spotify-embed-clip {
  grid-column: 1 / -1;
  order: 1;
  width: min(100%, 480px);
  margin: 0 auto;
}
.escuchar-reproductor .spotify-plegado {
  position: fixed;
  inset: auto auto 20px 12px;
  width: min(480px, calc(100vw - 24px));
  opacity: 0;
  pointer-events: none;
}
.escuchar-biblioteca {
  backdrop-filter: blur(14px);
}
.escuchar-biblioteca .cuadricula-escuchar {
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 6px;
  max-height: none;
  overflow: visible;
}
.cuadricula-escuchar li > button {
  min-height: 60px;
}
.datos-cancion-escuchar {
  min-width: 0;
}
.datos-cancion-escuchar strong {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
  line-height: 1.15;
}
.datos-cancion-escuchar small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.paginacion-escuchar,
.paginacion-escuchar > div {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.paginacion-escuchar {
  justify-content: space-between;
  margin: 12px 0 6px;
}
.paginacion-escuchar button {
  min-height: 38px;
}

@media (max-width: 850px) {
  .escuchar-biblioteca .cuadricula-escuchar {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 620px) {
  .escuchar-biblioteca .cuadricula-escuchar {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 390px) {
  .cuadricula-escuchar li > button {
    gap: 5px;
    padding: 5px;
  }
  .cuadricula-escuchar :is(img, .escuchar-miniatura) {
    width: 30px;
    height: 30px;
  }
}

.barra-escuchar {
  position: fixed;
  z-index: 55;
  bottom: max(12px, env(safe-area-inset-bottom));
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: 12px;
  width: min(820px, calc(100% - 24px));
  padding: 10px 14px;
  border: 1px solid rgb(255 255 255 / 28%);
  border-radius: 22px;
  background: color-mix(in srgb, var(--escuchar-base) 78%, transparent);
  backdrop-filter: blur(22px) saturate(135%);
  box-shadow: 0 8px 36px rgb(0 0 0 / 42%);
}
.barra-cancion {
  flex: 1;
  min-width: 0;
}
.barra-cancion :is(strong, small) {
  display: block;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.barra-posicion {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: .75rem;
  font-variant-numeric: tabular-nums;
}
.barra-posicion input[type="range"] {
  width: clamp(58px, 13vw, 155px);
  min-height: 28px;
  padding: 0;
  margin: 0;
  border: 0;
  background: transparent;
  accent-color: var(--escuchar-acento);
  cursor: pointer;
}
.botones-reproduccion {
  display: flex;
  align-items: center;
  gap: 7px;
}
.botones-reproduccion button {
  min-height: 42px;
}
.botones-reproduccion button:nth-child(-n+3) {
  display: grid;
  width: 42px;
  padding: 0;
  place-items: center;
  border-radius: 50%;
}
.botones-reproduccion .boton-play {
  background: var(--escuchar-acento);
  color: #201829;
}

@media (max-width: 720px) {
  .escuchar-reproductor {
    grid-template-columns: minmax(0, 1fr);
  }
  .escuchar-portadas {
    max-width: 420px;
  }
  .escuchar-reproductor .panel-letras {
    grid-column: 1;
    grid-row: auto;
    height: 240px;
  }
  .escuchar:has(.barra-escuchar) {
    padding-bottom: 145px;
  }
  .barra-escuchar {
    flex-wrap: wrap;
    justify-content: center;
    gap: 6px 12px;
  }
  .barra-cancion {
    min-width: 40%;
  }
  .botones-reproduccion {
    flex-basis: 100%;
    justify-content: center;
  }
}

@media (prefers-reduced-transparency: reduce) {
  .barra-escuchar, .ajustes-panel {
    background: var(--escuchar-base);
    backdrop-filter: none;
  }
  .escuchar-reproductor .panel-letras {
    background: var(--escuchar-base);
    backdrop-filter: none;
  }
}

.aviso-momento {
  grid-column: 1 / -1;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.tarjeta-recuerdo .nota-recuerdo {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
  overflow: hidden;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.acciones-recuerdo, .acciones-coleccion {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 14px;
}
.colecciones-escuchar {
  display: grid;
  gap: 10px;
  margin-bottom: 12px;
}
.colecciones-escuchar > label {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.colecciones-escuchar form {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-start;
  gap: 8px;
  margin: 0;
}
.colecciones-escuchar form input {
  width: min(100%, 260px);
}
.escuchar-biblioteca .pertenece-coleccion {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 6px;
}
.escuchar-biblioteca .pertenece-coleccion input {
  width: auto;
}
.escuchar.concentracion::before {
  filter: brightness(.66);
}
.concentracion .escuchar-cabecera h1 {
  font-size: clamp(1.35rem, 3vw, 2rem);
}
.concentracion .escuchar-reproductor .escuchar-ambiente {
  opacity: .23;
}
@media (max-width: 720px) {
  .botones-reproduccion {
    flex-wrap: wrap;
  }
  .escuchar:has(.barra-escuchar) {
    padding-bottom: 180px;
  }
}

.filtros-escuchar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.escuchar-biblioteca .filtros-escuchar input {
  flex: 1 1 240px;
  width: auto;
  min-width: 0;
}
.filtros-escuchar label {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.filtros-escuchar select {
  max-width: 100%;
}

.atlas {
  --atlas-acento: var(--escuchar-acento, #a7ebc0);
  --atlas-sombra: color-mix(in srgb, var(--atlas-acento) 8%, transparent);
  text-align: left;
}
.atlas-cabecera, .atlas-acciones, .atlas-fechas {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 12px;
}
.atlas-cabecera {
  justify-content: space-between;
  margin-bottom: 16px;
}
.atlas-capitulo h3, .atlas-formulario h3, .atlas-formulario h4 {
  margin: 0;
}
.atlas-distribucion {
  display: grid;
  gap: 20px;
}
.atlas-distribucion:has(.atlas-capitulos) {
  grid-template-columns: minmax(165px, 240px) minmax(0, 1fr);
}
.atlas-capitulos {
  display: grid;
  align-content: start;
  gap: 8px;
}
.atlas-capitulos button {
  display: grid;
  gap: 3px;
  padding: 10px 12px;
  border: 1px solid rgb(255 255 255 / 15%);
  border-radius: 12px;
  background: var(--atlas-sombra);
  text-align: left;
  overflow-wrap: anywhere;
}
.atlas-capitulos button[aria-current="true"] {
  border-color: var(--atlas-acento);
}
.atlas-capitulos small, .atlas-fecha, .atlas-recuerdo time {
  color: var(--atlas-acento);
}
.atlas-capitulo {
  margin-bottom: 18px;
  padding: 14px 16px;
  border: 1px solid rgb(255 255 255 / 16%);
  border-radius: 14px;
  background: var(--atlas-sombra);
}
.atlas-capitulo h3 {
  font-size: clamp(1.25rem, 3vw, 1.8rem);
}
.atlas-fecha, .atlas-artista {
  margin: 0 0 4px;
}
.atlas-capitulo .atlas-acciones {
  margin-top: 12px;
}
.atlas-formulario {
  width: 100%;
  display: grid;
  gap: 12px;
  justify-content: stretch;
  align-items: stretch;
  margin: 0 0 14px;
}
.atlas-formulario label {
  display: grid;
  gap: 6px;
  min-width: 0;
}
.atlas-formulario :is(input, select, textarea) {
  width: 100%;
  min-width: 0;
}
.atlas-fechas > label {
  flex: 1 1 150px;
}
.atlas-acciones button {
  min-height: 38px;
  padding: 7px 12px;
}
.atlas-detalle {
  min-width: 0;
  overflow-wrap: anywhere;
}
.atlas-linea {
  list-style: none;
  padding: 0 0 0 16px;
  border-left: 2px solid var(--atlas-acento);
}
.atlas-linea .atlas-recuerdo {
  position: relative;
  display: block;
  padding: 14px;
  margin: 0 0 12px;
  border-radius: 12px;
  background: var(--atlas-sombra);
}
.atlas-recuerdo::before {
  content: '';
  position: absolute;
  top: 19px;
  left: -22px;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: var(--atlas-acento);
}
.atlas-recuerdo h4 {
  margin: 4px 0;
}
.atlas-texto {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.atlas-reflexion {
  margin: 0 0 12px;
  padding-left: 12px;
  border-left: 2px solid var(--atlas-acento);
}
.atlas-reflexion p {
  margin: 3px 0 0;
}
@media (max-width: 700px) {
  .atlas-distribucion:has(.atlas-capitulos) {
    grid-template-columns: minmax(0, 1fr);
  }
  .atlas-capitulos {
    grid-template-columns: repeat(auto-fit, minmax(min(130px, 100%), 1fr));
  }
}

#atlas {
  margin: 0;
}
#atlas.atlas-con-reproductor {
  margin-bottom: 160px;
}
.atlas-cabecera h1 {
  margin: 8px 0 0;
  text-align: left;
  font-size: clamp(2rem, 5vw, 3.5rem);
}
.atlas-cabecera a {
  color: var(--atlas-acento);
}
.atlas-capitulos {
  align-self: start;
  max-height: 55vh;
  overflow: auto;
  padding: 3px;
}
.atlas-paginacion {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
  margin-bottom: 14px;
}
.escuchar .boton-aleatorio[aria-pressed="true"] {
  background: var(--escuchar-acento);
  color: #201829;
  border-color: var(--escuchar-acento);
}
</style>
