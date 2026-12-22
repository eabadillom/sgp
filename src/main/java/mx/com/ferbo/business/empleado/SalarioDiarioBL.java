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

/**
 * Clase encargada de centralizar la lógica de negocio relacionada con la gestión de salarios en términos generales, 
 * proporcionando funcionalidades reutilizables en distintos ámbitos del sistema, sin limitarse a un tipo específico 
 * de salario.
 * SalarioDiarioBL
 */
public class SalarioDiarioBL {

    private static Logger log = LogManager.getLogger(SalarioDiarioBL.class);

    private SalarioDiarioBL() {}

    /**
     * Valida que los datos que componen el salario del empleado que se desea agregar no estén vacíos y que el importe sea mayor que cero.
     * @param salarioDiario
     * @throws SGPException
     */
    public static void validar(DetSalarioDiario salarioDiario) throws SGPException {
        log.info("Inicia proceso para validar la estructura del salario diario.");
        if (salarioDiario == null) {
            log.warn("El salario diario entro como null.");
            throw new SGPException("El salario diario no debe estar vacío");
        }

        if (salarioDiario.getImporte() == null || salarioDiario.getImporte().compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("El salario que se intento registrar fue null o menor a cero.", salarioDiario.getImporte());
            throw new SGPException("El importe del salario debe ser mayor a cero");
        }

        if (salarioDiario.getFechaRegistro() == null) {
            log.warn("El salario diario no tiene una fecha de vigencia.");
            throw new SGPException("El salario diario debe tener una fecha de vigencia");
        }

        if (salarioDiario.getZonaGeografica() == null) {
            log.warn("El salario diario no tiene asignada una zona geográfica");
            throw new SGPException("El salario diario debe tener una zona geográfica");
        }
        log.info("Finaliza proceso para validar la estructura del salario diario.");
    }

    /**
     * Valida las reglas de negocio del salario que se desea agregar, verificando que no exista un salario duplicado, 
     * que no haya más de un salario registrado en la misma fecha y que el importe no sea menor al del último salario 
     * registrado en el sistema.
     * @param empleado
     * @param salarioDiario
     * @throws SGPException
     */
    public static void validar(DetEmpleado empleado, DetSalarioDiario salarioDiario) throws SGPException {

        log.info("Inicia proceso para verificar si el salario ya está registrado.");

        List<DetSalarioDiario> salarios = empleado.getDatoEmpresa().getSalariosDiarios();

        if (salarios.isEmpty()) {
            return;
        }
 
        for (DetSalarioDiario salario : salarios) {
            if (salarioDiario.getImporte().compareTo(salario.getImporte()) == 0) {
                log.warn("El empleado ya tiene un salario con el mismo importe que se intenta registrar.", salarioDiario.getImporte());
                throw new SGPException("El empleado ya tiene registrado un salario diario con el mismo importe.");
            }
            
            if (salarioDiario.getFechaRegistro().compareTo(salario.getFechaRegistro()) == 0) {
                log.warn("El empleado ya tiene un salario registrado en la fecha {}.", salarioDiario.getFechaRegistro());
                throw new SGPException("El empleado ya tiene registrado un salario diario con la misma fecha de vigencia.");
            }
        }

        DetSalarioDiario salario = getVigente(empleado);

        if (salarioDiario.getFechaRegistro().compareTo(salario.getFechaRegistro()) >= 0 && salarioDiario.getImporte().compareTo(salario.getImporte()) < 0) {
            log.warn("El salario con importe {}, es menor al ultimo salario vigente en el sistema", salario.getImporte());
            throw new SGPException("El salario diario que intenta registrar no puede ser menor al último salario registrado en el sistema.");
        }
        log.info("Finaliza proceso para verificar si el salario ya está registrado.");
    }

    /**
     * Obtiene el último salario vigente del empleado, incluso si aún no se encuentra registrado en el sistema. 
     * Para ello, toma una fecha como referencia, compara las fechas de los salarios y selecciona el más reciente 
     * que sea vigente a dicha fecha.
     * @param empleado
     * @return
     */
    public static DetSalarioDiario getVigente(DetEmpleado empleado) {

        log.info("Inicia proceso para obtener el salario con la vigencia más actual del empleado {} {} {}", empleado.getNombre(), empleado.getPrimerAp(), empleado.getSegundoAp());

        DetSalarioDiario salario = null;

        Date mayor = DateUtil.now();
        DateUtil.setAnio(mayor,1999);
        DateUtil.setMes(mayor, 01);
        DateUtil.setDia(mayor, 01);

        Date fechaRegistro = null;

        for (int i = 0; i < empleado.getDatoEmpresa().getSalariosDiarios().size(); i++) {
            fechaRegistro = empleado.getDatoEmpresa().getSalariosDiarios().get(i).getFechaRegistro();
            if (mayor.before(fechaRegistro)) {
                mayor = new Date(fechaRegistro.getTime());
                salario = empleado.getDatoEmpresa().getSalariosDiarios().get(i);
            }
        }

        log.info("Finaliza proceso para obtener el salario con la vigencia más actual del empleado {} {} {}", empleado.getNombre(), empleado.getPrimerAp(), empleado.getSegundoAp());
        return salario;
    }
    
    /**
     * Obtiene el importe del salario vigente del empleado mediante la función getVigente(DetEmpleado empleado).
     * @param empleado
     * @return
     */
    public static BigDecimal getImporteVigente(DetEmpleado empleado) {
        if (empleado.getDatoEmpresa().getSalariosDiarios().isEmpty()) {
            log.info("El empleado {} {} {} no tiene ninguna salario, se manda valor 0.00 para el importe.", empleado.getNombre(), empleado.getPrimerAp(), empleado.getSegundoAp());
            return BigDecimal.valueOf(0.00);
        }

        log.info("Inicia proceso para obtener el importe vigente del salario.");
        DetSalarioDiario salario = getVigente(empleado);
        log.info("Finaliza proceso para obtener el importe vigente del salario.");
        
        return salario.getImporte();
    }
    
    /**
     * Obtiene la vigencia del salario del empleado mediante la función getVigente(DetEmpleado empleado).
     * @param empleado
     * @return
     */
    public static String getVigencia(DetEmpleado empleado) {
        if (empleado.getDatoEmpresa().getSalariosDiarios().isEmpty()) {
            log.info("El empleado {} {} {} no tiene ninguna salario, se manda cadena vacía para la vigencia.", empleado.getNombre(), empleado.getPrimerAp(), empleado.getSegundoAp());
            return "";
        }

        log.info("Inicia proceso para obtener la vigencia del salario.");
        DetSalarioDiario salario = getVigente(empleado);

        Date fecha = salario.getFechaRegistro();
        SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy");
        log.info("Finaliza proceso para obtener la vigencia del salario.");
        return  sdf.format(fecha);
    }

    /**
     * Obtiene zona geográfica del salario vigente del empleado mediante la función getVigente(DetEmpleado empleado).
     * @param empleado
     * @return
     */
    public static String getZonaVigente(DetEmpleado empleado) {
        if (empleado.getDatoEmpresa().getSalariosDiarios().isEmpty()) {
            log.info("El empleado {} {} {} no tiene ninguna salario, se manda cadena vacía para la zona.", empleado.getNombre(), empleado.getPrimerAp(), empleado.getSegundoAp());
            return "";
        }

        log.info("Inicia proceso para obtener la zona vigente del salario.");
        DetSalarioDiario salario = getVigente(empleado);
        log.info("Finaliza proceso para obtener la zona vigente del salario.");

        return salario.getZonaGeografica().getNombre();
    }
}
