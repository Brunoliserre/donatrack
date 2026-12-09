document.querySelectorAll('.sidebar a').forEach(link => {
  if (link.pathname === window.location.pathname) {
    link.classList.add('active');
    link.setAttribute('aria-current', 'page');
  }
});
document.querySelectorAll('form[data-confirm]').forEach(form => {
  form.addEventListener('submit', event => {
    if (!window.confirm(form.dataset.confirm)) event.preventDefault();
  });
});

// Campanita: lista las notificaciones de la persona (GET /notificaciones/mias) y las refresca sola.
const notifButton = document.getElementById('notifBtn');
const notifPanel = document.getElementById('notifPanel');
if (notifButton && notifPanel) {
  const REFRESCO_MS = 30000;
  const lista = document.getElementById('notifLista');
  const contador = document.getElementById('notifDot');
  const url = notifPanel.dataset.url;
  const csrfToken = document.querySelector('meta[name=_csrf]')?.content;
  const csrfHeader = document.querySelector('meta[name=_csrf_header]')?.content;
  let temporizador = null;
  let sinLeer = 0;

  const close = () => { notifPanel.classList.remove('open'); notifButton.setAttribute('aria-expanded', 'false'); };

  const mensajeVacio = texto => {
    const p = document.createElement('p');
    p.className = 'notif-vacio';
    p.textContent = texto;
    lista.replaceChildren(p);
  };

  const formatearFecha = iso => {
    const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso || '');
    return m ? m[3] + '/' + m[2] + '/' + m[1] : '';
  };

  const actualizarContador = () => {
    contador.textContent = sinLeer > 9 ? '9+' : String(sinLeer);
    contador.hidden = sinLeer === 0;
    notifButton.setAttribute('aria-label', sinLeer > 0 ? 'Notificaciones (' + sinLeer + ' sin leer)' : 'Notificaciones');
  };

  const dibujar = notificaciones => {
    sinLeer = notificaciones.filter(n => !n.leida).length;
    actualizarContador();
    if (!notificaciones.length) { mensajeVacio('No tenés notificaciones.'); return; }
    lista.replaceChildren(...notificaciones.map(n => {
      const item = document.createElement('div');
      item.className = 'notif-item';
      const punto = document.createElement('span');
      punto.className = n.leida ? 'dot done' : 'dot';
      const cuerpo = document.createElement('div');
      const texto = document.createElement('p');
      texto.textContent = n.mensaje;
      const hora = document.createElement('span');
      hora.className = 'time';
      hora.textContent = formatearFecha(n.fecha);
      cuerpo.append(texto, hora);
      item.append(punto, cuerpo);
      return item;
    }));
  };

  const detener = () => { if (temporizador) { clearInterval(temporizador); temporizador = null; } };

  const refrescar = async () => {
    try {
      const response = await fetch(url, {
        headers: { Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store', redirect: 'manual'
      });
      if (response.type === 'opaqueredirect' || response.status === 401 || response.status === 403) {
        mensajeVacio('Tu sesión venció. Volvé a ingresar.');
        detener();
        return;
      }
      if (!response.ok) { if (!lista.querySelector('.notif-item')) mensajeVacio('No se pudieron cargar las notificaciones.'); return; }
      dibujar(await response.json());
    } catch (error) {
      if (!lista.querySelector('.notif-item')) mensajeVacio('No se pudieron cargar las notificaciones.');
    }
  };

  const marcarLeidas = async () => {
    if (sinLeer === 0) return;
    const headers = {};
    if (csrfToken && csrfHeader) headers[csrfHeader] = csrfToken;
    try {
      const response = await fetch(url + '/leidas', { method: 'POST', headers, credentials: 'same-origin' });
      if (response.ok) {
        sinLeer = 0;
        actualizarContador();
      }
    } catch (error) {
      // Si falla, se reintenta la próxima vez que se abra el panel.
    }
  };

  const iniciar = () => {
    detener();
    refrescar();
    temporizador = setInterval(refrescar, REFRESCO_MS);
  };

  notifButton.addEventListener('click', event => {
    event.stopPropagation();
    const abierto = notifPanel.classList.toggle('open');
    notifButton.setAttribute('aria-expanded', String(abierto));
    if (abierto) marcarLeidas();
  });
  document.addEventListener('click', event => { if (!notifPanel.contains(event.target)) close(); });
  document.addEventListener('keydown', event => { if (event.key === 'Escape') close(); });
  document.addEventListener('visibilitychange', () => { if (document.hidden) detener(); else iniciar(); });
  iniciar();
}

