package mx.com.ferbo.business.registro;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import mx.com.ferbo.business.dianolaboral.DiasNoLaboralesBL;
import mx.com.ferbo.business.empleado.EmpleadoBL;
import mx.com.ferbo.business.incidencia.SolicitudPermisoBL;
import mx.com.ferbo.dao.n.EstatusRegistroDAO;
import mx.com.ferbo.dao.n.RegistroDAO;
import mx.com.ferbo.dao.n.RegistroVacacionesDAO;
import mx.com.ferbo.model.CatEstatusRegistro;
import mx.com.ferbo.model.DetDiaPermiso;
import mx.com.ferbo.model.DetEmpleado;
import mx.com.ferbo.model.DetEmpleadoConfiguracion;
import mx.com.ferbo.model.DetIncidencia;
import mx.com.ferbo.model.DetRegistro;
import mx.com.ferbo.model.DetRegistroIncapacidad;
import mx.com.ferbo.model.DetRegistroVacaciones;
import mx.com.ferbo.model.InfDatoEmpresa;
import mx.com.ferbo.model.imss.DetIncapacidad;
import mx.com.ferbo.util.DateUtil;
import mx.com.ferbo.util.SGPException;

/**
 *
 * @author alberto
 */
public class RegistroBL implements Serializable
{
    private static final long serialVersionUID = 1L;
    private static final Logger log = LogManager.getLogger(RegistroBL.class);
    
    private static final String VACACIONES = "V";
    private static final String PERMISO = "P";
    
    public static synchronized Optional<DetRegistro> buscar(Integer idEmpleado, Date fecha) {
    	Optional<DetRegistro> optional = null;
    	DetRegistro registro = null;
    	RegistroDAO registroDAO = null;
    	
    	Date inicio = null;
        Date fin = null;
    	
    	try {
    		inicio = new Date(fecha.getTime());
        	fin = new Date(fecha.getTime());
        	
        	DateUtil.setTime(inicio, 0, 0, 0, 0);
        	DateUtil.setTime(fin, 23, 59, 59, 999);
    		
    		registroDAO = new RegistroDAO();
    		registro = registroDAO.buscarPorEmpleadoFechaEntrada(idEmpleado, inicio, fin);
    		
    		optional = Optional.of(registro);
    	} catch(Exception ex) {
    		optional = Optional.empty();
    	}
    	
    	return optional;
    }
    
    public void guardar(DetRegistro registro)
    throws SGPException {
    	DetRegistro existe = null;
    	RegistroDAO registroDAO = new RegistroDAO();
    	
    	Date fechaInicio = new Date(registro.getFecha().getTime());
    	Date fechaFin    = new Date(registro.getFecha().getTime());
    	
    	DateUtil.setTime(fechaInicio, 0, 0, 0, 0);
    	DateUtil.setTime(fechaFin, 23, 59, 59, 999);
    	
    	
    	existe = registroDAO.buscarPorEmpleadoFechaEntrada(registro.getEmpleado().getIdEmpleado(), fechaInicio, fechaFin);
    	
    	if(existe == null) {
    		registroDAO.guardar(registro);
    		return;
    	}
    	
		throw new SGPException("El registro ya existe. No es posible agregar uno nuevo.");
    }
    
	/**
	 * Valida las fechas de solicitud permiso en registro de asistencia de un empleado
	 */
	public boolean validarFechasVacaciones(DetEmpleado empleado, Date fechaInicial, Date fechaFinal) {
		boolean existenVacaciones = false;
		InfDatoEmpresa empleadoEmpresa = empleado.getDatoEmpresa();
		Integer horaEntrada = DateUtil.getHora(empleadoEmpresa.getHoraEntrada());
		RegistroDAO registroDAO = new RegistroDAO();
		List<DetRegistro> registro = null;

		Date fechaInicialEntrada = DateUtil.getDate(DateUtil.getAnio(fechaInicial), DateUtil.getMes(fechaInicial),
				DateUtil.getDia(fechaInicial), horaEntrada, 0, 0);
		Date fechaFinEntrada = DateUtil.getDate(DateUtil.getAnio(fechaFinal), DateUtil.getMes(fechaFinal),
				DateUtil.getDia(fechaFinal), horaEntrada, 0, 0);
		registro = registroDAO.buscar(empleado.getIdEmpleado(), fechaInicialEntrada, fechaFinEntrada);

		if (!registro.isEmpty()) {
			existenVacaciones = true;
		}

		return existenVacaciones;
	}
    
