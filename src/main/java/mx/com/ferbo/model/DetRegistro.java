package mx.com.ferbo.model;

import java.io.Serializable;
import java.time.LocalTime;
import java.util.Date;
import java.util.Objects;

import javax.persistence.Basic;
import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.OneToOne;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

/**
 *
 * @author Gabo
 */
@Entity
@Table(name = "det_registro")
@NamedQueries({
    @NamedQuery(name = "DetRegistro.findAll", query = "SELECT d FROM DetRegistro d"),
    @NamedQuery(name = "DetRegistro.findByIdEmpDesc", query = "SELECT d FROM DetRegistro d INNER JOIN d.empleado de INNER JOIN d.status cer WHERE de.idEmpleado = :idEmp"),
    @NamedQuery(name = "DetRegistro.findByIdEmp", query = "SELECT d FROM DetRegistro d INNER JOIN d.empleado e INNER JOIN d.status ce WHERE e.idEmpleado = :idEmp"),
    @NamedQuery(name = "DetRegistro.findByYear", query = "SELECT d FROM DetRegistro d INNER JOIN d.empleado e INNER JOIN d.status ce WHERE d.fechaEntrada LIKE :fechaEntrada"),
    @NamedQuery(name = "DetRegistro.findByNomina", query = "SELECT d FROM DetRegistro d INNER JOIN d.empleado e INNER JOIN d.status ce WHERE d.fechaEntrada BETWEEN :fechaEntrada AND :fechaSalida"),
    @NamedQuery(name = "DetRegistro.findByIdEmpleadoPeriodo", query = "SELECT d FROM DetRegistro d INNER JOIN d.empleado e INNER JOIN d.status ce WHERE d.empleado.idEmpleado = :idEmpleado AND d.fechaEntrada BETWEEN :periodoInicio AND :periodoFin"),
    @NamedQuery(name = "DetRegistro.findByEmpleadoPeriodo", query = "SELECT d FROM DetRegistro d WHERE d.empleado.idEmpleado = :idEmpleado AND d.fecha BETWEEN :fechaInicio AND :fechaFin ORDER BY d.fecha"),
    @NamedQuery(name = "DetRegistro.findByIdEmplActivo", query = "SELECT d FROM DetRegistro d INNER JOIN d.empleado e INNER JOIN d.status ce WHERE e.idEmpleado = :idEmp AND e.activo = 1 AND d.fechaEntrada LIKE :fechaEntrada"),
    @NamedQuery(name = "DetRegistro.findByIdEmpleadoAndFecha", query = "SELECT r FROM DetRegistro r WHERE r.empleado.idEmpleado = :idEmpleado AND (r.fechaEntrada BETWEEN :fechaEntradaInicio AND :fechaEntradaFin)"),
    @NamedQuery(name = "DetRegistro.findToday", query = "SELECT d FROM DetRegistro d INNER JOIN d.empleado e INNER JOIN d.status ce WHERE e.idEmpleado = :idEmp AND e.activo = 1 AND (d.fechaEntrada BETWEEN :inicioDia and :finDia) ORDER BY d.fechaEntrada"),
    @NamedQuery(name = "DetRegistro.findByPlantaPeriodo", query = "SELECT r FROM DetRegistro r WHERE (r.empleado.datoEmpresa.planta.idPlanta = :idPlanta OR :idPlanta IS NULL) AND r.fechaEntrada BETWEEN :fechaInicio AND :fechaFin ORDER BY r.empleado.nombre, r.empleado.primerAp, r.empleado.segundoAp, r.fechaEntrada"),
    @NamedQuery(name = "DetRegistro.findByPeriodoSolicitud", query = "SELECT dr FROM DetRegistro dr INNER JOIN dr.empleado de INNER JOIN dr.status cer WHERE de.idEmpleado = :idEmp AND cer.codigo = :codigo AND ((dr.fechaEntrada BETWEEN :fechaInicial AND :fechaFinal) OR (dr.fechaEntrada = :fechaInicial) OR (dr.fechaEntrada = :fechaFinal))"),
    @NamedQuery(name = "DetRegistro.findByFechaEstatus", query = "SELECT dr FROM DetRegistro dr INNER JOIN dr.status cer INNER JOIN dr.empleado de WHERE de.idEmpleado = :idEmp AND (:fecha BETWEEN dr.fechaEntrada AND dr.fechaSalida) AND cer.codigo = :codigo"),
    @NamedQuery(name = "DetRegistro.findByEstatus", query = "SELECT dr FROM DetRegistro dr INNER JOIN dr.status cer INNER JOIN dr.empleado de WHERE cer.codigo = :codigo AND (dr.fechaEntrada BETWEEN :fechaInicio AND :fechaFin )")
})
public class DetRegistro implements Serializable {

    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id_registro")
    private Integer idRegistro;
    