document.querySelectorAll('[data-unavailable]').forEach(element => {
  element.addEventListener('click', event => {
    event.preventDefault();
    let message = document.getElementById('interactionMessage');
    if (!message) {
      message = document.createElement('p');
      message.id = 'interactionMessage';
      message.className = 'message info interaction-message';
      message.setAttribute('role', 'status');
      document.body.append(message);
    }
    message.textContent = element.dataset.unavailable;
    message.hidden = false;
  });
});

// Las pestañas son presentación. auth-service determina el rol real a partir de la cuenta autenticada.
document.querySelectorAll('[data-role-tabs]').forEach(tabs => {
  const form = document.getElementById(tabs.dataset.roleTabs);
  if (!form) return;
  const update = role => {
    form.querySelector('[name=role]').value = role;
    tabs.querySelectorAll('[data-role]').forEach(button => {
      const active = button.dataset.role === role;
      button.classList.toggle('active', active);
      button.setAttribute('aria-selected', String(active));
      button.tabIndex = active ? 0 : -1;
    });
    const labels = {DONANTE: 'donante', ENTIDAD: 'entidad beneficiaria', CHOFER: 'chofer', ADMIN: 'administrador/a'};
    const submit = form.querySelector('[data-login-submit]');
    if (submit) submit.textContent = 'Ingresar como ' + labels[role];
    const register = document.getElementById('registerLink');
    // Choferes y administración no se registran: el registro solo da de alta donantes y entidades.
    const choferNote = document.getElementById('choferNote');
    const adminNote = document.getElementById('adminNote');
    if (register) register.parentElement.hidden = role === 'CHOFER' || role === 'ADMIN';
    if (choferNote) choferNote.hidden = role !== 'CHOFER';
    if (adminNote) adminNote.hidden = role !== 'ADMIN';
    const recover = document.getElementById('recoverLink');
    if (recover) recover.href = '/auth/recuperar?role=' + role;
    // Google es solo para donantes y entidades, y lleva la pestaña elegida.
    const google = document.getElementById('googleLogin');
    if (google) {
      google.hidden = role === 'CHOFER' || role === 'ADMIN';
      google.querySelector('#googleLink').href = '/auth/google?role=' + (role === 'ENTIDAD' ? 'ENTIDAD' : 'DONANTE');
    }
    if (register && role !== 'CHOFER' && role !== 'ADMIN') {
      register.textContent = 'Registrate como ' + labels[role];
      register.href = '/auth/registro?role=' + (role === 'ENTIDAD' ? 'ENTIDAD' : 'DONANTE');
    }
  };
  tabs.querySelectorAll('[data-role]').forEach(button => button.addEventListener('click', () => update(button.dataset.role)));
  tabs.addEventListener('keydown', event => {
    if (!['ArrowLeft', 'ArrowRight'].includes(event.key)) return;
    event.preventDefault();
    const buttons = [...tabs.querySelectorAll('[data-role]')];
    const index = buttons.indexOf(document.activeElement);
    const next = buttons[(index + (event.key === 'ArrowRight' ? 1 : -1) + buttons.length) % buttons.length];
    update(next.dataset.role); next.focus();
  });
  update(form.querySelector('[name=role]').value);
  tabs.querySelectorAll('[data-role]').forEach(button => button.addEventListener('click', () => window.actualizarRegistro?.()));
});