    //Busca los registro de incapacidades uno por uno en la seccion de registro asistencia
	public static List<DetRegistro> obtenerRegistroAsistencia(DetEmpleado empleado, Date fechaInicio, Date fechaFin, String clave) throws SGPException {
		DetRegistro registro = null;
		RegistroDAO registroDAO = new RegistroDAO();
		InfDatoEmpresa empleadoEmpresa = empleado.getDatoEmpresa();
		Integer horaEntrada = DateUtil.getHora(empleadoEmpresa.getHoraEntrada());
		Integer horaSalida = DateUtil.getHora(empleadoEmpresa.getHorasalida());
		log.info("Buscando registros del empleado {} en asistencia", empleado.getIdEmpleado());

		DateUtil.setTime(fechaInicio, horaEntrada, 0, 0, 0);
		DateUtil.setTime(fechaFin, horaSalida, 0, 0, 0);

		List<Date> listaFechasAsistencia = DateUtil.generarArreglosFechas(fechaInicio, fechaFin);
		listaFechasAsistencia = DateUtil.diasVacacionesSolicitados(listaFechasAsistencia, DiasNoLaboralesBL.diasDeAsueto(), empleado.getDatoEmpresa());
		int totalFechasIncapacidades = listaFechasAsistencia.size();

		List<DetRegistro> listaRegistroAsistencia = registroDAO.buscarPorEmpPeriodoSolicitud(empleado.getIdEmpleado(), clave, fechaInicio, fechaFin);
		int totalRegistros = listaRegistroAsistencia.size();
		horaEntrada = 12;

		log.trace("Tamaño rango fechas {}, Tamaño rango registros {}", totalFechasIncapacidades, totalRegistros);

		if (totalRegistros > 0) {
			listaRegistroAsistencia.clear();
			for (Date aux : listaFechasAsistencia) {
				Date auxFecha = DateUtil.getDate(DateUtil.getAnio(aux), DateUtil.getMes(aux), DateUtil.getDia(aux),
						horaEntrada, 0, 0);
				registro = registroDAO.buscarPorEstatus(empleado.getIdEmpleado(), auxFecha, clave);
				if (registro != null) {
					listaRegistroAsistencia.add(registro);
				}
			}

			log.info("El empleado {} tiene {} registros en asistencia", empleado.getIdEmpleado(), totalRegistros);

			if (listaRegistroAsistencia.isEmpty())
				throw new SGPException("No se encontraron registros en asistencia");
			
		} else {
			log.info("El empleado {} tiene {} registros en asistencia", empleado.getIdEmpleado(), totalRegistros);
		}

		return listaRegistroAsistencia;
	}
	
	public static List<DetRegistro> buscarRegistrosVacaciones(DetIncidencia incidencia) {
		List<DetRegistro> registros = null;
		DetEmpleado empleado = null;
		RegistroDAO registroDAO = null;
		
		try {
			registros = new ArrayList<DetRegistro>();
			empleado = incidencia.getEmpleado();
			registroDAO = new RegistroDAO();
			
			for(DetDiaPermiso item : incidencia.getSolPermiso().getDiasPermiso()) {
				Optional<DetRegistro> registro = registroDAO.buscarPorEmpleadoFecha(empleado.getIdEmpleado(), RegistroBL.VACACIONES, item.getFecha());
				
				if(!registro.isPresent())
					continue;
				
				registros.add(registro.get());
			}
		} catch(Exception ex) {
			log.error("Problema para obtener los registros de vacaciones del empleado", ex);
		}
		
		return registros;
	}
    
    //Quita los registros en asistencia de unas vacaciones/permiso/incapacidad
    public static int cancelarRegistroAsistencia(List<DetRegistro> listaRegistros) throws SGPException
    {
        int totalRegistros = 0;
        RegistroDAO registroDAO = new RegistroDAO();
        try
        {
            for(DetRegistro auxRegistro : listaRegistros)
            {
                registroDAO.eliminar(auxRegistro);
                totalRegistros = totalRegistros + 1;
            }
        }catch(SGPException ex)
        {
            log.info("Error al borrar un registo de asistencia: {}", ex);
            throw new SGPException("Error al cancelar la incapacidad");
        }
        return totalRegistros;
    }
    
