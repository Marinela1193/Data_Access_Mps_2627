package com.dataaccess.finalactivityMPS2627.model;

import com.dataaccess.finalactivityMPS2627.entities.JPA.Passenger;
import com.dataaccess.finalactivityMPS2627.service.LoggerService;
import com.dataaccess.finalactivityMPS2627.util.ValidationClass;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.time.LocalDate;
import java.util.Set;

public class FlightsJDBCManager implements IFlightsDataManager{

    @Override
    public void searchFlights(String origin, String destination, String date) {
        LocalDate localDate = ValidationClass.correctDate(date);
        String sql = "{call fn_showflights_mps(?, ?, ?)}";

        try (Connection conn = ConnectionSQLManager.getConnection();
             CallableStatement cstm = conn.prepareCall(sql)) {

            cstm.setString(1, origin.trim().toUpperCase());
            cstm.setString(2, destination.trim().toUpperCase());
            cstm.setDate(3, Date.valueOf(localDate));

            try (ResultSet rs = cstm.executeQuery()) {
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println(
                            "Flight: " + rs.getString(1) +
                                    " | Departure: " + rs.getString(4) +
                                    " | Arrival: " + rs.getString(5) +
                                    " | Total seats: " + rs.getInt(10) +
                                    " | Sold tickets: " + rs.getInt(11)
                    );
                }
                if (!found) {
                    System.out.println("No flights found for " + origin + " -> " + destination + " on " + localDate);
                    LoggerService.log("No Flights found for " + origin + " -> " + destination + " on " + localDate);
                } else {
                    LoggerService.log("Success searchFlights");
                }
            }
        } catch (SQLException | ClassNotFoundException e) {
            System.out.println("Database error: " + e.getMessage());
            LoggerService.log("Error in searchFlights: " + e.getMessage());
        }
    }

    @Override
    public void searchOrigins() {
        String sql = "SELECT DISTINCT a.code, a.iata, a.name FROM flights f " +
                "INNER JOIN airports a ON f.source = a.code " +
                "ORDER BY a.name";

        try (Connection conn = ConnectionSQLManager.getConnection();
             PreparedStatement pstm = conn.prepareStatement(sql);
             ResultSet rs = pstm.executeQuery()) {

            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println(rs.getString("iata") + " - " + rs.getString("name"));
            }
            if (!found) {
                System.out.println("There are no origins in the database");
                LoggerService.log("There are no origins in the database");
            } else {
                LoggerService.log("Success searchOrigins");
            }
        } catch (SQLException | ClassNotFoundException e) {
            System.out.println("Database error: " + e.getMessage());
            LoggerService.log("Error in searchOrigins: " + e.getMessage());
        }
    }

    @Override
    public void showDestinations(String origin) {
        String sql = "SELECT DISTINCT a_dest.code, a_dest.iata, a_dest.name " +
                "FROM flights f " +
                "INNER JOIN airports a_orig ON f.source = a_orig.code " +
                "INNER JOIN airports a_dest ON f.destination = a_dest.code " +
                "WHERE a_orig.iata = ?";

        try (Connection conn = ConnectionSQLManager.getConnection();
             PreparedStatement pstm = conn.prepareStatement(sql)) {

            pstm.setString(1, origin.trim().toUpperCase());
            try (ResultSet rs = pstm.executeQuery()) {
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println(rs.getString("iata") + " - " + rs.getString("name"));
                }
                if (!found) {
                    System.out.println("No destinations found from origin: " + origin);
                    LoggerService.log("No destinations found from origin: " + origin);
                } else {
                    LoggerService.log("Success showDestinations for origin: " + origin);
                }
            }
        } catch (SQLException | ClassNotFoundException e) {
            System.out.println("Database error: " + e.getMessage());
            LoggerService.log("Error in showDestinations: " + e.getMessage());
        }
    }

    @Override
    public void addPassenger(Set<Passenger> passengers) {
        if (passengers == null || passengers.isEmpty()) {
            return;
        }

        String sql = "INSERT INTO passengers (passportno, firstname, lastname, address, phone) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = ConnectionSQLManager.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement pst = conn.prepareStatement(sql)) {
                for (Passenger p : passengers) {
                    pst.setString(1, p.getPassportno().trim().toUpperCase());
                    pst.setString(2, p.getFirstname().trim());
                    pst.setString(3, p.getLastname().trim());

                    if (p.getAddress() == null || p.getAddress().trim().isEmpty()) {
                        pst.setNull(4, Types.VARCHAR);
                    } else {
                        pst.setString(4, p.getAddress().trim());
                    }

                    if (p.getPhone() == null || p.getPhone().trim().isEmpty()) {
                        pst.setNull(5, Types.VARCHAR);
                    } else {
                        pst.setString(5, p.getPhone().trim());
                    }

                    pst.executeUpdate();
                }
                conn.commit();
                System.out.println("Passengers inserted successfully");
                LoggerService.log("Success passengers imported.");

            } catch (SQLException ex) {
                conn.rollback();
                System.out.println("Transaction rolled back: " + ex.getMessage());
                LoggerService.log("Rollback executed: " + ex.getMessage());
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException | ClassNotFoundException e) {
            System.out.println("Database error: " + e.getMessage());
            LoggerService.log("Database connection error: " + e.getMessage());
        }
    }

    @Override
    public void buyTickets(String customer_id, String flight_code, String date) {
        buyTickets(customer_id, flight_code, date, false);
    }

    @Override
    public void buyTickets(String customer_id, String flight_code, String date, boolean print) {
        LocalDate localDate = ValidationClass.correctDate(date);
        String cleanCustomerId = customer_id.trim().toUpperCase();
        String cleanFlightCode = flight_code.trim().toUpperCase();
        Date travelDate = Date.valueOf(localDate);

        String sqlCheckPassenger = "SELECT t.ticket_number FROM tickets t " +
                "WHERE t.passportno = ? AND t.date_of_travel = ? AND t.date_of_cancellation IS NULL";
        String sqlTotalSeats = "SELECT p.total_seats FROM flights f " +
                "INNER JOIN planes p ON f.plane = p.plane_id WHERE f.flight_code = ?";
        String sqlSoldTickets = "SELECT COUNT(*) AS sold_tickets FROM tickets t " +
                "WHERE t.flight_code = ? AND t.date_of_travel = ? AND t.date_of_cancellation IS NULL";

        try (Connection conn = ConnectionSQLManager.getConnection()) {
            try (PreparedStatement psmt = conn.prepareStatement(sqlCheckPassenger)) {
                psmt.setString(1, cleanCustomerId);
                psmt.setDate(2, travelDate);
                try (ResultSet rs = psmt.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("Customer id: " + cleanCustomerId + " cannot buy another ticket for this date");
                        LoggerService.log("Customer id: " + cleanCustomerId + " cannot buy another ticket for this date");
                        return;
                    }
                }
            }

            int totalSeats = 0;
            try (PreparedStatement psSeats = conn.prepareStatement(sqlTotalSeats)) {
                psSeats.setString(1, cleanFlightCode);
                try (ResultSet rsSeats = psSeats.executeQuery()) {
                    if (rsSeats.next()) {
                        totalSeats = rsSeats.getInt(1);
                    } else {
                        System.out.println("Error: Flight " + cleanFlightCode + " does not exist.");
                        LoggerService.log("Error: Flight " + cleanFlightCode + " does not exist.");
                        return;
                    }
                }
            }

            int soldTickets = 0;
            try (PreparedStatement psTickets = conn.prepareStatement(sqlSoldTickets)) {
                psTickets.setString(1, cleanFlightCode);
                psTickets.setDate(2, travelDate);
                try (ResultSet rsTickets = psTickets.executeQuery()) {
                    if (rsTickets.next()) {
                        soldTickets = rsTickets.getInt("sold_tickets");
                    }
                }
            }

            if (totalSeats - soldTickets <= 0) {
                System.out.println("Error: No available seats left on flight " + cleanFlightCode + " for date " + travelDate);
                LoggerService.log("No seats available for flight " + cleanFlightCode + " on " + travelDate);
                return;
            }

            String sqlSellTicket = "INSERT INTO tickets (passportno, flight_code, date_of_booking, date_of_travel) VALUES (?, ?, CURRENT_DATE, ?)";
            conn.setAutoCommit(false);

            try (PreparedStatement psSellTicket = conn.prepareStatement(sqlSellTicket, Statement.RETURN_GENERATED_KEYS)) {
                psSellTicket.setString(1, cleanCustomerId);
                psSellTicket.setString(2, cleanFlightCode);
                psSellTicket.setDate(3, travelDate);

                int rowsAffected = psSellTicket.executeUpdate();
                if (rowsAffected > 0) {
                    int ticketNumber = -1;
                    try (ResultSet generatedKeys = psSellTicket.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            ticketNumber = generatedKeys.getInt(1);
                        }
                    }
                    conn.commit();
                    System.out.println("Ticket successfully purchased for customer " + cleanCustomerId + " on flight " + cleanFlightCode);
                    LoggerService.log("Ticket bought: Customer " + cleanCustomerId + ", Flight " + cleanFlightCode + ", Date " + travelDate);

                    if (print && ticketNumber != -1) {
                        printTicket(ticketNumber, cleanCustomerId, cleanFlightCode, localDate);
                    }
                } else {
                    conn.rollback();
                    System.out.println("Error: The ticket could not be purchased.");
                    LoggerService.log("Failed to buy ticket: No rows affected.");
                }
            } catch (SQLException ex) {
                conn.rollback();
                System.out.println("Error purchasing ticket: " + ex.getMessage());
                LoggerService.log("Rollback in buyTickets: " + ex.getMessage());
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException | ClassNotFoundException e) {
            System.out.println("Database error: " + e.getMessage());
            LoggerService.log("Database error in buyTickets: " + e.getMessage());
        }
    }

    @Override
    public void cancelTicket(String customer_id, String date) {
        LocalDate localDate = ValidationClass.correctDate(date);
        String cleanCustomerId = customer_id.trim().toUpperCase();
        Date travelDate = Date.valueOf(localDate);

        String sqlSelect = "SELECT ticket_number FROM tickets " +
                "WHERE passportno = ? AND date_of_travel = ? AND date_of_cancellation IS NULL";
        String sqlUpdate = "UPDATE tickets SET date_of_cancellation = CURRENT_DATE WHERE ticket_number = ?";

        try (Connection conn = ConnectionSQLManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmSelect = conn.prepareStatement(sqlSelect);
                 PreparedStatement pstmUpdate = conn.prepareStatement(sqlUpdate)) {

                pstmSelect.setString(1, cleanCustomerId);
                pstmSelect.setDate(2, travelDate);

                try (ResultSet rsSelect = pstmSelect.executeQuery()) {
                    if (rsSelect.next()) {
                        int ticketNumber = rsSelect.getInt("ticket_number");
                        pstmUpdate.setInt(1, ticketNumber);
                        int rowsAffected = pstmUpdate.executeUpdate();

                        if (rowsAffected > 0) {
                            conn.commit();
                            System.out.println("Ticket cancelled successfully.");
                            LoggerService.log("Ticket cancelled.");
                        } else {
                            conn.rollback();
                            System.out.println("Error: Ticket not found.");
                            LoggerService.log("Ticket failed to cancel.");
                        }
                    } else {
                        conn.rollback();
                        System.out.println("Error: Ticket number for this passenger and date not found.");
                        LoggerService.log("Ticket number for this passenger and date not found.");
                    }
                }
            } catch (SQLException ex) {
                conn.rollback();
                System.out.println("Error cancelling ticket: " + ex.getMessage());
                LoggerService.log("Rollback in cancelTicket: " + ex.getMessage());
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException | ClassNotFoundException e) {
            System.out.println("Database error: " + e.getMessage());
            LoggerService.log("Database error in cancelTicket: " + e.getMessage());
        }
    }

    private void printTicket(int ticketNumber, String customerId, String flightCode, LocalDate travelDate) {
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
}