// Registro. Donante: persona humana (nombre, apellido, DNI, nacimiento) o jurídica (razón social, CUIT). Entidad: siempre
// una organización, con razón social, dirección y contactos (lo que guarda el auth, ver ProfileProvisioner). Lo que no se
// ve queda deshabilitado: ni se valida ni se envía. Se llama al cambiar la persona y la pestaña de rol.
const registro = document.getElementById('registerForm');
let personaDonante = registro?.querySelector('[name=persona]')?.value || 'humana';
window.actualizarRegistro = () => {
  if (!registro) return;
  const donante = registro.querySelector('[name=role]').value === 'DONANTE';
  const persona = donante ? personaDonante : 'juridica';
  registro.querySelector('[name=persona]').value = persona;
  document.querySelectorAll('[data-persona]').forEach(tab => {
    tab.classList.toggle('active', tab.dataset.persona === persona);
    tab.setAttribute('aria-selected', String(tab.dataset.persona === persona));
  });
  document.querySelectorAll('[data-persona-panel]').forEach(panel => { panel.hidden = panel.dataset.personaPanel !== persona; });
  document.querySelectorAll('[data-solo-donante]').forEach(elemento => { elemento.hidden = !donante; });
  document.querySelectorAll('[data-solo-entidad]').forEach(elemento => { elemento.hidden = donante; });
  registro.querySelectorAll('[data-persona-panel] input, [data-persona-panel] select').forEach(campo => {
    campo.disabled = Boolean(campo.closest('[hidden]'));
  });
  if (fechaNacimientoRegistro?.disabled) validarFechaNacimiento();
};
const fechaNacimientoRegistro = registro?.querySelector('#fechaNacimiento');
const validarFechaNacimiento = () => {
  if (!fechaNacimientoRegistro) return true;
  const field = fechaNacimientoRegistro.closest('.form-field');
  const setError = mensaje => {
    let error = field?.querySelector('#fechaNacimiento-error');
    if (mensaje) {
      if (!error && field) {
        error = document.createElement('small');
        error.className = 'field-error';
        error.id = 'fechaNacimiento-error';
        field.append(error);
      }
      if (error) error.textContent = mensaje;
      fechaNacimientoRegistro.setAttribute('aria-invalid', 'true');
      return false;
    }
    error?.remove();
    fechaNacimientoRegistro.removeAttribute('aria-invalid');
    return true;
  };
  if (fechaNacimientoRegistro.disabled || !fechaNacimientoRegistro.value) return setError('');
  const partes = fechaNacimientoRegistro.value.split('-').map(Number);
  if (partes.length !== 3 || partes.some(Number.isNaN)) return setError('');
  const [anio, mes, dia] = partes;
  const ahora = new Date();
  const hoy = new Date(ahora.getFullYear(), ahora.getMonth(), ahora.getDate());
  const fecha = new Date(anio, mes - 1, dia);
  if (anio < 100) fecha.setFullYear(anio); // JS interpreta los años 0-99 como 1900+.
  const edadMinima = Number(fechaNacimientoRegistro.dataset.edadMinima) || 18;
  const edadMaxima = Number(fechaNacimientoRegistro.dataset.edadMaxima) || 120;
  const limiteMinimo = new Date(ahora.getFullYear() - edadMinima, ahora.getMonth(), ahora.getDate());
  const limiteMaximo = new Date(ahora.getFullYear() - edadMaxima, ahora.getMonth(), ahora.getDate());
  if (fecha > hoy) return setError('La fecha de nacimiento no puede ser posterior a hoy.');
  if (fecha > limiteMinimo) return setError('Tenés que ser mayor de ' + edadMinima + ' años para registrarte.');
  if (fecha < limiteMaximo) return setError('Ingresá una fecha de nacimiento válida: no puede superar los ' + edadMaxima + ' años.');
  return setError('');
};
if (fechaNacimientoRegistro) {
  fechaNacimientoRegistro.removeAttribute('max');
  fechaNacimientoRegistro.addEventListener('input', validarFechaNacimiento);
  fechaNacimientoRegistro.addEventListener('change', validarFechaNacimiento);
  registro.addEventListener('submit', event => {
    if (!validarFechaNacimiento()) {
      event.preventDefault();
      fechaNacimientoRegistro.focus();
    }
  });
}
document.querySelectorAll('[data-persona]').forEach(button => button.addEventListener('click', () => {
  personaDonante = button.dataset.persona;
  window.actualizarRegistro();
}));
window.actualizarRegistro();