    //Se agrega la columna que debe contener la fecha en que se registra la asistencia o incidencia.
    @Column(name = "fh_registro")
    @Basic(optional = true)
    private Date fecha;

    //Esta columna en principio debería contener sólo la hora de entrada, sin incluir la fecha.
    @Column(name = "fecha_entrada")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaEntrada;

    //Esta columna en prinipio debería contener sólo la hora de salida, sin incluir la fecha.
    @Column(name = "fecha_salida")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaSalida;
    
    //Conforme a la reforma sobre la LFT de mayo de 2026, se agrega el registro de horas de comida.
    @Column(name = "hm_comida_ini")
    private LocalTime comidaInicio;
    
    //Conforme a la reforma sobre la LFT de mayo de 2026, se agrega el registro de horas de comida.
    @Column(name = "hm_comida_fin")
    private LocalTime comidaFin;

    @JoinColumn(name = "id_estatus", referencedColumnName = "id_estatus")
    @ManyToOne
    private CatEstatusRegistro status;

    @JoinColumn(name = "id_empleado", referencedColumnName = "id_empleado")
    @ManyToOne(optional = false)
    private DetEmpleado empleado;
    
    @OneToOne(mappedBy = "registro", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private DetRegistroVacaciones registroVacaciones;
    
    @Override
	public int hashCode() {
    	if(this.idRegistro == null)
    		return System.identityHashCode(this);
    	
		return Objects.hash(idRegistro);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		DetRegistro other = (DetRegistro) obj;
		return Objects.equals(idRegistro, other.idRegistro);
	}

	@Override
	public String toString() {
		return "DetRegistro [idRegistro=" + idRegistro + ", fechaEntrada=" + fechaEntrada + ", fechaSalida="
				+ fechaSalida + "]";
	}
    
    public DetRegistro() {
    }
    
    public DetRegistro(Integer idRegistro) {
        this.idRegistro = idRegistro;
    }
    
    @Deprecated
    public DetRegistro(Integer idRegistro, Date fechaEntrada, Date fechaSalida, Integer idEstatus, String descripcionEstatus) {
        this.idRegistro = idRegistro;
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.status = new CatEstatusRegistro(idEstatus, descripcionEstatus, (short) 0);
    }
    
    @Deprecated
    public DetRegistro(Integer idRegistro, Date fechaEntrada, Date fechaSalida, CatEstatusRegistro status) {
    	this.idRegistro = idRegistro;
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.status = status;
    }
    
    public DetRegistro(Integer idRegistro, Date fecha, Date fechaEntrada, Date fechaSalida, CatEstatusRegistro status) {
    	this.idRegistro = idRegistro;
    	this.fecha = fecha;
    	this.fechaEntrada = fechaEntrada;
    	this.fechaSalida = fechaSalida;
    	this.status = status;
    }
    
    public Integer getIdRegistro() {
        return idRegistro;
    }
    
    public void setIdRegistro(Integer idRegistro) {
        this.idRegistro = idRegistro;
    }
    
    public Date getFecha() {
		return fecha;
	}

	public void setFecha(Date fecha) {
		this.fecha = fecha;
	}
    
    public Date getFechaEntrada() {
        return fechaEntrada;
    }
    
    public void setFechaEntrada(Date fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
    }
    
    public Date getFechaSalida() {
        return fechaSalida;
    }
    
    public void setFechaSalida(Date fechaSalida) {
        this.fechaSalida = fechaSalida;
    }
    
    public CatEstatusRegistro getStatus() {
        return status;
    }
    
    public void setStatus(CatEstatusRegistro estatus) {
        this.status = estatus;
    }
    
    public DetEmpleado getEmpleado() {
        return empleado;
    }
    
    public void setEmpleado(DetEmpleado empleado) {
        this.empleado = empleado;
    }

    public DetRegistroVacaciones getRegistroVacaciones() {
		return registroVacaciones;
    }

	public void setRegistroVacaciones(DetRegistroVacaciones registroVacaciones) {
        this.registroVacaciones = registroVacaciones;
    }

	public LocalTime getComidaInicio() {
		return comidaInicio;
	}

	public void setComidaInicio(LocalTime comidaInicio) {
		this.comidaInicio = comidaInicio;
	}

	public LocalTime getComidaFin() {
		return comidaFin;
	}

	public void setComidaFin(LocalTime comidaFin) {
		this.comidaFin = comidaFin;
	}
}
