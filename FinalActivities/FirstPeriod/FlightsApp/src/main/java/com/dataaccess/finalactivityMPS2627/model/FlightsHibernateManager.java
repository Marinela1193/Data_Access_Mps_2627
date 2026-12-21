package com.dataaccess.finalactivityMPS2627.model;

import com.dataaccess.finalactivityMPS2627.entities.JPA.Airport;
import com.dataaccess.finalactivityMPS2627.entities.JPA.Flight;
import com.dataaccess.finalactivityMPS2627.entities.JPA.Passenger;
import com.dataaccess.finalactivityMPS2627.entities.JPA.Ticket;
import com.dataaccess.finalactivityMPS2627.service.LoggerService;
import com.dataaccess.finalactivityMPS2627.util.PassengerHandler;
import com.dataaccess.finalactivityMPS2627.util.ValidationClass;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.hibernate.query.NativeQuery;
import org.hibernate.query.Query;

import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import java.io.*;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FlightsHibernateManager implements IFlightsDataManager {

    private static final String PHONE_REGEX = "^[0-9+\\-]{1,12}$";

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
        if (!ValidationClass.validIata(origin) || !ValidationClass.validIata(destination)) {
            System.out.println("Error: Origin or Destination are not valid 3-letter code.");
            LoggerService.log("Error: Origin or Destination are not valid 3-letter code.");
            return;
        }

        LocalDate localDate = ValidationClass.correctDate(date);
        if (localDate == null) {
            System.out.println("Error: invalid date format. Expected YYYY-MM-DD format.");
            LoggerService.log("Error: invalid date format. Expected YYYY-MM-DD format.");
            return;
        }

        String cleanOrigin = origin.trim().toUpperCase();
        String cleanDest = destination.trim().toUpperCase();

        try (Session session = openSession()) {
            NativeQuery myFlightsQuery = session.createNativeQuery(
                    "SELECT * FROM public.fn_showflights_mps(:origin, :destination, :travel_date)"
            );
            myFlightsQuery.setParameter("origin", cleanOrigin);
            myFlightsQuery.setParameter("destination", cleanDest);
            myFlightsQuery.setParameter("travel_date", localDate);

            List<Object[]> results = myFlightsQuery.getResultList();

            if (results.isEmpty()) {
                System.out.println("No flights found.");
                return;
            }

            for (Object[] row : results) {
                System.out.println(
                        "Flight: " + row[0] +
                                " | Departure: " + row[3] +
                                " | Arrival: " + row[4] +
                                " | Total seats: " + row[9] +
                                " | Sold tickets: " + row[10]
                );
            }
        }
    }

    //-o, --origins: Shows the airports that are the origin of a flight.
    @Override
    public void searchOrigins() {
        try(Session session = openSession()) {
            Query<Airport> myOriginsQuery = session.createQuery("SELECT DISTINCT f.source FROM Flight f ORDER BY f.source.name", Airport.class);

            List<Airport> origins = myOriginsQuery.getResultList();

            if(origins.isEmpty()){
                System.out.println("Currently there are no airports that are the origin of a flight");
                LoggerService.log("There are no airports to show");
            }else{
                for (Airport a : origins) {
                    System.out.println(a.getId() + " - " + a.getIata() + " - " + a.getName());
                }
                LoggerService.log("Airports shown successfully");

            }
        }catch (Exception e) {
            System.out.println("Error retrieving origin airports: " + e.getMessage());
            LoggerService.log("Error retrieving origin airports: " + e.getMessage());
        }
    }

    //-d, --destinations <origin>: Shows the airports that are reachable from
    //origin. Duplicated should be avoided.
    @Override
    public void showDestinations(String origin) {
        if (!ValidationClass.validIata(origin)) {
            System.out.println("Error: Origin or Destination are not valid 3-letter code.");
            LoggerService.log("Error: Origin or Destination are not valid 3-letter code.");
            return;
        }
        try(Session session = openSession()) {
            Query<Airport> myDestinationsQuery = session.createQuery("SELECT DISTINCT f.destination FROM Flight f WHERE f.source.iata = :origin ORDER BY f.destination.name");
            myDestinationsQuery.setParameter("origin", origin);

            List<Airport> destinations = myDestinationsQuery.getResultList();
            if(destinations.isEmpty()){
                System.out.println("Currently there are no airports to show");
                LoggerService.log("There are no airports to show");
            }else{
                for (Airport a : destinations) {
                    System.out.println(a.getId() + " - " + a.getIata() + " - " + a.getName());
                }
                LoggerService.log("Airports shown successfully");
            }
        }catch (Exception e) {
            System.out.println("Error retrieving destination airports: " + e.getMessage());
            LoggerService.log("Error retrieving destination airports: " + e.getMessage());
        }
    }


    public static Set<Passenger> readPassengersXML(String filename){
        //we declare the file that we are about ot read and that has been passed by the parameter
        File file = new File(filename);

        //if the file does not exist we show it
        if (!file.exists()) {
            System.out.println("Error: File does not exist");
            LoggerService.log("Error: XML file not found");
            return null;
        }

        //we declare a list of passenger to store the information read from the file
        List<com.dataaccess.finalactivityMPS2627.entities.DTO.Passenger> list = new ArrayList<>();
        try {
            SAXParser saxParser = SAXParserFactory.
                    newInstance().newSAXParser();

            PassengerHandler handler = new PassengerHandler();

            saxParser.parse(file, handler);

            //we introduce the information of our file in the list thought the method getPassengers of our handler
            list = handler.getPassengers();

        } catch (Exception e) {
            System.out.println("Error reading XML file: " + e.getMessage());
            LoggerService.log("Error parsing XML file: " + e.getMessage());
            return null;
        }

        //if the list is empty, and has no information
        if (list.isEmpty()) {
            System.out.println("Error: No passengers found in the XML file.");
            LoggerService.log("No passengers found in XML file: " + filename);
            return null;
        }

        Set<Passenger> passengers = new HashSet<>();

        //if we have information then we use a loop to retrieve every passenger of the list and add it to our BD
        for (Passenger p : passengers) {
            //if any of the compulsory fields is empty it will lead to error
            if (p.getPassportno() == null || p.getPassportno().trim().isEmpty() ||
                    p.getFirstname() == null || p.getFirstname().trim().isEmpty() ||
                    p.getLastname() == null || p.getLastname().trim().isEmpty()) {

                System.out.println("Error: Missing mandatory fields for passenger.");
                LoggerService.log("Error: mandatory fields missing.");
                return null;
            }

            //if they are not empty then we check they have been written fine
            if (!ValidationClass.validCustomerId(p.getPassportno())) {
                System.out.println("Error: Passport format incorrect");
                LoggerService.log("Error: Passport format incorrect");
                return null;
            }

            if (p.getPhone() != null && !p.getPhone().trim().isEmpty() && !p.getPhone().trim().matches(PHONE_REGEX)) {
                System.out.println("Error: Phone format incorrect");
                LoggerService.log("Error: Phone format incorrect");
                return null;
            }

            Passenger jpaPassenger = new Passenger();
            jpaPassenger.setPassportno(p.getPassportno().trim().toUpperCase());
            jpaPassenger.setFirstname(p.getFirstname().trim());
            jpaPassenger.setLastname(p.getLastname().trim());
            jpaPassenger.setAddress(p.getAddress());
            jpaPassenger.setPhone(p.getPhone());

            passengers.add(jpaPassenger);

        }
        return passengers;
    }

    @Override
    public void addPassenger(Set<Passenger> passengers) {
        if (passengers == null || passengers.isEmpty()) {
            return;
        }
        Transaction transaction = null;

        try(Session session = openSession()) {
            transaction = session.beginTransaction();
            for (Passenger passenger : passengers) {
                session.persist(passenger);
            }
            session.getTransaction().commit();
            System.out.println("Passengers inserted successfully.");
            LoggerService.log("Success passengers imported.");
        }catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            System.out.println("Error importing passengers: " + e.getMessage());
            LoggerService.log("Rollback executed: " + e.getMessage());
        }
    }
    //-b, --buy <customer id> <flight id> <date>: buy a ticket for a customer
    @Override
    public void buyTickets(String customer_id, String flight_code, String date) {
        buyTickets(customer_id, flight_code, date, false);
    }

    @Override
    public void buyTickets(String customer_id, String flight_code, String date, boolean print) {
        if (!ValidationClass.validCustomerId(customer_id)) {
            System.out.println("Customer id, the flight id and the date is empty, it must be filled.");
            LoggerService.log("Customer id, the flight id and the date is empty, it must be filled.");
            return;
        }

        if (!ValidationClass.validFlightCode(flight_code)) {
            System.out.println("Flight code, the flight code is empty, it must be filled.");
            LoggerService.log("Flight code, the flight code is empty, it must be filled.");
            return;
        }

        //we declare our date in order to validate it
        LocalDate localDate = ValidationClass.correctDate(date);
        if (localDate == null) {
            System.out.println("Error: invalid date format. Expected YYYY-MM-DD format.");
            LoggerService.log("Invalid date format. Expected YYYY-MM-DD format.");
            return;
        }

        //we check the date is not a past date
        if (ValidationClass.pastDate(localDate)) {
            System.out.println("Error: You cannot buy a ticket for an already past date");
            LoggerService.log("You cannot buy a ticket for an already past date");
            return;
        }

        String cleanCustomerId = customer_id.trim().toUpperCase();
        String cleanFlightCode = flight_code.trim().toUpperCase();

        Transaction transaction = null;

        try(Session session = openSession()) {

            Passenger passenger = session.get(Passenger.class, cleanCustomerId);
            if (passenger == null) {
                System.out.println("Error: Passenger " + cleanCustomerId + " not found.");
                LoggerService.log("Passenger not found: " + cleanCustomerId);
                return;
            }

            Flight flight = session.get(Flight.class, cleanFlightCode);
            if (flight == null) {
                System.out.println("Error: Flight " + cleanFlightCode + " not found.");
                LoggerService.log("Flight not found: " + cleanFlightCode);
                return;
            }

            Query<Long> existingTickets = session.createQuery("SELECT COUNT (t) FROM Ticket t WHERE t.passportno.passportno = :customer_id AND t.dateOfTravel = :travel_date AND t.dateOfCancellation IS NULL", Long.class);
            existingTickets.setParameter("customer_id", cleanCustomerId);
            existingTickets.setParameter("travel_date", localDate);

            Long count = existingTickets.getSingleResult();

            if(count != null && count > 0){
                System.out.println("This passenger has already bought a ticket");
                LoggerService.log("This passenger has already bought a ticket");
                return;
            }else{
                int totalSeats = flight.getPlane().getTotalSeats();

                Query<Long> myQueryTicketsSold = session.createQuery("SELECT COUNT(t) FROM Ticket t WHERE t.flightCode.flightCode = :flight_code AND t.dateOfCancellation IS NULL and t.dateOfTravel = :travel_date", Long.class);
                myQueryTicketsSold.setParameter("flight_code", cleanFlightCode);
                myQueryTicketsSold.setParameter("travel_date", localDate);
                Long soldTickets = myQueryTicketsSold.uniqueResult();

                Long freeSeats = totalSeats - (soldTickets != null ? soldTickets : 0);

                if(freeSeats <= 0){
                    System.out.println("Error: No available seats left on flight " + cleanFlightCode + " for date " + localDate);
                    LoggerService.log("No seats available for flight " + cleanFlightCode + " on " + localDate);
                }else{

                    Ticket ticketSold = new Ticket();
                    ticketSold.setPassportno(passenger);
                    ticketSold.setFlightCode(flight);
                    ticketSold.setDateOfBooking(LocalDate.now());
                    ticketSold.setDateOfTravel(localDate);
                    ticketSold.setDateOfCancellation(null);

                    transaction = session.beginTransaction();
                    session.persist(ticketSold);
                    transaction.commit();

                    System.out.println("Ticket bought successfully for passenger " + cleanCustomerId + " on flight " + cleanFlightCode);
                    LoggerService.log("Ticket bought successfully for " + cleanCustomerId);
                    Integer ticketNumber = ticketSold.getId();

                    if (print) {
                        printTicket(ticketNumber, passenger.getPassportno(), flight.getFlightCode(), Date.valueOf(localDate));
                    }
                }
            }
        }catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            System.out.println("Error buying ticket: " + e.getMessage());
            LoggerService.log("Error buying ticket: " + e.getMessage());
        }

    }

    public static void printTicket(int ticketNumber, String customerId, String flightCode, Date travelDate) {
        String fileName = "Ticket_" + ticketNumber + ".txt";
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(fileName, false)))) {
            pw.println("Ticket Number: " + ticketNumber);
            pw.println("Passenger: " + customerId);
            pw.println("Flight: " + flightCode);
            pw.println("Date: " + travelDate);
            System.out.println("Ticket exported to " + fileName);
            LoggerService.log("Ticket exported to " + fileName);
        } catch (IOException e) {
            System.out.println("Error printing ticket: " + e.getMessage());
            LoggerService.log("Error printing ticket: " + e.getMessage());
        }
    }

    @Override
    public void cancelTicket(String customer_id, String date) {

        if (!ValidationClass.validCustomerId(customer_id)) {
            System.out.println("Customer id, the flight id and the date is empty, it must be filled.");
            LoggerService.log("Customer id, the flight id and the date is empty, it must be filled.");
            return;
        }

        LocalDate localDate = ValidationClass.correctDate(date);
        if (localDate == null) {
            System.out.println("Error: invalid date format. Expected YYYY-MM-DD format.");
            LoggerService.log("Invalid date format. Expected YYYY-MM-DD format.");
            return;
        }

        if (ValidationClass.pastDate(localDate)) {
            System.out.println("Error: You cannot cancel a ticket for an already past date.");
            LoggerService.log("Past date in cancelTicket.");
            return;
        }

        String cleanCustomerId = customer_id.trim().toUpperCase();

        Transaction transaction = null;
        try(Session session = openSession()) {
            Query<Ticket> query = session.createQuery(
                    "FROM Ticket t " +
                            "WHERE t.passportno.passportno = :customer_id " +
                            "AND t.dateOfTravel = :travel_date " +
                            "AND t.dateOfCancellation IS NULL",
                    Ticket.class
            );
            query.setParameter("customer_id", cleanCustomerId);
            query.setParameter("travel_date", localDate); // Recuerda: localDate, no java.sql.Date

            Ticket ticket = query.uniqueResult();

            if (ticket == null) {
                System.out.println("The ticket was not found and couldn't be cancelled.");
                LoggerService.log("The ticket was not found and couldn't be cancelled.");
                return;
            }

            transaction = session.beginTransaction();
            ticket.setDateOfCancellation(LocalDate.now());

            session.merge(ticket);
            transaction.commit();

            System.out.println("Ticket cancelled successfully");
            LoggerService.log("Ticket cancelled successfully");

        }catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            System.out.println("Error cancellling ticket: " + e.getMessage());
            LoggerService.log("Error cancellling ticket: " + e.getMessage());
        }
    }
}