const addContact = document.getElementById('addContact');
if (addContact) addContact.addEventListener('click', () => {
  const index = document.querySelectorAll('#contacts .contact-row').length;
  if (index >= 10) return;
  const template = document.getElementById('contactTemplate');
  const copy = template.content.cloneNode(true);
  copy.querySelector('[data-contact-type]').name = 'contacts[' + index + '].tipo';
  copy.querySelector('[data-contact-detail]').name = 'contacts[' + index + '].detalle';
  copy.querySelector('.contact-default').value = String(index);
  document.getElementById('contacts').append(copy);
});
document.addEventListener('change', event => {
  if (event.target.matches('.contact-default')) {
    document.querySelectorAll('.contact-default').forEach(radio => { radio.checked = radio === event.target; });
  }
});

const csv = document.getElementById('csvfile');
const drop = document.getElementById('csvDrop');
if (csv && drop) {
  const selection = document.getElementById('csvSelection');
  const describe = file => {
    selection.textContent = !file ? 'Seleccioná un archivo .csv'
      : /\.csv$/i.test(file.name) ? file.name + ' · Listo para importar' : 'El archivo debe tener extensión .csv';
  };
  const select = file => {
    if (!file) return;
    if (!/\.csv$/i.test(file.name)) { describe(file); return; }
    try {
      const transfer = new DataTransfer();
      transfer.items.add(file);
      csv.files = transfer.files;
    } catch (error) {
      // Si el navegador no permite asignar archivos, se conserva la selección nativa.
    }
    describe(file);
  };
  csv.addEventListener('change', () => describe(csv.files[0]));
  drop.addEventListener('dragover', event => { event.preventDefault(); drop.classList.add('dragging'); });
  drop.addEventListener('dragleave', () => drop.classList.remove('dragging'));
  drop.addEventListener('drop', event => {
    event.preventDefault();
    drop.classList.remove('dragging');
    select(event.dataTransfer.files[0]);
  });
  const form = document.getElementById('csvImportForm');
  form?.addEventListener('submit', event => {
    const file = csv.files[0];
    if (!file || !/\.csv$/i.test(file.name)) {
      event.preventDefault();
      selection.textContent = 'Seleccioná un archivo .csv';
      return;
    }
    const submit = document.getElementById('csvSubmit');
    if (submit) { submit.disabled = true; submit.textContent = 'Subiendo...'; }
  });
}

