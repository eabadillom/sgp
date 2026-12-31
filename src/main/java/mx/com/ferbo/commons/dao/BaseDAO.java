package mx.com.ferbo.commons.dao;

import java.util.List;
import java.util.Map;

import javax.persistence.CacheRetrieveMode;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.NoResultException;
import javax.persistence.TypedQuery;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.formula.functions.T;

import mx.com.ferbo.util.EntityManagerUtil;
import mx.com.ferbo.util.SGPException;

public abstract class BaseDAO<MODEL, PK> {
	
	private static Logger log = LogManager.getLogger(BaseDAO.class);
	
	protected Class<MODEL> modelClass;
	protected static EntityManagerFactory emf = null;
	
	public BaseDAO(Class<MODEL> modelClass) {
		this.modelClass = modelClass;
	}
	
	public EntityManager getEntityManager() {
		EntityManager em = null;
		try {
			em = EntityManagerUtil.getEntityManager();
		} catch(Exception ex) {
			log.error("Problema para obtener el entity manager...", ex);
		}
		
		return em;
	}
	
	public MODEL buscarPorId(PK id) {
		MODEL model = null;
		
		EntityManager em = null;
		
		try {
			em = EntityManagerUtil.getEntityManager();
			model = em.find(modelClass, id);
			
			if (model != null) {
	            em.refresh(model);
	        }
			
		} catch(Exception ex) {
			log.warn("Problema para obtener el elemento por ID: {}", id);
		} finally {
			EntityManagerUtil.close(em);
		}
		
		return model;
	}
	
	
	public synchronized void guardar(MODEL model) throws SGPException {
		EntityManager em = null;
		try {
			log.info("Guardando objeto {}: {}", this.modelClass, model);
			em = getEntityManager();
			em.getTransaction().begin();
			em.persist(model);
			em.getTransaction().commit();
			log.info("Objeto {} guardado correctamente: {}", this.modelClass, model);
		} catch(Exception ex) {
			rollback(em);
			log.error("Problema para guardar el objeto {}: {}\n{}", this.modelClass, model, ex);
			throw new SGPException("Error al guardar en la base de datos.");
		} finally {
			close(em);
		}
		
	}
	public synchronized void actualizar(MODEL model)throws SGPException {
		EntityManager em = null;
		try {
			log.info("Actualizando objeto {}: {}", this.modelClass, model);
			em = getEntityManager();
			em.getTransaction().begin();
			model = em.merge(model);
			em.getTransaction().commit();
			log.info("Objeto {} actualizado correctamente: {}", this.modelClass, model);
		} catch(Exception ex) {
			rollback(em);
			log.error("Problema para actualizar el objeto {}: {}\n{}", this.modelClass, model, ex);
			throw new SGPException("Error al actualizar en la base de datos.");
		} finally {
			close(em);
		}
	}
	
	public synchronized void eliminar(MODEL model) throws SGPException {
		EntityManager em = null;
		try {
			log.info("Eliminando objeto: {}", model);
			em = getEntityManager();
			em.getTransaction().begin();
			em.remove(em.contains(model) ? model : em.merge(model));
			em.getTransaction().commit();
			log.info("Objeto eliminado correctamente: {}", model);
		} catch(Exception ex) {
			this.rollback(em);
			log.error("Probleam para eliminar el objeto: " + model, ex);
                        throw new SGPException("Error al eliminar en la base de datos.");
		} finally {
			this.close(em);
		}
	}
	
	public synchronized void close(EntityManager em) {
		if(em == null)
			return;
		
		if(em.isOpen())
			em.close();
		em = null;
		return;
	}
	
	public synchronized void rollback(EntityManager em) {
		if(em == null)
			return;
		
		if(em.isOpen() == false)
			return;
		
		em.getTransaction().rollback();
	}

	/**
	 * Busca un único objeto fresco desde la BD pasándole el JPQL, el :id
	 * y un mapa opcional con parámetros adicionales.
	 */
	public MODEL buscarUnoFresco(String jpql, PK id, Map<String, Object> parametrosExtra) throws NoResultException{
		// 1. Limpiamos la caché global (L2) para la entidad principal
		EntityManagerUtil.limpiarCacheGlobal(modelClass, id);

		EntityManager em = EntityManagerUtil.getEntityManager();
		try {
			// 2. Limpiamos la caché de sesión (L1) del EntityManager actual
			EntityManagerUtil.limpiarCacheSesion(em);

			TypedQuery<MODEL> query = em.createQuery(jpql, modelClass);
			
			// Asignamos el :id principal si viene informado
			if (id != null) {
				query.setParameter("id", id);
			}

			// Asignamos los parámetros adicionales si existen
			if (parametrosExtra != null && !parametrosExtra.isEmpty()) {
				for (Map.Entry<String, Object> entry : parametrosExtra.entrySet()) {
					query.setParameter(entry.getKey(), entry.getValue());
				}
			}

			// 3. Obligamos a JPA/Hibernate a ir directo a la BD ignorando cachés
			query.setHint("javax.persistence.cache.retrieveMode", CacheRetrieveMode.BYPASS);
			query.setHint("org.hibernate.cacheable", false);

			return query.getSingleResult();
		} finally {
			EntityManagerUtil.close(em);
		}
	}

	public List<MODEL> buscarListaFresca(String jpql, Map<String, Object> parametros) {
		EntityManager em = EntityManagerUtil.getEntityManager();
		try {
			// 1. Limpia cualquier residuo en la caché de primer nivel (L1) de este EntityManager
			EntityManagerUtil.limpiarCacheSesion(em);

			TypedQuery<MODEL> query = em.createQuery(jpql, modelClass);

			// 2. Asigna los parámetros si existen
			if (parametros != null && !parametros.isEmpty()) {
				for (Map.Entry<String, Object> entry : parametros.entrySet()) {
					query.setParameter(entry.getKey(), entry.getValue());
				}
			}

			// 3. Obliga a JPA a ignorar la caché de segundo nivel (L2) y leer directo de la BD
			query.setHint("javax.persistence.cache.retrieveMode", CacheRetrieveMode.BYPASS);
			// Si usas propiedades nativas de Hibernate, también puedes agregar:
			query.setHint("org.hibernate.cacheable", false);

			return query.getResultList();
		} finally {
			EntityManagerUtil.close(em);
		}
	}

}
