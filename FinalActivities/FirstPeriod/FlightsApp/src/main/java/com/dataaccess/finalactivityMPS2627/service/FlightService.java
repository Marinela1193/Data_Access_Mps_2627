package com.dataaccess.finalactivityMPS2627.service;

import com.dataaccess.finalactivityMPS2627.model.FlightsHibernateManager;
import com.dataaccess.finalactivityMPS2627.model.IFlightsDataManager;
import com.dataaccess.finalactivityMPS2627.util.ValidationClass;

import java.time.LocalDate;

public class FlightService {

    private static final IFlightsDataManager dataManager = new FlightsHibernateManager();

    public static void searchFlights(String origin, String destination, String date) {

        //we validate the parameters received with the validation class created
        if (!ValidationClass.validIata(origin) || !ValidationClass.validIata(destination)) {
            System.out.println("Error: Origin or Destination are not valid 3-letter code should be written");
            LoggerService.log("Error: Origin or Destination are not valid 3-letter code should be written");
            return;
        }

        //We declare the date so we can validate it and check that it has been written correctly and clean it
        LocalDate localDate = ValidationClass.correctDate(date);
        if (localDate == null) {
            System.out.println("Error: invalid date format. Expected YYYY-MM-DD format.");
            LoggerService.log("Error: invalid date format. Expected YYYY-MM-DD format.");
            return;
        }
        dataManager.searchFlights(origin, destination, date);
    }

    //method to search and show the origins where a flight is departing from
    public static void searchOrigins() {
        dataManager.searchOrigins();
    }

    //method to show the destinations depending on the origin
    public static void showDestinations(String origin) {

        //we validate that the IATA code received is written correctly
        if (!ValidationClass.validIata(origin)) {
            System.out.println("Error: Origin must be a valid 3-letter IATA code.");
            LoggerService.log("Error: invalid IATA code in showDestinations: " + origin);
            return;
        }

        dataManager.showDestinations(origin);
    }

}