const csvStatus = document.getElementById('csvStatus');
if (csvStatus && csvStatus.dataset.jobId) {
  const jobId = csvStatus.dataset.jobId;
  const statusUrl = csvStatus.dataset.statusUrl || '/admin/importar-csv/' + encodeURIComponent(jobId);
  const progress = document.getElementById('csvProgress');
  const track = document.getElementById('csvProgressTrack');
  const title = document.getElementById('csvStatusTitle');
  const text = document.getElementById('csvStatusText');
  const result = document.getElementById('csvResult');
  const errors = document.getElementById('csvErrors');
  const errorList = document.getElementById('csvErrorList');
  let timer = null;

  const setNumber = (id, value) => {
    const element = document.getElementById(id);
    if (element) element.textContent = String(value ?? 0);
  };

  const render = job => {
    const total = Number(job.totalFilas) || 0;
    const leidas = Number(job.filasLeidas) || 0;
    const percent = total > 0 ? Math.min(100, Math.round(leidas * 100 / total))
      : job.estado === 'COMPLETADA' ? 100 : 0;
    if (progress) progress.style.width = percent + '%';
    if (track) track.setAttribute('aria-valuenow', String(percent));

    if (job.estado === 'COMPLETADA') {
      title.textContent = 'Importación completada';
      text.textContent = 'Se procesaron ' + (job.resultado ? job.resultado.procesados : leidas) + ' filas.';
    } else if (job.estado === 'FALLIDA') {
      title.textContent = 'No se pudo completar la importación';
      text.textContent = job.error || 'No se pudo completar la importación.';
    } else if (job.estado === 'EN_PROCESO') {
      title.textContent = 'Importación en curso';
      text.textContent = 'Procesando ' + leidas + ' de ' + total + ' filas...';
    } else {
      title.textContent = 'Importación en curso';
      text.textContent = 'La importación está en cola.';
    }

    if (job.resultado) {
      if (result) result.hidden = false;
      setNumber('csvProcesados', job.resultado.procesados);
      setNumber('csvCreados', job.resultado.creados);
      setNumber('csvActualizados', job.resultado.actualizados);
      setNumber('csvOmitidos', job.resultado.omitidos);
      if (errorList) {
        errorList.replaceChildren(...(job.resultado.errores || []).map(error => {
          const item = document.createElement('li');
          item.textContent = error;
          return item;
        }));
      }
      if (errors) errors.hidden = !(job.resultado.errores || []).length;
    } else {
      if (result) result.hidden = true;
      if (errors) errors.hidden = true;
    }
  };

  const schedule = delay => {
    window.clearTimeout(timer);
    timer = window.setTimeout(poll, delay);
  };

  const poll = async () => {
    try {
      const response = await fetch(statusUrl, {
        headers: { Accept: 'application/json' },
        credentials: 'same-origin'
      });
      if (!response.ok) throw new Error('HTTP ' + response.status);
      const job = await response.json();
      render(job);
      if (job.estado === 'EN_COLA' || job.estado === 'EN_PROCESO') schedule(2000);
    } catch (error) {
      if (text) text.textContent = 'No se pudo consultar el estado. Reintentando...';
      schedule(5000);
    }
  };

  poll();
}

document.querySelectorAll('[data-need-type]').forEach(button => button.addEventListener('click', () => {
  const select = document.getElementById('tipo');
  if (select) { select.value = button.dataset.needType; select.dispatchEvent(new Event('change')); }
}));
const needType = document.getElementById('tipo');
if (needType) {
  const update = () => {
    document.querySelectorAll('[data-need-type]').forEach(button => {
      button.classList.toggle('active', button.dataset.needType === needType.value);
      button.setAttribute('aria-selected', String(button.dataset.needType === needType.value));
    });
    const recurrente = needType.value === 'recurrente';
    document.querySelectorAll('[data-recurring]').forEach(element => { element.hidden = !recurrente; });
    document.querySelectorAll('[data-recurring-campo]').forEach(campo => {
      campo.disabled = !recurrente;
      campo.required = recurrente;
    });
  };
  needType.addEventListener('change', update); update();
}

