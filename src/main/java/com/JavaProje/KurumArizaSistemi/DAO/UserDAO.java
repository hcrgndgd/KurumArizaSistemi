package com.JavaProje.KurumArizaSistemi.DAO;

import com.JavaProje.KurumArizaSistemi.Entities.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class UserDAO {

    private static final Logger logger = LoggerFactory.getLogger(UserDAO.class);

    @PersistenceContext
    private EntityManager entityManager;

    public void save(User user) {
        logger.debug("UserDAO.save() - email={}", user.getEmail());
        entityManager.persist(user);
    }

    public void update(User user) {
        logger.debug("UserDAO.update() - userId={}", user.getUserId());
        entityManager.merge(user);
    }

    public Optional<User> findByEmail(String email) {
        logger.debug("UserDAO.findByEmail() - email={}", email);
        return entityManager
                .createQuery("FROM User u WHERE u.email = :email", User.class)
                .setParameter("email", email)
                .getResultStream()
                .findFirst();
    }

    public Optional<User> findByVerificationToken(String token) {
        logger.debug("UserDAO.findByVerificationToken() - token={}", token);
        return entityManager
                .createQuery("FROM User u WHERE u.verificationToken = :token", User.class)
                .setParameter("token", token)
                .getResultStream()
                .findFirst();
    }

    public boolean existsByEmail(String email) {
        Long count = entityManager
                .createQuery("SELECT COUNT(u) FROM User u WHERE u.email = :email", Long.class)
                .setParameter("email", email)
                .getSingleResult();
        return count != null && count > 0;
    }
}
