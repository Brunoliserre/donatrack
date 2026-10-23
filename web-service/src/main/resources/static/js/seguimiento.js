// Mapa de seguimiento: dibuja los camiones que traen las entregas de la persona y los refresca solos.
// Los datos salen de /donante|entidad/seguimiento/ubicaciones. Todo texto del servidor se inserta con textContent.
(function () {
  'use strict';

  const contenedor = document.getElementById('mapaSeguimiento');
  if (!contenedor || typeof L === 'undefined') return;

  const url = contenedor.dataset.url;
  const REFRESCO_MS = 20000;
  // El sistema trabaja en hora de Argentina: la del cartel no depende de la zona de la computadora.
  const ZONA = 'America/Argentina/Buenos_Aires';
  const BUENOS_AIRES = [-34.6037, -58.3816];
  const estado = document.getElementById('mapaEstado');
  const lista = document.getElementById('camionesLista');
  const marcadores = new Map(); // clave del camión (patente) -> marcador
  let temporizador = null;

  if (contenedor.dataset.iconPath) L.Icon.Default.imagePath = contenedor.dataset.iconPath;

  const mapa = L.map(contenedor, { scrollWheelZoom: false }).setView(BUENOS_AIRES, 11);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
  }).addTo(mapa);

  // Un camión es un solo marcador aunque lleve varias rutas de la persona.
  function clave(camion) {
    return camion.patente || (camion.rutaIds && camion.rutaIds[0]) || '';
  }

  function mensaje(texto) {
    if (estado) estado.textContent = texto;
  }

  // La hora llega sin zona (LocalDateTime del servidor): se muestra tal cual, sin convertirla.
  function formatearFecha(iso) {
    if (!iso) return 'sin datos';
    const m = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):?(\d{2})?/.exec(iso);
    return m ? m[3] + '/' + m[2] + '/' + m[1] + ' ' + m[4] + ':' + m[5] + ':' + (m[6] || '00') : iso;
  }

  function linea(padre, texto) {
    const p = document.createElement('div');
    p.textContent = texto;
    padre.appendChild(p);
  }

  function contenidoPopup(camion) {
    const div = document.createElement('div');
    const titulo = document.createElement('strong');
    titulo.textContent = camion.patente || 'Camión';
    div.appendChild(titulo);
    linea(div, 'Última actualización: ' + formatearFecha(camion.fechaHora));
    if (camion.velocidadKmH != null) linea(div, 'Velocidad: ' + Math.round(camion.velocidadKmH) + ' km/h');
    linea(div, 'Tus entregas con este camión: ' + camion.entregasCompletadas + ' de ' + camion.entregasPropias + ' completadas');
    return div;
  }

  function dibujarLista(camiones) {
    if (!lista) return;
    lista.replaceChildren(...camiones.map(function (camion) {
      const li = document.createElement('li');
      const nombre = document.createElement('strong');
      nombre.textContent = camion.patente || 'Camión sin patente';
      const detalle = document.createElement('span');
      if (camion.error) detalle.textContent = camion.error;
      else if (camion.latitud != null && camion.longitud != null)
        detalle.textContent = 'Última actualización: ' + formatearFecha(camion.fechaHora);
      else detalle.textContent = 'Todavía no reportó su ubicación.';
      const entregas = document.createElement('span');
      entregas.textContent = 'Tus entregas con este camión: ' + camion.entregasCompletadas + ' de ' + camion.entregasPropias + ' completadas';
      li.append(nombre, detalle, entregas);
      return li;
    }));
  }

  function dibujar(camiones) {
    const ubicados = camiones.filter(function (c) { return c.latitud != null && c.longitud != null; });
    const vigentes = new Set(ubicados.map(clave));
    let apareceUnoNuevo = false;

    marcadores.forEach(function (marcador, id) {
      if (!vigentes.has(id)) { marcador.remove(); marcadores.delete(id); }
    });
    ubicados.forEach(function (camion) {
      const posicion = [camion.latitud, camion.longitud];
      let marcador = marcadores.get(clave(camion));
      if (marcador) {
        marcador.setLatLng(posicion);
        marcador.setPopupContent(contenidoPopup(camion));
      } else {
        marcador = L.marker(posicion, { title: camion.patente || 'Camión' }).addTo(mapa);
        marcador.bindPopup(contenidoPopup(camion));
        marcadores.set(clave(camion), marcador);
        apareceUnoNuevo = true;
      }
    });
    // Solo se reencuadra cuando aparece un camión: no se pelea con quien movió el mapa.
    if (apareceUnoNuevo) {
      mapa.fitBounds(L.featureGroup(Array.from(marcadores.values())).getBounds(), { padding: [40, 40], maxZoom: 15 });
    }

    dibujarLista(camiones);
    if (camiones.length === 0) mensaje('No hay camiones en camino para tus entregas por ahora.');
    else if (ubicados.length === 0) mensaje('Hay camiones en camino, pero todavía no reportaron su ubicación.');
    else mensaje('Ubicación consultada a las ' + new Date().toLocaleTimeString('es-AR', { timeZone: ZONA }) + ' (hora de Argentina).');
  }

  function detener() {
    if (temporizador) { clearInterval(temporizador); temporizador = null; }
  }

  async function refrescar() {
    try {
      const respuesta = await fetch(url, {
        headers: { Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store', redirect: 'manual'
      });
      // Con la sesión vencida el servidor redirige al login: se avisa y se deja de consultar.
      if (respuesta.type === 'opaqueredirect' || respuesta.status === 401 || respuesta.status === 403) {
        mensaje('Tu sesión venció. Volvé a ingresar para seguir la ubicación.');
        detener();
        return;
      }
      if (!respuesta.ok) { mensaje('No se pudo actualizar la ubicación. Se reintenta en unos segundos.'); return; }
      dibujar(await respuesta.json());
    } catch (error) {
      mensaje('No se pudo actualizar la ubicación. Se reintenta en unos segundos.');
    }
  }

  function iniciar() {
    detener();
    refrescar();
    temporizador = setInterval(refrescar, REFRESCO_MS);
  }

  // Con la pestaña oculta no se consulta; al volver, se actualiza al instante.
  document.addEventListener('visibilitychange', function () {
    if (document.hidden) detener(); else iniciar();
  });
  iniciar();
})();
