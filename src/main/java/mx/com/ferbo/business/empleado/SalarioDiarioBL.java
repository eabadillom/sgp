package mx.com.ferbo.business.empleado;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import mx.com.ferbo.model.DetEmpleado;
import mx.com.ferbo.model.DetSalarioDiario;
import mx.com.ferbo.util.DateUtil;
import mx.com.ferbo.util.SGPException;

public class SalarioDiarioBL {

    private static Logger log = LogManager.getLogger(SalarioDiarioBL.class);

    private SalarioDiarioBL() {}

    public static void validar(DetSalarioDiario salarioDiario) throws SGPException {
        if (salarioDiario == null) {
            throw new SGPException("El salario diario no debe estar vacío");
        }

        if (salarioDiario.getImporte() == null || salarioDiario.getImporte().compareTo(BigDecimal.ZERO) <= 0) {
            throw new SGPException("El importe del salario debe ser mayor a cero");
        }

        if (salarioDiario.getFechaRegistro() == null) {
            throw new SGPException("El salario diario debe tener una fecha de vigencia");
        }

        if (salarioDiario.getZonaGeografica() == null) {
            throw new SGPException("El salario diario debe tener una zona geográfica");
        }
    }

    public static void validar(DetEmpleado empleado, DetSalarioDiario salarioDiario) throws SGPException {

        List<DetSalarioDiario> salarios = empleado.getDatoEmpresa().getSalariosDiarios();

        if (salarios.isEmpty()) {
            return;
        }
 
        for (DetSalarioDiario salario : salarios) {
            if (salarioDiario.getImporte().compareTo(salario.getImporte()) == 0) {
                throw new SGPException("El empleado ya tiene registrado un salario diario con el mismo importe.");
            }
            
            if (salarioDiario.getFechaRegistro().compareTo(salario.getFechaRegistro()) == 0) {
                throw new SGPException("El empleado ya tiene registrado un salario diario con la misma fecha de vigencia.");
            }
        }

        DetSalarioDiario salario = getVigente(empleado);

        if (salarioDiario.getFechaRegistro().compareTo(salario.getFechaRegistro()) >= 0 && salarioDiario.getImporte().compareTo(salario.getImporte()) < 0) {
            throw new SGPException("El salario diario que intenta registrar no puede ser menor al último salario registrado en el sistema.");
        } 
    }

    public static DetSalarioDiario getVigente(DetEmpleado empleado) {

        DetSalarioDiario salario = null;

        Date mayor = DateUtil.now();
        DateUtil.setAnio(mayor,1999);
        DateUtil.setMes(mayor, 12);
        DateUtil.setDia(mayor, 31);

        Date fechaRegistro = null;

        for (int i = 0; i < empleado.getDatoEmpresa().getSalariosDiarios().size(); i++) {
            fechaRegistro = empleado.getDatoEmpresa().getSalariosDiarios().get(i).getFechaRegistro();
            if (mayor.before(fechaRegistro)) {
                mayor = new Date(fechaRegistro.getTime());
                salario = empleado.getDatoEmpresa().getSalariosDiarios().get(i);
            }
        }

        return salario;
    }
    
    public static BigDecimal getImporteVigente(DetEmpleado empleado) {
        if (empleado.getDatoEmpresa().getSalariosDiarios().isEmpty()) {
            return BigDecimal.valueOf(0.00);
        }

        DetSalarioDiario salario = getVigente(empleado);
        
        return salario.getImporte();
    }
    
    public static String getVigencia(DetEmpleado empleado) {
        if (empleado.getDatoEmpresa().getSalariosDiarios().isEmpty()) {
            return "";
        }

        DetSalarioDiario salario = getVigente(empleado);

        Date fecha = salario.getFechaRegistro();
        SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy");
        return  sdf.format(fecha);
    }

    public static String getZonaVigente(DetEmpleado empleado) {
        if (empleado.getDatoEmpresa().getSalariosDiarios().isEmpty()) {
            return "";
        }

        DetSalarioDiario salario = getVigente(empleado);

        return salario.getZonaGeografica().getNombre();
    }
}
