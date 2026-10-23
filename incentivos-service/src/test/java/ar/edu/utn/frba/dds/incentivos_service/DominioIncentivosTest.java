package ar.edu.utn.frba.dds.incentivos_service;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.*;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.*;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.*;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DominioIncentivosTest {

	// ============================================================
	// MISIONES: calculo de progreso
	// ============================================================

	@Test
	@DisplayName("la mision Racha cuenta el mes actual y el anterior si son consecutivos")
	void rachaCuentaMesesConsecutivos() {
		Mision racha = new MisionRacha("racha", 3, 1, CategoriaDonante.COLABORADOR, null, null);

		List<ResumenDonacion> historial = new ArrayList<>(List.of(
				exitosa(LocalDate.now()),
				exitosa(LocalDate.now().minusMonths(1))
		));

		assertEquals(2, racha.calcularProgreso(historial), "deberia contar el mes actual y el anterior");
	}

	@Test
	@DisplayName("la mision Racha se reinicia a 0 si hay un mes sin donar en el medio")
	void rachaSePierdeConHueco() {
		Mision racha = new MisionRacha("racha", 3, 1, CategoriaDonante.COLABORADOR, null, null);

		List<ResumenDonacion> historial = new ArrayList<>(List.of(
				exitosa(LocalDate.now().minusMonths(3)),
				exitosa(LocalDate.now().minusMonths(4))
		));

		assertEquals(0, racha.calcularProgreso(historial), "la racha deberia perderse si paso un mes sin donar");
	}

	@Test
	@DisplayName("la mision Completitud cuenta la cantidad de categorias distintas donadas")
	void completitudCuentaCategoriasDistintas() {
		Mision completitud = new MisionCompletitud("completitud", 3, 1, CategoriaDonante.COLABORADOR, null, null);

		List<ResumenDonacion> historial = new ArrayList<>(List.of(
				resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "alimentos", "e"),
				resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "alimentos", "e"),
				resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "ropa", "e")
		));

		assertEquals(2, completitud.calcularProgreso(historial), "alimentos y ropa son dos categorias distintas");
	}

	@Test
	@DisplayName("la mision Habil Donador toma la cantidad de bienes de la donacion mas grande")
	void habilDonadorTomaMaximoDeBienes() {
		Mision habil = new MisionHabilDonador("habil", 50, 1, CategoriaDonante.COLABORADOR, null, null);

		List<ResumenDonacion> historial = new ArrayList<>(List.of(
				resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 20, "c", "e"),
				resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 60, "c", "e"),
				resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 30, "c", "e")
		));

		assertEquals(60, habil.calcularProgreso(historial), "deberia quedarse con la donacion de mas bienes");
	}

	@Test
	@DisplayName("la mision Donaciones Exitosas cuenta solo las donaciones que llegaron a ENTREGADA")
	void exitosasCuentaSoloEntregadas() {
		Mision exitosas = new MisionDonacionesExitosas("exitosas", 5, 1, CategoriaDonante.COLABORADOR, null, null);

		List<ResumenDonacion> historial = new ArrayList<>(List.of(
				resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "c", "e"),
				resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "c", "e"),
				resumen(LocalDate.now(), EstadoDonacion.EN_DEPOSITO, 1, "c", "e")
		));

		assertEquals(2, exitosas.calcularProgreso(historial), "solo cuentan las recibidas exitosamente");
	}

	// ============================================================
	// PROGRESO MISION
	// ============================================================

	@Test
	@DisplayName("actualizar el progreso guarda el avance y marca la mision completada al alcanzar el objetivo")
	void actualizarGuardaProgresoYMarcaCompletada() {
		Mision mision = new MisionDonacionesExitosas("m", 2, 1, CategoriaDonante.COLABORADOR, null, null);
		ProgresoMision progreso = new ProgresoMision(mision, 0, true, false, null);

		List<ResumenDonacion> historial = new ArrayList<>();
		historial.add(exitosa(LocalDate.now()));
		assertFalse(progreso.actualizar(historial));
		assertEquals(1, progreso.getProgresoActual());
		assertFalse(progreso.isCompletada());
		assertNull(progreso.getFechaCumplimiento(), "sin completar no hay fecha");

		historial.add(exitosa(LocalDate.now()));
		assertTrue(progreso.actualizar(historial));
		assertTrue(progreso.isCompletada());
		assertNotNull(progreso.getFechaCumplimiento(), "al completar debe registrar la fecha");
	}

	@Test
	@DisplayName("desbloquear un progreso lo pasa de bloqueado a desbloqueado")
	void desbloquearCambiaEstado() {
		Mision mision = new MisionDonacionesExitosas("m", 2, 1, CategoriaDonante.COLABORADOR, null, null);
		ProgresoMision progreso = new ProgresoMision(mision, 0, false, false, null);

		assertFalse(progreso.isDesbloqueada());
		progreso.desbloquear();
		assertTrue(progreso.isDesbloqueada());
	}

	@Test
	@DisplayName("un progreso bloqueado no actualiza su avance aunque haya actividad nueva")
	void bloqueadaNoActualiza() {
		Mision mision = new MisionDonacionesExitosas("m", 2, 1, CategoriaDonante.COLABORADOR, null, null);
		ProgresoMision progreso = new ProgresoMision(mision, 0, false, false, null);

		List<ResumenDonacion> historial = new ArrayList<>(List.of(
				exitosa(LocalDate.now()), exitosa(LocalDate.now())
		));
		assertFalse(progreso.actualizar(historial));
		assertEquals(0, progreso.getProgresoActual(), "bloqueada no actualiza progresoActual");
	}

	@Test
	@DisplayName("distanciaRestante es la resta entre el objetivo y el progreso actual")
	void distanciaRestanteEsObjetivoMenosProgreso() {
		Mision mision = new MisionDonacionesExitosas("m", 5, 1, CategoriaDonante.COLABORADOR, null, null);
		ProgresoMision progreso = new ProgresoMision(mision, 2, true, false, null);

		assertEquals(3, progreso.distanciaRestante(), "5 - 2 = 3");
	}

	@Test
	@DisplayName("reiniciar vuelve el progreso a 0 solo si la mision no esta completada")
	void reiniciarRespetaCompletada() {
		Mision m1 = new MisionDonacionesExitosas("m1", 5, 1, CategoriaDonante.COLABORADOR, null, null);
		ProgresoMision p1 = new ProgresoMision(m1, 3, true, false, null);
		p1.reiniciar();
		assertEquals(0, p1.getProgresoActual(), "no completada se reinicia a 0");

		Mision m2 = new MisionDonacionesExitosas("m2", 1, 1, CategoriaDonante.COLABORADOR, null, null);
		ProgresoMision p2 = new ProgresoMision(m2, 1, true, true, LocalDate.now());
		p2.reiniciar();
		assertEquals(1, p2.getProgresoActual(), "completada no se reinicia");
		assertTrue(p2.isCompletada());
	}

	@Test
	@DisplayName("una mision ya completada no vuelve a actualizar su progreso")
	void completadaNoSeActualiza() {
		Mision mision = new MisionDonacionesExitosas("m", 1, 1, CategoriaDonante.COLABORADOR, null, null);
		ProgresoMision progreso = new ProgresoMision(mision, 1, true, true, LocalDate.now());

		List<ResumenDonacion> historial = new ArrayList<>(List.of(
				exitosa(LocalDate.now()), exitosa(LocalDate.now()), exitosa(LocalDate.now())
		));
		assertFalse(progreso.actualizar(historial));
		assertEquals(1, progreso.getProgresoActual(), "completada no cambia su progreso");
	}

	// ============================================================
	// METRICAS DONANTE
	// ============================================================

	@Test
	@DisplayName("MetricasDonante suma el total de donaciones y no duplica organizaciones ayudadas repetidas")
	void metricasSumanYNoDuplicanOrganizaciones() {
		MetricasDonante metricas = new MetricasDonante();

		metricas.actualizarConDonacion(resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "c", "Cruz Roja"));
		metricas.actualizarConDonacion(resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "c", "Cruz Roja"));
		metricas.actualizarConDonacion(resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "c", "Caritas"));

		assertEquals(3, metricas.getTotalHistoricoDonaciones(), "deberia contar todas las donaciones");
		assertEquals(2, metricas.getTotalOrganizacionesAyudadas(), "no deberia contar dos veces la misma entidad");

		metricas.actualizarPosicionRanking(7);
		assertEquals(7, metricas.getPosicionRankingActivos(), "deberia guardar la posicion recibida");
	}

	// ============================================================
	// CATEGORIA DONANTE
	// ============================================================

	@Test
	@DisplayName("CategoriaDonante avanza de Colaborador a Sostenedor a Transformador y no pasa de ahi")
	void categoriaAvanzaYSeDetiene() {
		assertEquals(CategoriaDonante.SOSTENEDOR,    CategoriaDonante.COLABORADOR.siguiente());
		assertEquals(CategoriaDonante.TRANSFORMADOR, CategoriaDonante.SOSTENEDOR.siguiente());
		assertEquals(CategoriaDonante.TRANSFORMADOR, CategoriaDonante.TRANSFORMADOR.siguiente(),
				"no avanza mas alla de TRANSFORMADOR");
	}

	// ============================================================
	// PERFIL INCENTIVOS DONANTE
	// ============================================================

	@Test
	@DisplayName("completar una mision otorga la insignia y la deja pendiente de difundir; se publica una sola vez")
	void completarOtorgaYPublicaInsignia() {
		PublicadorEspia espia = new PublicadorEspia();
		Insignia insignia = new Insignia("Medalla", "Felicitaciones", "base.png", new GeneradorImagenFake(), espia);

		Mision mision = new MisionDonacionesExitosas("exitosas", 2, 1, CategoriaDonante.COLABORADOR, insignia, null);
		ProgresoMision progreso = new ProgresoMision(mision, 0, true, false, null);
		PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(1L, "juan", new ArrayList<>(List.of(progreso)));

		perfil.actualizarConDonacion(exitosa(LocalDate.now()));
		assertFalse(progreso.isCompletada(), "con una donacion no deberia completarse");

		perfil.actualizarConDonacion(exitosa(LocalDate.now()));
		assertTrue(progreso.isCompletada());
		assertEquals(1, perfil.getInsigniasObtenidas().size(), "deberia haberse otorgado una insignia");
		// Completarla no publica: el perfil se recalcula seguido y publicaría cada vez.
		assertFalse(espia.publicado, "la difusion no ocurre al completar");
		assertTrue(perfil.getInsigniasObtenidas().get(0).pendienteDePublicar());

		perfil.publicarInsigniasPendientes(LocalDate.now());
		assertTrue(espia.publicado, "deberia dispararse la publicacion");
		assertEquals("juan", espia.nombreUsuario, "deberia mencionar al usuario");
		assertFalse(perfil.getInsigniasObtenidas().get(0).pendienteDePublicar());

		espia.publicado = false;
		perfil.publicarInsigniasPendientes(LocalDate.now());
		assertFalse(espia.publicado, "una insignia ya difundida no se vuelve a publicar");
	}

	@Test
	@DisplayName("completar una mision desbloquea la siguiente mision de la cadena")
	void completarDesbloqueaSiguiente() {
		Insignia insignia = new Insignia("m", "t", "b", new GeneradorImagenFake(), new PublicadorEspia());

		Mision m2 = new MisionDonacionesExitosas("m2", 1, 2, CategoriaDonante.COLABORADOR, insignia, null);
		Mision m1 = new MisionDonacionesExitosas("m1", 1, 1, CategoriaDonante.COLABORADOR, insignia, m2);

		ProgresoMision p1 = new ProgresoMision(m1, 0, true, false, null);
		ProgresoMision p2 = new ProgresoMision(m2, 0, false, false, null);
		PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(1L, "juan", new ArrayList<>(List.of(p1, p2)));

		assertFalse(p2.isDesbloqueada(), "la segunda mision deberia arrancar bloqueada");

		perfil.actualizarConDonacion(exitosa(LocalDate.now()));

		assertTrue(p1.isCompletada(), "la primera deberia completarse");
		assertTrue(p2.isDesbloqueada(), "completar la primera deberia desbloquear la segunda");
	}

	@Test
	@DisplayName("completar todas las misiones de una categoria hace subir de categoria al donante")
	void subeDeCategoria() {
		Insignia insignia = new Insignia("m", "t", "b", new GeneradorImagenFake(), new PublicadorEspia());
		Mision mision = new MisionDonacionesExitosas("unica de colaborador", 1, 1, CategoriaDonante.COLABORADOR, insignia, null);
		ProgresoMision progreso = new ProgresoMision(mision, 0, true, false, null);
		PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(1L, "juan", new ArrayList<>(List.of(progreso)));

		assertEquals(CategoriaDonante.COLABORADOR, perfil.getCategoriaActual());

		perfil.actualizarConDonacion(exitosa(LocalDate.now()));

		assertEquals(CategoriaDonante.SOSTENEDOR, perfil.getCategoriaActual(),
				"al completar todas las de COLABORADOR deberia subir a SOSTENEDOR");
	}

	@Test
	@DisplayName("obtenerMisionActual elige la mision desbloqueada de menor orden secuencial")
	void obtenerMisionActualPorOrden() {
		Mision m1 = new MisionDonacionesExitosas("m1", 5, 1, CategoriaDonante.COLABORADOR, null, null);
		Mision m2 = new MisionDonacionesExitosas("m2", 5, 2, CategoriaDonante.COLABORADOR, null, null);

		ProgresoMision p1 = new ProgresoMision(m1, 0, true, false, null);
		ProgresoMision p2 = new ProgresoMision(m2, 0, true, false, null);

		// lista intencionalmente desordenada para verificar que ordena por ordenSecuencial
		PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(1L, "juan", new ArrayList<>(List.of(p2, p1)));

		assertSame(m1, perfil.obtenerMisionActual().getMision(), "deberia elegir la de menor orden secuencial");
	}

	// ============================================================
	// INSIGNIA / INSIGNIA OBTENIDA
	// ============================================================

	@Test
	@DisplayName("publicar una insignia usa el generador de imagen y el publicador configurados")
	void publicarUsaColaboradores() {
		PublicadorEspia espia = new PublicadorEspia();
		Insignia insignia = new Insignia("Medalla", "Felicitaciones", "base.png", new GeneradorImagenFake(), espia);

		insignia.publicar("ana");

		assertTrue(espia.publicado);
		assertEquals("ana", espia.nombreUsuario);
		assertEquals("imagen-generada", espia.imagen);
		assertEquals("Felicitaciones", espia.texto);
		assertNotNull(insignia.getFechaPublicacion(), "deberia registrar la fecha de publicacion");
	}

	@Test
	@DisplayName("una insignia obtenida arranca oculta y se puede mostrar u ocultar")
	void insigniaObtenidaVisibilidad() {
		Insignia insignia = new Insignia("m", "t", "b", new GeneradorImagenFake(), new PublicadorEspia());
		InsigniaObtenida obtenida = new InsigniaObtenida(insignia);

		assertFalse(obtenida.isVisibleEnPerfil(), "arranca oculta");
		obtenida.hacerVisible();
		assertTrue(obtenida.isVisibleEnPerfil());
		obtenida.ocultar();
		assertFalse(obtenida.isVisibleEnPerfil());
		assertSame(insignia, obtenida.getInsignia());
		assertNotNull(obtenida.getFechaObtencion());
	}

	// ============================================================
	// RANKING MENSUAL
	// ============================================================

	@Test
	@DisplayName("el ranking mensual ordena por misiones cumplidas, arma el top 3 y actualiza la posicion de cada donante")
	void rankingOrdenaYArmaTop3() {
		PerfilIncentivosDonante ana  = perfilConMisionesCumplidas("ana", 3);
		PerfilIncentivosDonante beto = perfilConMisionesCumplidas("beto", 5);
		PerfilIncentivosDonante caro = perfilConMisionesCumplidas("caro", 1);
		PerfilIncentivosDonante dani = perfilConMisionesCumplidas("dani", 4);

		RankingMensualDonantes ranking = new RankingMensualDonantes(LocalDate.now());
		for (PerfilIncentivosDonante p : List.of(ana, beto, caro, dani)) {
			ranking.agregarEntrada(new EntradaRankingMensual(p, YearMonth.now()));
		}

		ranking.cerrarPeriodo();
		List<EntradaRankingMensual> top3 = ranking.obtenerTop3();

		assertEquals(3, top3.size());
		assertSame(beto, top3.get(0).getPerfil(), "beto (5) deberia ser primero");
		assertSame(dani, top3.get(1).getPerfil(), "dani (4) deberia ser segundo");
		assertSame(ana,  top3.get(2).getPerfil(), "ana (3) deberia ser tercero");
		assertEquals(1, top3.get(0).getPosicion());
		assertEquals(1, beto.getMetricas().getPosicionRankingActivos());
	}

	// ============================================================
	// METRICAS GLOBALES
	// ============================================================

	@Test
	@DisplayName("MetricasGlobales agrega el total de donaciones y las donaciones por periodo de todos los perfiles")
	void globalesAgreganSistema() {
		PerfilIncentivosDonante ana  = new PerfilIncentivosDonante(1L, "ana",  new ArrayList<>());
		PerfilIncentivosDonante beto = new PerfilIncentivosDonante(2L, "beto", new ArrayList<>());

		ana.getMetricas().actualizarConDonacion(resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "c", "A"));
		ana.getMetricas().actualizarConDonacion(resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "c", "A"));
		beto.getMetricas().actualizarConDonacion(resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "c", "B"));

		inyectarActividad(ana,  LocalDate.now(), 5, 0);
		inyectarActividad(beto, LocalDate.now(), 2, 0);

		MetricasGlobales globales = new MetricasGlobales(new ArrayList<>(List.of(ana, beto)));

		assertEquals(3, globales.totalDonacionesSistema());

		Map<YearMonth, Integer> porPeriodo = globales.donacionesPorPeriodo();
		assertEquals(7, porPeriodo.get(YearMonth.now()));
	}

	// ============================================================
	// FAKES
	// ============================================================

	static class GeneradorImagenFake implements GeneradorImagen {
		@Override
		public String generar(String textoDescriptivo, String imagenBase) {
			return "imagen-generada";
		}
	}

	static class PublicadorEspia implements Publicador {
		boolean publicado = false;
		String texto;
		String imagen;
		String nombreUsuario;

		@Override
		public void publicar(String texto, String imagen, String nombreUsuario) {
			this.publicado     = true;
			this.texto         = texto;
			this.imagen        = imagen;
			this.nombreUsuario = nombreUsuario;
		}
	}

	// ============================================================
	// HELPERS
	// ============================================================

	private ResumenDonacion exitosa(LocalDate fecha) {
		return resumen(fecha, EstadoDonacion.ENTREGADA, 1, "categoria", "entidad");
	}

	private ResumenDonacion resumen(LocalDate fecha, EstadoDonacion estado, int bienes, String categoria, String entidad) {
		try {
			for (Constructor<?> ctor : ResumenDonacion.class.getDeclaredConstructors()) {
				if (ctor.getParameterCount() == 5) {
					ctor.setAccessible(true);
					return (ResumenDonacion) ctor.newInstance(fecha, estado, bienes, categoria, entidad);
				}
			}
			throw new RuntimeException("No se encontro constructor de 5 parametros en ResumenDonacion");
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("No se pudo construir ResumenDonacion", e);
		}
	}

	private PerfilIncentivosDonante perfilConMisionesCumplidas(String nombre, int cantidad) {
		PerfilIncentivosDonante perfil = new PerfilIncentivosDonante((long) nombre.hashCode(), nombre, new ArrayList<>());
		inyectarActividad(perfil, LocalDate.now(), 0, cantidad);
		return perfil;
	}

	private void inyectarActividad(PerfilIncentivosDonante perfil, LocalDate periodo, int donaciones, int misiones) {
		ActividadMensual actividad = new ActividadMensual(periodo);
		for (int i = 0; i < donaciones; i++) actividad.registrarDonacion();
		for (int i = 0; i < misiones; i++) actividad.registrarMisionCumplida();
		setField(perfil, "actividadesMensuales", new ArrayList<>(List.of(actividad)));
	}

	private void setField(Object target, String fieldName, Object value) {
		Class<?> clazz = target.getClass();
		while (clazz != null) {
			try {
				Field field = clazz.getDeclaredField(fieldName);
				field.setAccessible(true);
				field.set(target, value);
				return;
			} catch (NoSuchFieldException e) {
				clazz = clazz.getSuperclass();
			} catch (IllegalAccessException e) {
				throw new RuntimeException("No se pudo setear el campo " + fieldName, e);
			}
		}
		throw new RuntimeException("Campo no encontrado en la jerarquia: " + fieldName);
	}
}
