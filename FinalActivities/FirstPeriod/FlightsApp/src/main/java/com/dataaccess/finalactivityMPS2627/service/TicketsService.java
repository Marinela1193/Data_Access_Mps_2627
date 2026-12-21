package com.dataaccess.finalactivityMPS2627.service;

import com.dataaccess.finalactivityMPS2627.model.FlightsHibernateManager;
import com.dataaccess.finalactivityMPS2627.model.IFlightsDataManager;
import com.dataaccess.finalactivityMPS2627.util.ValidationClass;

import java.time.LocalDate;

public class TicketsService {

    private static final IFlightsDataManager dataManager = new FlightsHibernateManager();

    public static void buyTickets(String customer_id, String flight_code, String date) {
        buyTickets(customer_id, flight_code, date, false);
    }

    public static void buyTickets(String customer_id, String flight_code, String date, boolean print) {

        //we validate the parameters received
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
        dataManager.buyTickets(customer_id, flight_code, date, print);

    }

    public static void cancelTicket(String customer_id, String date){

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

        dataManager.cancelTicket(customer_id, date);
    }
}
