package mx.com.ferbo.converter;

import javax.enterprise.context.RequestScoped;
import javax.faces.application.FacesMessage;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.ConverterException;
import javax.faces.convert.FacesConverter;
import javax.inject.Named;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import mx.com.ferbo.dao.n.EmpleadoDAO;
import mx.com.ferbo.model.DetEmpleado;
import mx.com.ferbo.util.SGPException;

@Named("empleadoConverter")
@RequestScoped
@FacesConverter(value = "empleadoConverter", managed = true)
public class EmpleadoConverter implements Converter<DetEmpleado>{

    private static final Logger log = LogManager.getLogger(EmpleadoConverter.class);

    private EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    @Override
    public DetEmpleado getAsObject(FacesContext context, UIComponent component, String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        try {

            Integer id = Integer.valueOf(value);

		    return empleadoDAO.buscarConEmpresa(id);

        } catch (SGPException ex) {
            log.warn("Error: {}.", ex.getMessage(), ex);
            throw new ConverterException(new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error de conversión", "Identificador no válido"), ex);
        } catch (NumberFormatException ex) {
            log.warn("Error: {}.", ex.getMessage(), ex);
            throw new ConverterException(new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error de conversión", "Identificador no válido"), ex);
        }
    }

    @Override
    public String getAsString(FacesContext context, UIComponent component, DetEmpleado entity) {
        if (entity == null || entity.getIdEmpleado()== null) {
            return "";
        }
        return String.valueOf(entity.getIdEmpleado());
    }

}