    /*Actualiza el registro de asistencia de un empleado*/
    public static void actualizarRegistroAsistencia(DetRegistro registro) throws SGPException
    {
        try
        {
            EstatusRegistroDAO estatusRegistroDAO = new EstatusRegistroDAO();
            RegistroDAO registroDAO = new RegistroDAO();
            
            String justificado = "J";
            CatEstatusRegistro estatusRegJustificado = estatusRegistroDAO.buscarPorCodigo(justificado); 
            
            registro.setStatus(estatusRegJustificado);
            registroDAO.actualizar(registro);
        }catch(SGPException ex)
        {
            log.info("Error al actualizar un registo de asistencia: {}", ex);
            throw new SGPException("Error al actualizar el registro del empleado");
        }
    }
    
    public static DetRegistro validarConfiguracion(DetEmpleado empleado, Date horaLimiteEntrada, Date fechaActual) throws SGPException 
    {
        DetEmpleadoConfiguracion empleadoConf = empleado.getEmpleadoConfiguracion();
        DetRegistro registro = new DetRegistro();
        CatEstatusRegistro statusEnTiempo = EstatusRegistroBL.estatusATiempo();
        CatEstatusRegistro statusRetardo = EstatusRegistroBL.estatusRetardo();
        Date horaSistema = new Date();
        Date fecha = new Date(fechaActual.getTime());
        DateUtil.resetTime(fecha);

        registro.setFecha(fecha);
        registro.setFechaEntrada(fechaActual);
        registro.setFechaSalida(null);
        registro.setEmpleado(empleado);
        
        log.info("Hora actual del sistema: {}", horaSistema);
        if (empleadoConf == null || empleadoConf.getRetardo() == null) {
            log.info("Registro sin la configuracion de retardo");
            registro.setStatus((horaSistema.after(horaLimiteEntrada)) ? statusRetardo : statusEnTiempo);
        } else {
            log.info("Registro con la configuracion de retardo: {}", empleadoConf.toString());
            if (empleadoConf.getRetardo() == true) {
                registro.setStatus((horaSistema.after(horaLimiteEntrada)) ? statusRetardo : statusEnTiempo);
            } else {
                registro.setStatus(statusEnTiempo);
            }
        }
        return registro;
    }
    
    /*Guarda los registros del tipo solicitud permiso en registro asistencia*/
    public static void guardarRegistroVacaciones(DetIncidencia incidencia, List<Date> diasAsueto) throws SGPException 
    {
    	RegistroDAO registroDAO = new RegistroDAO();
        EmpleadoBL.empleadoTieneDiasLaborales(incidencia.getEmpleado());
        List<Date> listaFechas = null;
        
        int cantidadRegistrosGuardados = 0;
        
        InfDatoEmpresa empleadoEmpresa = incidencia.getEmpleado().getDatoEmpresa();
        CatEstatusRegistro statusRegistro = null;
        
        switch(incidencia.getSolPermiso().getTipoSolicitud().getClave())
        {
            case VACACIONES:
                statusRegistro = EstatusRegistroBL.estatusVacaciones();
                break;
            case PERMISO:
                statusRegistro = EstatusRegistroBL.estatusPermiso();
                break;
            default:
            	throw new SGPException(String.format("Status no permitido: %s", incidencia.getSolPermiso().getTipoSolicitud().getClave()));
        }

        Integer horaEntrada = DateUtil.getHora(empleadoEmpresa.getHoraEntrada());
        Integer horaSalida = DateUtil.getHora(empleadoEmpresa.getHorasalida());
        
        listaFechas = incidencia.getSolPermiso().getDiasPermiso()
        		.stream()
        		.map(item -> item.getFecha())
        		.sorted()
        		.collect(Collectors.toList());
        log.trace("Lista de Fechas: {}", listaFechas);
        
        for(Date dia : listaFechas) {
        	DetRegistro registro = null;
        	Date diaInicio = new Date(dia.getTime());
        	Date diaFin = new Date(dia.getTime());
        	
        	DateUtil.setTime(diaInicio, 0, 0, 0);
        	DateUtil.setTime(diaFin, 23, 59, 59);
        	
        	registro = registroDAO.buscarPorDia(incidencia.getEmpleado().getIdEmpleado(), diaInicio, diaFin);
        	
        	if(registro == null) {
        		registro = new DetRegistro();
                registro.setEmpleado(incidencia.getEmpleado());
                LocalDate fechaRegistro = LocalDate.now(ZoneId.of("-06:00"));
				Date registroEntrada = DateUtil.getDateTime(DateUtil.getAnio(dia), DateUtil.getMes(dia), DateUtil.getDia(dia), horaEntrada, 0, 0, 0);
                log.trace("Dia hora entrada: {}", registroEntrada);
                registro.setFechaEntrada(registroEntrada);

                Date registroSalida = DateUtil.getDateTime(DateUtil.getAnio(dia), DateUtil.getMes(dia), DateUtil.getDia(dia), horaSalida, 0, 0, 0);
                log.trace("Dia hora salida: {}", registroSalida);
                registro.setFechaSalida(registroSalida);
        	}
        	
        	registro.setStatus(statusRegistro);
            
            if(SolicitudPermisoBL.TP_VACACIONES.equalsIgnoreCase(incidencia.getSolPermiso().getTipoSolicitud().getClave())) {
            	DetRegistroVacaciones registroVacaciones = new DetRegistroVacaciones();
            	registroVacaciones.setRegistro(registro);
            	registroVacaciones.setVacaciones(incidencia.getSolPermiso().getVacaciones());
            	registro.setRegistroVacaciones(registroVacaciones);
            	
            	RegistroVacacionesDAO registroVacacionesDAO = new RegistroVacacionesDAO();
            	registroVacacionesDAO.actualizar(registroVacaciones);
            } else if (SolicitudPermisoBL.TP_PERMISO.equalsIgnoreCase(incidencia.getSolPermiso().getTipoSolicitud().getClave())) {
            	registroDAO.actualizar(registro);
            }

            cantidadRegistrosGuardados += 1;
        }
        
        log.info("Num. registros de vacaciones guardados del empleado {} en asistencia: {}", incidencia.getEmpleado().getIdEmpleado(), cantidadRegistrosGuardados);
    }
    
