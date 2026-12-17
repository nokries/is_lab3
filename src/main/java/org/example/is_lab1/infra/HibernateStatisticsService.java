package org.example.is_lab1.infra;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.stereotype.Component;


@Component
public class HibernateStatisticsService {

    private final EntityManagerFactory emf;

    public HibernateStatisticsService(EntityManagerFactory emf) {
        this.emf = emf;
    }

    public Statistics getStatistics() {
        return emf.unwrap(SessionFactory.class).getStatistics();
    }
}