const needCategory = document.getElementById('categoria');
const needSubcategory = document.getElementById('subcategoria');
if (needType && needCategory && needSubcategory && document.getElementById('lista-subcategorias')) {
  const clave = texto => (texto || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim().replace(/\s+/g, ' ').toLowerCase();
  const opciones = id => [...(document.getElementById(id)?.options || [])];
  const buscar = (id, valor) => opciones(id).find(opcion => clave(opcion.value) === clave(valor));
  const perecedera = document.getElementById('perecedera');
  const filtrada = document.createElement('datalist');
  filtrada.id = 'lista-subcategorias-necesidad';
  needSubcategory.after(filtrada);

  const sincronizarSubcategorias = cambio => {
    const valorCategoria = needCategory.value.trim();
    const conocida = valorCategoria ? buscar('lista-categorias', valorCategoria) : null;
    if (conocida) {
      filtrada.replaceChildren(...opciones('lista-subcategorias')
        .filter(opcion => clave(opcion.dataset.categoria) === clave(conocida.value))
        .map(opcion => opcion.cloneNode(true)));
      needSubcategory.setAttribute('list', filtrada.id);
    } else if (valorCategoria) {
      filtrada.replaceChildren();
      needSubcategory.setAttribute('list', filtrada.id);
    } else {
      needSubcategory.setAttribute('list', 'lista-subcategorias');
    }
    if (perecedera && cambio === needSubcategory) {
      const sub = buscar('lista-subcategorias', needSubcategory.value);
      if (sub) perecedera.checked = sub.dataset.perecedera === 'true';
    }
  };

  ['input', 'change'].forEach(evento => {
    needCategory.addEventListener(evento, () => sincronizarSubcategorias(needCategory));
    needSubcategory.addEventListener(evento, () => sincronizarSubcategorias(needSubcategory));
  });
  sincronizarSubcategorias(null);
}

const donorType = document.getElementById('tipoDonante');
if (donorType) {
  const sync = () => {
    document.querySelectorAll('[data-donor-type]').forEach(button => {
      button.classList.toggle('active', button.dataset.donorType === donorType.value);
      button.setAttribute('aria-pressed', String(button.dataset.donorType === donorType.value));
    });
    // Los campos de la persona humana (apellido, nacimiento, género) no aplican a una jurídica, y viceversa.
    document.querySelectorAll('[data-solo-tipo]:not(option)').forEach(grupo => {
      const aplica = grupo.dataset.soloTipo === donorType.value;
      grupo.classList.toggle('no-aplica', !aplica);
      grupo.querySelectorAll('input, select').forEach(campo => { campo.disabled = !aplica; });
    });
    // Persona humana: DNI o CUIL. Persona jurídica: CUIT (el campo se rotula así).
    const tipoDocumento = document.getElementById('tipoDocumento');
    if (tipoDocumento) {
      [...tipoDocumento.options].forEach(opcion => {
        const aplica = !opcion.dataset.soloTipo || opcion.dataset.soloTipo === donorType.value;
        opcion.disabled = !aplica;
        opcion.hidden = !aplica;
      });
      if (tipoDocumento.selectedOptions[0] && tipoDocumento.selectedOptions[0].disabled) {
        tipoDocumento.value = [...tipoDocumento.options].find(opcion => !opcion.disabled).value;
      }
    }
    const juridica = donorType.value === 'JURIDICO';
    const rotulo = (campo, texto) => {
      const label = document.querySelector('label[for=' + campo + ']');
      const destino = label && (label.querySelector('.label-texto') || label);
      if (destino) destino.textContent = texto;
    };
    rotulo('documento', juridica ? 'CUIT' : 'Documento');
    rotulo('nombreRazonSocial', juridica ? 'Razón social' : 'Nombre');
  };
  document.querySelectorAll('[data-donor-type]').forEach(button => button.addEventListener('click', () => {
    donorType.value = button.dataset.donorType; sync();
  }));
  donorType.addEventListener('change', sync); sync();
}
const addGood = document.getElementById('addGood');
if (addGood) addGood.addEventListener('click', () => {
  const goods = document.getElementById('goods');
  const index = goods.querySelectorAll('[data-bien]').length;
  if (index >= 50) return;
  const row = goods.querySelector('[data-bien]').cloneNode(true);
  row.querySelectorAll('[id],[for],[name],[aria-describedby]').forEach(element => {
    ['id', 'for', 'name', 'aria-describedby'].forEach(attr => {
      if (element.hasAttribute(attr)) element.setAttribute(attr, element.getAttribute(attr)
        .replace(/bienes\[\d+\]/g, 'bienes[' + index + ']')
        .replace(/bienes\d+/g, 'bienes' + index)
        .replace(/bien-\d+-/g, 'bien-' + index + '-'));
    });
  });
  row.querySelectorAll('input').forEach(input => {
    if (input.type === 'checkbox') input.checked = false;
    else if (input.type !== 'hidden') input.value = input.name.endsWith('.unidadMedida') ? 'unidades' : '';
    input.removeAttribute('aria-invalid');
  });
  row.querySelectorAll('.field-error').forEach(error => error.remove());
  // La lista filtrada de subcategorías es de la fila original: la nueva arranca con la general.
  row.querySelectorAll('datalist').forEach(lista => lista.remove());
  const subcategoria = row.querySelector('[data-bien-subcategoria]');
  if (subcategoria) subcategoria.setAttribute('list', 'lista-subcategorias');
  goods.append(row);
  if (window.sincronizarBien) window.sincronizarBien(row);
  row.querySelector('input').focus();
  addGood.disabled = index + 1 >= 50;
});

const donorSearch = document.querySelector('[data-donor-search]');
const donorResults = document.querySelector('[data-donor-results]');
if (donorSearch && donorResults) {
  const donorId = document.querySelector('[data-donor-id]');
  const status = document.querySelector('[data-donor-search-status]');
  let timer = null;
  let request = 0;
  let donors = [];
  let active = -1;
  const close = () => {
    donorResults.hidden = true;
    donorSearch.setAttribute('aria-expanded', 'false');
    donorSearch.removeAttribute('aria-activedescendant');
    active = -1;
  };
  const showMessage = message => {
    donors = [];
    active = -1;
    donorResults.replaceChildren();
    const item = document.createElement('li');
    item.className = 'donor-results-message';
    item.textContent = message;
    donorResults.append(item);
    donorResults.hidden = false;
    donorSearch.setAttribute('aria-expanded', 'true');
  };
  const setActive = index => {
    active = index;
    [...donorResults.querySelectorAll('[role=option]')].forEach((option, optionIndex) => {
      const selected = optionIndex === active;
      option.classList.toggle('active', selected);
      option.setAttribute('aria-selected', String(selected));
      if (selected) donorSearch.setAttribute('aria-activedescendant', option.id);
    });
    if (active < 0) donorSearch.removeAttribute('aria-activedescendant');
  };
  const select = donor => {
    donorId.value = donor.id;
    donorSearch.value = donor.nombreRazonSocial;
    if (status) status.textContent = 'Donante seleccionado: ' + donor.nombreRazonSocial + '.';
    close();
  };
  const showResults = page => {
    donors = page.donantes || [];
    donorResults.replaceChildren();
    if (!donors.length) {
      showMessage('No se encontraron donantes.');
      if (status) status.textContent = 'No se encontraron donantes.';
      return;
    }
    donors.forEach((donor, index) => {
      const option = document.createElement('li');
      option.id = 'donante-resultado-' + index;
      option.className = 'donor-result';
      option.setAttribute('role', 'option');
      option.setAttribute('aria-selected', 'false');
      const name = document.createElement('span');
      name.className = 'donor-result-name';
      name.textContent = donor.nombreRazonSocial;
      const type = document.createElement('span');
      type.className = 'donor-result-type';
      const documentText = donor.tipoDocumento && donor.documento != null
        ? donor.tipoDocumento + ' ' + new Intl.NumberFormat('es-AR').format(donor.documento) : 'Documento no informado';
      type.textContent = documentText + ' · '
        + (donor.tipoDonante === 'JURIDICO' ? 'Persona jurídica' : 'Persona humana');
      option.append(name, type);
      option.addEventListener('mousedown', event => event.preventDefault());
      option.addEventListener('click', () => select(donor));
      donorResults.append(option);
    });
    donorResults.hidden = false;
    donorSearch.setAttribute('aria-expanded', 'true');
    if (status) status.textContent = page.hayMas
      ? 'Mostrando los primeros 20 resultados.' : donors.length + ' resultados disponibles.';
  };
  donorSearch.addEventListener('input', () => {
    window.clearTimeout(timer);
    const texto = donorSearch.value.trim();
    const current = ++request;
    donorId.value = '';
    if (texto.length < 3) {
      close();
      if (status) status.textContent = 'Ingresá al menos 3 caracteres para buscar por nombre, documento o correo.';
      return;
    }
    timer = window.setTimeout(async () => {
      showMessage('Buscando donantes...');
      if (status) status.textContent = 'Buscando donantes...';
      try {
        const response = await fetch(donorSearch.dataset.url + '?texto=' + encodeURIComponent(texto), {
          headers: { Accept: 'application/json' }, credentials: 'same-origin'
        });
        if (!response.ok) throw new Error('HTTP ' + response.status);
        const page = await response.json();
        if (current !== request) return;
        showResults(page);
      } catch (error) {
        if (current === request) {
          showMessage('No se pudo buscar donantes.');
          if (status) status.textContent = 'No se pudo buscar donantes.';
        }
      }
    }, 250);
  });
  donorSearch.addEventListener('keydown', event => {
    if (!donors.length || donorResults.hidden) {
      if (event.key === 'Escape') close();
      return;
    }
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      const direction = event.key === 'ArrowDown' ? 1 : -1;
      setActive((active + direction + donors.length) % donors.length);
    } else if (event.key === 'Enter' && active >= 0) {
      event.preventDefault();
      select(donors[active]);
    } else if (event.key === 'Escape') {
      close();
    }
  });
  donorSearch.addEventListener('blur', () => window.setTimeout(close, 150));
  document.addEventListener('mousedown', event => {
    if (!event.target.closest('.donor-combobox')) close();
  });
}

