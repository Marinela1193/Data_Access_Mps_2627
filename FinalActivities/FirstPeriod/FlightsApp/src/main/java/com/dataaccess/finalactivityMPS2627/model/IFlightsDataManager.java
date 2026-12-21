package com.dataaccess.finalactivityMPS2627.model;

import com.dataaccess.finalactivityMPS2627.entities.JPA.Passenger;

import java.util.Set;

public interface IFlightsDataManager {
    void searchFlights(String origin, String destination, String date);

    void searchOrigins();

    void showDestinations(String origin);

    void addPassenger(Set<Passenger> passengers);

    void buyTickets(String customer_id, String flight_code, String date);

    void buyTickets(String customer_id, String flight_code, String date, boolean print);

    void cancelTicket(String customer_id, String date);
}
