package com.dataaccess.finalactivityMPS2627.util;

import com.dataaccess.finalactivityMPS2627.model.Passenger;
import com.dataaccess.finalactivityMPS2627.service.LoggerService;

import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import java.io.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public interface IFlightsDataManager {
    void searchFlights(String origin, String destination, String date);

    void searchOrigins();

    void showDestinations(String origin);

    void addPassenger(String filename);

    void buyTickets(String customer_id, String flight_code, String date);

    void buyTickets(String customer_id, String flight_code, String date, boolean print);

    void cancelTicket(String customer_id, String date);
}
