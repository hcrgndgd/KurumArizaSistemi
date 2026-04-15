package com.JavaProje.KurumArizaSistemi.DAO;

import com.JavaProje.KurumArizaSistemi.Entities.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class RoleDAO {

    @PersistenceContext
    private EntityManager entityManager;

    public Optional<Role> findByName(String roleName) {
        return entityManager
                .createQuery("FROM Role r WHERE r.roleName = :name", Role.class)
                .setParameter("name", roleName)
                .getResultStream()
                .findFirst();
    }
}