// Carga de donación: cada bien se ajusta a lo que el catálogo sabe de su categoría y subcategoría.
// - "Bien usado" solo en las categorías donde importa el estado (o en una categoría nueva, que no se conoce).
// - Las subcategorías sugeridas son las de la categoría elegida.
// - Al elegir una subcategoría conocida se marca si es perecedera; el vencimiento se habilita solo si lo es.
const goodsList = document.getElementById('goods');
if (goodsList) {
  const clave = texto => (texto || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim().replace(/\s+/g, ' ').toLowerCase();
  const opciones = id => [...(document.getElementById(id)?.options || [])];
  const buscar = (id, valor) => opciones(id).find(opcion => clave(opcion.value) === clave(valor));
  let listas = 0;
  const sincronizar = (row, cambio) => {
    const categoria = row.querySelector('[data-bien-categoria]');
    const subcategoria = row.querySelector('[data-bien-subcategoria]');
    const usado = row.querySelector('[data-bien-usado]');
    const perecedera = row.querySelector('[data-bien-perecedera]');
    const vencimiento = row.querySelector('[data-bien-vencimiento]');
    const conocida = categoria ? buscar('lista-categorias', categoria.value) : null;
    if (usado) {
      const aplica = !conocida || conocida.dataset.sabeEstado === 'true';
      usado.hidden = !aplica;
      if (!aplica) usado.querySelector('input').checked = false;
    }
    if (subcategoria) {
      let lista = row.querySelector('datalist');
      if (conocida) {
        if (!lista) {
          lista = document.createElement('datalist');
          lista.id = 'lista-subcategorias-fila-' + (++listas);
          row.append(lista);
        }
        lista.replaceChildren(...opciones('lista-subcategorias')
          .filter(opcion => clave(opcion.dataset.categoria) === clave(conocida.value))
          .map(opcion => opcion.cloneNode(true)));
        subcategoria.setAttribute('list', lista.id);
      } else {
        subcategoria.setAttribute('list', 'lista-subcategorias');
      }
      const sub = buscar('lista-subcategorias', subcategoria.value);
      if (sub && perecedera && cambio === subcategoria) perecedera.checked = sub.dataset.perecedera === 'true';
    }
    if (perecedera && vencimiento) {
      vencimiento.disabled = !perecedera.checked;
      vencimiento.required = perecedera.checked;
      if (!perecedera.checked) vencimiento.value = '';
    }
  };
  window.sincronizarBien = sincronizar;
  ['input', 'change'].forEach(evento => goodsList.addEventListener(evento, event => {
    const row = event.target.closest('[data-bien]');
    if (row) sincronizar(row, event.target);
  }));
  goodsList.querySelectorAll('[data-bien]').forEach(row => sincronizar(row, null));
}
