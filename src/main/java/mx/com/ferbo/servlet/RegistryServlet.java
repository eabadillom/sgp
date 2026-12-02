package mx.com.ferbo.servlet;

import java.io.IOException;
import java.util.Date;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import mx.com.ferbo.business.empleado.RegistroAsistenciaBL;
import mx.com.ferbo.model.DetEmpleado;
import mx.com.ferbo.model.DetEmpleadoFoto;
import mx.com.ferbo.model.DetToken;
import mx.com.ferbo.model.InfDatoEmpresa;
import mx.com.ferbo.response.RegistryResponse;
import mx.com.ferbo.util.SGPException;

public class RegistryServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static Logger log = LogManager.getLogger(RegistryServlet.class);
	private RegistroAsistenciaBL empleadoAsistencia = null;

	public RegistryServlet() {
		empleadoAsistencia = new RegistroAsistenciaBL();
	}

	protected void doGet(HttpServletRequest request, HttpServletResponse response)
	throws ServletException, IOException {
		int httpStatus = -1;
		String jsonResponse = null;
		RegistryResponse respuesta = null;
		Gson prettyGson = null;
		Date fechaActual = null;

		String numeroEmpleado = null;
		String token = null;
		String accion = null;

		HttpSession session = null;
		DetToken tokenEmpleado = null;
		DetEmpleado empleado = null;
		DetEmpleadoFoto foto = null;

		try {
			session = request.getSession(true);

			numeroEmpleado = request.getParameter("numero");
			token = request.getParameter("token");
			accion = request.getParameter("accion");// registro, perfil, comida;

			fechaActual = new Date();
			log.info("Fecha hora actual: {}", fechaActual);

			tokenEmpleado = this.empleadoAsistencia.obtenerToken(numeroEmpleado, token, fechaActual);
			empleado = tokenEmpleado.getEmpleado();

			tokenEmpleado.setValido(false);
			foto = this.empleadoAsistencia.buscarFotoEmpleado(empleado.getIdEmpleado());
			this.empleadoAsistencia.actualizarToken(tokenEmpleado);

			session.setAttribute("empleado", empleado);
			session.setAttribute("fotografia", foto);

			InfDatoEmpresa empleadoEmpresa = empleado.getDatoEmpresa();

			if (empleadoEmpresa.getFechaBaja() != null && empleado.getActivo() == 0) {
				log.warn("Empleado {} dado de baja del sistema", empleado.getIdEmpleado());
				throw new Exception("Registro no permitido: empleado dado de baja.");
			}

			respuesta = new RegistryResponse();
			respuesta.setCodigo(0);
			respuesta.setMensaje(null);
			
			if ("registro".equalsIgnoreCase(accion)) {
				respuesta.setUrl("/protected/registroAsistencia.xhtml");
				this.empleadoAsistencia.registrarAsistencia(empleado, fechaActual);
			} else if ("comida".equalsIgnoreCase(accion)) {
				log.info("Capturando hora de comida.");
				this.empleadoAsistencia.registrarHoraComida(empleado, fechaActual);
				respuesta.setUrl("/protected/registroAsistencia.xhtml");
			} else if ("perfil".equalsIgnoreCase(accion)) {
				log.info("Entrando a mi perfil...");
				respuesta.setUrl("/protected/kardexEmpleado.xhtml");
			} else {
				throw new SGPException("Acción no permitida.");
			}
			
			log.info("Registro completo.");
			prettyGson = new GsonBuilder().setPrettyPrinting().create();
			jsonResponse = prettyGson.toJson(respuesta);
			httpStatus = HttpServletResponse.SC_OK;
			
		} catch(SGPException ex){
			log.warn("Problema con el registro del empleado: {}", ex.getMessage());
			respuesta = new RegistryResponse();
			respuesta.setCodigo(2);
			respuesta.setMensaje(ex.getMessage());
			respuesta.setUrl(null);
			
			httpStatus = HttpServletResponse.SC_BAD_REQUEST;
			prettyGson = new GsonBuilder().setPrettyPrinting().create();
			jsonResponse = prettyGson.toJson(respuesta);
		} catch (Exception ex) {
			log.error("Problema para el registro del empleado: {}", ex);
			respuesta = new RegistryResponse();
			respuesta.setCodigo(1);
			respuesta.setMensaje("Hubo un error en el proceso de registro.");
			respuesta.setUrl(null);
			
			httpStatus = HttpServletResponse.SC_BAD_REQUEST;
			prettyGson = new GsonBuilder().setPrettyPrinting().create();
			jsonResponse = prettyGson.toJson(respuesta);
		} finally {
			response.setStatus(httpStatus);
			response.setContentType("application/json");
			response.setCharacterEncoding("UTF-8");
			response.getWriter().print(jsonResponse);
			response.getWriter().flush();
		}
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
	}

}