	/* Guarda los registros de incapacidad en registro de asistencia */
	public static void guardarRegistroIncapacidad(DetIncapacidad incapacidad, Date fechaInicio, Date fechaFin,
			List<Date> diasAsueto) throws SGPException {
		List<DetRegistroIncapacidad> registrosIncapacidad = null;
		DetRegistroIncapacidad registroIncapacidad = null;

		DetEmpleado empleado = incapacidad.getEmpleado();
		EmpleadoBL.empleadoTieneDiasLaborales(empleado);

		int cantidadRegistrosGuardados = 0;
//		RegistroDAO registroDAO = new RegistroDAO();
		InfDatoEmpresa empleadoEmpresa = empleado.getDatoEmpresa();

		Integer horaEntrada = DateUtil.getHora(empleadoEmpresa.getHoraEntrada());
		Integer horaSalida = DateUtil.getHora(empleadoEmpresa.getHorasalida());
		
		registrosIncapacidad = new ArrayList<DetRegistroIncapacidad>();
		
		List<Date> listaFechas = DateUtil.generarArreglosFechas(fechaInicio, fechaFin);
		log.trace("Lista de Fechas: {}", listaFechas);
		listaFechas = DateUtil.diasVacacionesSolicitados(listaFechas, diasAsueto, empleado.getDatoEmpresa());
		
		for (Date dia : listaFechas) {
			DetRegistro registro = new DetRegistro();
			registro.setEmpleado(empleado);
			registro.setStatus(EstatusRegistroBL.estatusIncapacidad());
			
			Date registroEntrada = DateUtil.getDateTime(DateUtil.getAnio(dia), DateUtil.getMes(dia),
					DateUtil.getDia(dia), horaEntrada, 0, 0, 0);
			registro.setFechaEntrada(registroEntrada);
			log.trace("Hora entrada: {}", registroEntrada);
			
			Date registroSalida = DateUtil.getDateTime(DateUtil.getAnio(dia), DateUtil.getMes(dia),
					DateUtil.getDia(dia), horaSalida, 0, 0, 0);
			registro.setFechaSalida(registroSalida);
			log.trace("Hora salida: {}", registroSalida);
			
			registroIncapacidad = new DetRegistroIncapacidad();
			registroIncapacidad.setIncapacidad(incapacidad);
			registroIncapacidad.setRegistro(registro);
			
			registrosIncapacidad.add(registroIncapacidad);
			incapacidad.setRegistrosIncapacidad(registrosIncapacidad);
//				registroDAO.guardar(registro);
			cantidadRegistrosGuardados++;
		}
		
		log.info("Num. registros de incapacidad guardados del empleado {} en asistencia: {}",
				empleado.getIdEmpleado(), cantidadRegistrosGuardados);
	}
    
