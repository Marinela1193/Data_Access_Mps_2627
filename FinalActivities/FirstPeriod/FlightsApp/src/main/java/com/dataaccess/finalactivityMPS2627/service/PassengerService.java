package com.dataaccess.finalactivityMPS2627.service;

import com.dataaccess.finalactivityMPS2627.entities.DTO.Passenger;
import com.dataaccess.finalactivityMPS2627.model.FlightsHibernateManager;
import com.dataaccess.finalactivityMPS2627.model.IFlightsDataManager;
import com.dataaccess.finalactivityMPS2627.util.PassengerHandler;
import com.dataaccess.finalactivityMPS2627.util.ValidationClass;

import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PassengerService {

    //we declare a variable to check that the phone number is valid
    private static final String PHONE_REGEX = "^[0-9+\\-]{1,12}$";
    private static final IFlightsDataManager dataManager = new FlightsHibernateManager();

    public static void readPassengersXML(String filename){
        //we declare the file that we are about ot read and that has been passed by the parameter
        File file = new File(filename);

        //if the file does not exist we show it
        if (!file.exists()) {
            System.out.println("Error: File does not exist");
            LoggerService.log("Error: XML file not found");
            return;
        }

        //we declare a list of passenger to store the information read from the file
        List<Passenger> list;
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
            return;
        }

        //if the list is empty, and has no information
        if (list.isEmpty()) {
            System.out.println("Error: No passengers found in the XML file.");
            LoggerService.log("No passengers found in XML file: " + filename);
            return;
        }

        Set<Passenger> passengers = new HashSet<>();

        //if we have information then we use a loop to retrieve every passenger of the list and add it to our BD
        for (Passenger p : list) {
            //if any of the compulsory fields is empty it will lead to error
            if (p.getPassportNo() == null || p.getPassportNo().trim().isEmpty() ||
                    p.getFirstName() == null || p.getFirstName().trim().isEmpty() ||
                    p.getLastName() == null || p.getLastName().trim().isEmpty()) {

                System.out.println("Error: Missing mandatory fields for passenger.");
                LoggerService.log("Error: mandatory fields missing.");
                return;
            }

            //if they are not empty then we check they have been written fine
            if (!ValidationClass.validCustomerId(p.getPassportNo())) {
                System.out.println("Error: Passport format incorrect");
                LoggerService.log("Error: Passport format incorrect");
                return;
            }

            if (p.getPhone() != null && !p.getPhone().trim().isEmpty() && !p.getPhone().trim().matches(PHONE_REGEX)) {
                System.out.println("Error: Phone format incorrect");
                LoggerService.log("Error: Phone format incorrect");
                return;
            }
            passengers.add(p);

        }
        addPassenger(passengers);
    }

    //method to add a passenger through an XML file and using the SAX method
    public static void addPassenger(Set<Passenger> passengers) {

        if (passengers == null || passengers.isEmpty()) {
            return;
        }
        dataManager.addPassenger(passengers);
    }
}

