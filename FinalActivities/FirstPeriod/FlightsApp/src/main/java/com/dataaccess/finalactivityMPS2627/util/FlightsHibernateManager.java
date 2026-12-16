package com.dataaccess.finalactivityMPS2627.util;

import com.dataaccess.finalactivityMPS2627.entities.Passenger;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FlightsHibernateManager implements IFlightsDataManager {

    private static SessionFactory sessionFactory = null;

    public static Session openSession() {
        try {
            if (sessionFactory == null) {
                Logger.getLogger("org.hibernate").setLevel(Level.SEVERE);
                sessionFactory = new Configuration().configure().buildSessionFactory();
            }

            Session session = sessionFactory.openSession();
            if (session == null) {
                throw new RuntimeException("Error opening Hibernate session!");
            }
            return session;

        } catch (Exception e) {
            throw new RuntimeException("Database connection error: " + e.getMessage(), e);
        }
    }

    // Equivalente a isConnectionEstablished() del profesor
    public static boolean isConnectionEstablished() {
        try (Session session = openSession()) {
            return session != null && session.isConnected();
        } catch (Exception e) {
            return false;
        }
    }

    public static void closeSessionFactory() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }

    @Override
    public void searchFlights(String origin, String destination, String date) {

    }

    @Override
    public void searchOrigins() {

    }

    @Override
    public void showDestinations(String origin) {

    }

    @Override
    public void addPassenger(Set<Passenger> passengers) {
        Session session = openSession();
        session.beginTransaction();
        for(Passenger passenger : passengers)
            session.persist(passenger);
        session.getTransaction().commit();
    }

    @Override
    public void buyTickets(String customer_id, String flight_code, String date) {

    }

    @Override
    public void buyTickets(String customer_id, String flight_code, String date, boolean print) {

    }

    @Override
    public void cancelTicket(String customer_id, String date) {

    }
}