    public static void actualizarRegistroIncapacidad(DetEmpleado empleadoInc, List<Date> listaFechas, List<Date> diasAsueto) throws SGPException
    {
        EmpleadoBL.empleadoTieneDiasLaborales(empleadoInc);
        
        RegistroDAO registroDAO = new RegistroDAO();
        InfDatoEmpresa empleadoEmpresa = empleadoInc.getDatoEmpresa();
        Integer horaEntrada = DateUtil.getHora(empleadoEmpresa.getHoraEntrada());
        Integer horaSalida = DateUtil.getHora(empleadoEmpresa.getHorasalida());
        try
        {
            log.trace("Lista de Fechas: {}", listaFechas);
            listaFechas = DateUtil.diasVacacionesSolicitados(listaFechas, diasAsueto, empleadoInc.getDatoEmpresa());
            for(Date dia : listaFechas)
            {
                DetRegistro registro = new DetRegistro();
                registro.setEmpleado(empleadoInc);
                registro.setStatus(EstatusRegistroBL.estatusIncapacidad());

                Date registroEntrada = DateUtil.getDateTime(DateUtil.getAnio(dia), DateUtil.getMes(dia), DateUtil.getDia(dia), horaEntrada, 0, 0, 0);
                registro.setFechaEntrada(registroEntrada);
                log.trace("Dia hora entrada: {}", registroEntrada);

                Date registroSalida = DateUtil.getDateTime(DateUtil.getAnio(dia), DateUtil.getMes(dia), DateUtil.getDia(dia), horaSalida, 0, 0, 0);
                registro.setFechaSalida(registroSalida);
                log.trace("Dia hora salida: {}", registroSalida);

                registroDAO.guardar(registro);
            }
        }catch(SGPException ex)
        {
            log.info("Error al actualizar la incapacidad: {}", ex);
            throw new SGPException("Error al actualizar la incapacidad");
        }catch (Exception e) 
        {
            log.info("Error: ", e);
        }
    }
    
    public static void eliminarRegistro(DetRegistro registro) throws SGPException{
        RegistroDAO registroDAO = new RegistroDAO();
        try
        {
            registroDAO.eliminar(registro);
        } catch(SGPException ex)
        {
            log.info("Error al eliminar el registro de vacaciones: {}", ex);
            throw new SGPException("Error al eliminar el registro de vacaciones");
        }
    }
    
    public static List<DetRegistro> buscarPorEmpleadoAusencias(Date fechaInicio, Date fechaFin){
        RegistroDAO registroDAO = new RegistroDAO();
        String retardo = "R";
        return registroDAO.buscarPorEmpleadoEstatus(fechaInicio, fechaFin, retardo);
    }
    
    public static List<DetRegistro> filtrarAusencias(List<DetRegistro> registros, String numEmpleado){
        Stream<DetRegistro> stream = registros.stream();

        // --- Filtro por nombre del empleado ---
        if (numEmpleado != null && !numEmpleado.trim().isEmpty()) {
            String filtro = numEmpleado.trim().toUpperCase();

            stream = stream.filter(obj -> {
                String nombre = obj.getEmpleado().getNombre().toUpperCase();
                String ap1    = obj.getEmpleado().getPrimerAp().toUpperCase();
                String ap2    = obj.getEmpleado().getSegundoAp().toUpperCase();
                return nombre.contains(filtro)
                    || ap1.contains(filtro)
                    || ap2.contains(filtro);
            });
        }

        return stream.collect(Collectors.toList());
    }

	public static List<DetRegistro> buscarPorEmpleadoPeriodo(Integer idEmpleado, Date fechaInicio, Date fechaFin) {
		List<DetRegistro> registros = null;
		RegistroDAO registroDAO = null;
		Date periodoInicio = null;
		Date periodoFin = null;
		
		try {
			periodoInicio = new Date(fechaInicio.getTime());
			periodoFin = new Date(fechaFin.getTime());
			
			DateUtil.setTime(periodoInicio, 0, 0, 0, 0);
			DateUtil.setTime(periodoFin, 23, 59, 59, 999);
			
			registroDAO = new RegistroDAO();
			registros = registroDAO.buscarPorEmpleadoPeriodo(idEmpleado, periodoInicio, periodoFin);
			
		} catch(Exception ex) {
			log.error("Problema para obtener los registros de asistencia...", ex);
			registros = new ArrayList<DetRegistro>();
		}
		
		return registros;
	}
	
	public static List<Date> toDateList(List<DetRegistro> registros) {
		List<Date> dateList = null;
		
		try {
			dateList = registros.stream()
					.map(item -> item.getFechaEntrada())
					.collect(Collectors.toList());
		} catch(Exception ex) {
			dateList = new ArrayList<Date>();
		}
		
		return dateList;
	}
}
