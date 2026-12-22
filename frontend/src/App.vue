<script setup>
import { computed, onMounted, ref, watch } from 'vue'

const API_BASE =
    import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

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

const album = ref('')
const imagen = ref('')
const spotifyUrl = ref('')
const consultaSpotify = ref('')
const resultadosSpotify = ref([])
const buscandoSpotify = ref(false)

const editandoId = ref(null)
const tituloEdicion = ref('')
const artistaEdicion = ref('')

const canciones = ref([])
const titulo = ref('')
const artista = ref('')
const mensaje = ref('')
const guardando = ref(false)

const textoFiltro = ref('')
const filtroAnimo = ref('')
const fechaDesde = ref('')
const fechaHasta = ref('')
const filtroCanciones = ref('')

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
    await cargarCanciones()
    return true
  } catch (error) {
    mensaje.value = error.message
    return false
  } finally {
    guardando.value = false
  }
}

async function eliminarCancion(id) {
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
  mensaje.value = ''

  try {
    const respuesta = await fetch(`${API_BASE}/api/diario`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        cancionId: Number(cancionSeleccionada.value),
        estadoAnimo: estadoAnimo.value,
        nota: notaDiario.value,
        calificacion: calificacion.value
      })
    })

    if (!respuesta.ok) {
      throw new Error('No se pudo guardar la entrada')
    }

    mensaje.value = 'Entrada guardada en tu diario'
    estadoAnimo.value = ''
    notaDiario.value = ''
    calificacion.value = 5
    await cargarEntradas()
  } catch (error) {
    mensaje.value = error.message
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

function iniciarEdicionEntrada(entrada) {
  editandoEntradaId.value = entrada.id
  cancionEntradaEdicion.value = String(entrada.cancionId)
  estadoAnimoEdicion.value = entrada.estadoAnimo
  notaEdicion.value = entrada.nota || ''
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

  try {
    const respuesta = await fetch(`${API_BASE}/api/diario/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        cancionId: Number(cancionEntradaEdicion.value),
        estadoAnimo: estadoAnimoEdicion.value,
        nota: notaEdicion.value,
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
    mensaje.value = `Respaldo importado: ${entradasImportadas} entradas agregadas`
  } catch (error) {
    mensaje.value = entradasImportadas > 0
        ? `Importación parcial: se agregaron ${entradasImportadas} entradas. ${error.message}`
        : `No se pudo importar el respaldo: ${error.message}`
  } finally {
    evento.target.value = ''
  }
}

onMounted(async () => {
  try {
    await cargarCanciones()
    await cargarEntradas()
  } catch (error) {
    mensaje.value = `No se pudieron cargar los datos: ${error.message}`
  }
})
</script>

<template>
  <main>
    <h1>Diario musical</h1>

    <nav class="barra-navegacion" aria-label="Navegación principal">
      <a href="#spotify">Spotify</a>
      <a href="#biblioteca">Mis canciones</a>
      <a href="#nueva-entrada">Nueva entrada</a>
      <a href="#diario">Mi diario</a>
      <a href="#estadisticas">Estadísticas</a>
      <a href="#respaldo">Respaldo</a>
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

    <section id="respaldo">
      <h2>Respaldo del diario</h2>

      <button type="button" @click="exportarDiario">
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
        <button type="submit" :disabled="buscandoSpotify">
          {{ buscandoSpotify ? 'Buscando...' : 'Buscar' }}
        </button>
      </form>

      <ul>
        <li v-for="resultado in resultadosSpotify" :key="resultado.id">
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
          <button type="button" @click="guardarDesdeSpotify(resultado)">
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
          <input v-model="titulo" required placeholder="Título" />
        </label>

        <label>
          Artista
          <input v-model="artista" required placeholder="Artista" />
        </label>

        <button type="submit" :disabled="guardando">
          {{ guardando ? 'Guardando...' : 'Agregar canción' }}
        </button>
      </form>
    </section>

    <p v-if="mensaje">{{ mensaje }}</p>

    <section id="biblioteca">
      <h2>Mis canciones</h2>

      <input
          v-model="filtroCanciones"
          class="busqueda-canciones"
          placeholder="Buscar en mi biblioteca"
      />

      <ul>
        <li v-for="cancion in cancionesPaginadas" :key="cancion.id">
          <template v-if="editandoId === cancion.id">
            <input v-model="tituloEdicion" aria-label="Título" />
            <input v-model="artistaEdicion" aria-label="Artista" />
            <button type="button" @click="guardarEdicion(cancion.id)">
              Guardar
            </button>
            <button type="button" @click="cancelarEdicion">
              Cancelar
            </button>
          </template>

          <template v-else>
            <img
                v-if="cancion.imagen"
                :src="cancion.imagen"
                :alt="`Portada de ${cancion.album || cancion.titulo}`"
                width="60"
            />
            <strong>{{ cancion.titulo }}</strong> — {{ cancion.artista }}
            <span v-if="cancion.album"> · {{ cancion.album }}</span>
            <a
                v-if="cancion.spotifyUrl"
                :href="cancion.spotifyUrl"
                target="_blank"
                rel="noopener noreferrer"
            >
              Abrir en Spotify
            </a>
            <button type="button" @click="iniciarEdicion(cancion)">
              Editar
            </button>
            <button type="button" @click="eliminarCancion(cancion.id)">
              Eliminar
            </button>

            <iframe
                v-if="spotifyEmbedUrl(cancion.spotifyUrl)"
                :src="spotifyEmbedUrl(cancion.spotifyUrl)"
                :title="`Reproductor de ${cancion.titulo}`"
                width="300"
                height="152"
                style="border: 0; border-radius: 12px; vertical-align: middle"
                allow="autoplay; clipboard-write; encrypted-media; fullscreen; picture-in-picture"
                loading="lazy"
            ></iframe>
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

      <form @submit.prevent="guardarEntrada">
        <label>
          Canción
          <select v-model="cancionSeleccionada" required>
            <option disabled value="">Elige una canción</option>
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
          <select v-model="estadoAnimo" required>
            <option disabled value="">Elige un estado de ánimo</option>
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
              v-model="notaDiario"
              maxlength="4000"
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

        <button type="submit">Guardar entrada</button>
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
          <input v-model="fechaDesde" type="date" />
        </label>

        <label>
          Hasta
          <input v-model="fechaHasta" type="date" />
        </label>

        <button
            type="button"
            @click="textoFiltro = ''; filtroAnimo = ''; fechaDesde = ''; fechaHasta = ''"
        >
          Limpiar filtros
        </button>
      </div>

      <ul>
        <li v-for="entrada in entradasPaginadas" :key="entrada.id">
          <template v-if="editandoEntradaId === entrada.id">
            <select v-model="cancionEntradaEdicion" required>
              <option
                  v-for="cancion in canciones"
                  :key="cancion.id"
                  :value="String(cancion.id)"
              >
                {{ cancion.titulo }} — {{ cancion.artista }}
              </option>
            </select>

            <select v-model="estadoAnimoEdicion" required>
              <option>Feliz</option>
              <option>Tranquilo</option>
              <option>Motivado</option>
              <option>Melancólico</option>
              <option>Enérgico</option>
              <option>Reflexivo</option>
            </select>

            <textarea v-model="notaEdicion" maxlength="4000"></textarea>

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

            <button type="button" @click="guardarEdicionEntrada(entrada.id)">
              Guardar cambios
            </button>
            <button type="button" @click="cancelarEdicionEntrada">
              Cancelar
            </button>
          </template>

          <template v-else>
            <strong>{{ entrada.titulo }}</strong> — {{ entrada.artista }}
            <span> · {{ entrada.estadoAnimo }} · {{ entrada.fechaEscucha }}</span>
            <span class="calificacion-mostrada">
              {{ '★'.repeat(entrada.calificacion) }}
            </span>
            <p v-if="entrada.nota">{{ entrada.nota }}</p>

            <button type="button" @click="iniciarEdicionEntrada(entrada)">
              Editar entrada
            </button>
            <button type="button" @click="eliminarEntrada(entrada.id)">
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


</style>