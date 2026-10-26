// Mapa público de la landing: un marcador por entidad beneficiaria que confirmó entregas.
// Los datos ya vienen renderizados en la lista #entregasMapaLista (sirve también sin JavaScript); de ahí se leen
// la ubicación y el detalle del popup. Todo texto del servidor se inserta con textContent.
(function () {
  'use strict';

  const contenedor = document.getElementById('mapaEntregas');
  const lista = document.getElementById('entregasMapaLista');
  if (!contenedor || !lista || typeof L === 'undefined') return;

  const BUENOS_AIRES = [-34.6037, -58.3816];
  const DETALLES = ['entrega-mapa-direccion', 'entrega-mapa-cantidad', 'entrega-mapa-categorias', 'entrega-mapa-fecha'];

  if (contenedor.dataset.iconPath) L.Icon.Default.imagePath = contenedor.dataset.iconPath;

  const mapa = L.map(contenedor, { scrollWheelZoom: false }).setView(BUENOS_AIRES, 11);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
  }).addTo(mapa);

  function texto(item, clase) {
    const nodo = item.querySelector('.' + clase);
    return nodo ? nodo.textContent.trim() : '';
  }

  function contenidoPopup(item) {
    const div = document.createElement('div');
    div.className = 'entrega-mapa-popup';
    const titulo = document.createElement('strong');
    titulo.textContent = texto(item, 'entrega-mapa-nombre');
    div.appendChild(titulo);
    DETALLES.forEach(function (clase) {
      const valor = texto(item, clase);
      if (!valor) return;
      const linea = document.createElement('div');
      linea.textContent = valor;
      div.appendChild(linea);
    });
    return div;
  }

  const ubicaciones = [];
  lista.querySelectorAll('li[data-lat][data-lng]').forEach(function (item) {
    const lat = parseFloat(item.dataset.lat);
    const lng = parseFloat(item.dataset.lng);
    if (!isFinite(lat) || !isFinite(lng)) return;

    const marcador = L.marker([lat, lng], { title: texto(item, 'entrega-mapa-nombre') })
      .bindPopup(contenidoPopup(item))
      .addTo(mapa);
    ubicaciones.push([lat, lng]);

    // Elegir una entidad de la lista la centra en el mapa y abre su detalle.
    const boton = item.querySelector('.entrega-mapa-item');
    if (boton) {
      boton.addEventListener('click', function () {
        mapa.setView([lat, lng], Math.max(mapa.getZoom(), 14));
        marcador.openPopup();
        contenedor.scrollIntoView({ behavior: 'smooth', block: 'center' });
      });
    }
  });

  if (ubicaciones.length === 1) mapa.setView(ubicaciones[0], 14);
  else if (ubicaciones.length > 1) mapa.fitBounds(ubicaciones, { padding: [32, 32], maxZoom: 14 });
})();
