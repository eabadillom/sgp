package mx.com.ferbo.util;

import java.sql.Connection;
import java.sql.SQLException;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hibernate.Session;
import org.hibernate.internal.SessionImpl;

public class EntityManagerUtil {
	private static Logger log = LogManager.getLogger(EntityManagerUtil.class);

	protected static String PERSIST_UNIT = "sgpPU";
    protected static EntityManagerFactory emf = null;

    public static EntityManager getEntityManager() {
    	if(emf == null)
    		emf = Persistence.createEntityManagerFactory(PERSIST_UNIT);
        return emf.createEntityManager();
    }
    public static Connection getConnection() {
    	
    	Connection connection;
    	Session session = EntityManagerUtil.getEntityManager().unwrap(Session.class);
    	SessionImpl sessionImpl = (SessionImpl) session;
    	connection = sessionImpl.connection();
    	return connection;
    }
	public static void close(Connection connection) {
		try {
			if (connection != null && !connection.isClosed()) {
				connection.close();
			}
		} catch (SQLException ex) {
			log.error("Problema al cerrar el objeto Connection.", ex);
		} catch (Exception ex) {
			log.error("Problema general al cerrar el objeto Connection.", ex);
		} finally {
			connection = null;
		}
	}
	
	public static void close(EntityManager em) {
		if(em == null)
			return;
		
		if(em.isOpen())
			em.close();
		em = null;
		return;
	}
	
	public static void rollback(EntityManager em) {
		if(em == null)
			return;
		
		if(em.isOpen() == false)
			return;
		
		em.getTransaction().rollback();
	}

	/**
     * Limpia la caché de segundo nivel (global) para una entidad específica.
     */
    public static <T> void limpiarCacheGlobal(Class<T> claseEntidad, Object id) {
        if (emf != null && claseEntidad != null && id != null) {
            emf.getCache().evict(claseEntidad, id);
        }
    }

    /**
     * Limpia toda la caché de primer nivel de un EntityManager activo.
     */
    public static void limpiarCacheSesion(EntityManager em) {
        if (em != null && em.isOpen()) {
            em.clear();
        }
    }

    /**
     * Fuerza a que una entidad gestionada se recargue desde la base de datos.
     */
    public static <T> T refrescarEntidad(EntityManager em, T entidad) {
        if (em != null && em.isOpen() && entidad != null) {
            if (em.getTransaction().isActive()) {
                em.flush();
            }
            if (em.contains(entidad)) {
                em.refresh(entidad);
            }
        }
        return entidad;
    }
}
