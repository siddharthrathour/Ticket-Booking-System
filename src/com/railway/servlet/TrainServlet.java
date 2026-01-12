package com.railway.servlet;

import java.io.IOException;
import java.sql.Date;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.railway.dao.BookingDAO;
import com.railway.dao.TrainDAO;
import com.railway.model.Train;
import com.railway.model.TrainAvailability;

@WebServlet("/TrainServlet")
public class TrainServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private TrainDAO trainDAO;
    private BookingDAO bookingDAO;

    public void init() {
        trainDAO = new TrainDAO();
        bookingDAO = new BookingDAO();
        try {
            com.railway.util.SchemaMigrator.main(null);
            System.out.println("TrainServlet initialized successfully.");
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");

        if ("add".equals(action)) {
            // Admin Add Train
            System.out.println("DEBUG: Add Train Action Triggered");
            System.out.println("DEBUG: slSeats parameter: " + request.getParameter("slSeats"));
            System.out.println("DEBUG: acSeats parameter: " + request.getParameter("acSeats"));

            int trainNo = Integer.parseInt(request.getParameter("trainNo"));
            String trainName = request.getParameter("trainName");
            String source = request.getParameter("source");
            String destination = request.getParameter("destination");
            int slSeats = Integer.parseInt(request.getParameter("slSeats"));
            int acSeats = Integer.parseInt(request.getParameter("acSeats"));
            String departureTime = request.getParameter("departureTime");
            String arrivalTime = request.getParameter("arrivalTime");

            Train train = new Train(trainNo, trainName, source, destination, slSeats, acSeats, departureTime,
                    arrivalTime);
            trainDAO.addTrain(train);

            // Initialize availability for the next 10 days
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            for (int i = 0; i < 10; i++) {
                Date d = new Date(cal.getTimeInMillis());
                // valid check: updateSeats inserts if not exists, effectively initializing it
                trainDAO.updateSeats(trainNo, d, slSeats, acSeats);
                cal.add(Calendar.DAY_OF_YEAR, 1);
            }

            response.sendRedirect("admin_dashboard.html?msg=train_added");

        } else if ("updateStatus".equals(action)) {
            // Admin Update Status (Cancel)
            int trainNo = Integer.parseInt(request.getParameter("trainNo"));
            Date date = Date.valueOf(request.getParameter("date"));
            String status = request.getParameter("status"); // "CANCELLED" or "RUNNING"

            trainDAO.updateTrainStatus(trainNo, date, status);
            response.sendRedirect("admin_dashboard.html?msg=status_updated");

        } else if ("updateSeats".equals(action)) {
            // Admin Update Seats
            int trainNo = Integer.parseInt(request.getParameter("trainNo"));
            Date date = Date.valueOf(request.getParameter("date"));
            int slSeats = Integer.parseInt(request.getParameter("slSeats"));
            int acSeats = Integer.parseInt(request.getParameter("acSeats"));

            trainDAO.updateSeats(trainNo, date, slSeats, acSeats);
            response.sendRedirect("admin_dashboard.html?msg=seats_updated");

        } else if ("updateDetails".equals(action)) {
            // Admin Update Train Details
            int trainNo = Integer.parseInt(request.getParameter("trainNo"));
            String trainName = request.getParameter("trainName");
            String source = request.getParameter("source");
            String destination = request.getParameter("destination");
            int slSeats = Integer.parseInt(request.getParameter("slSeats"));
            int acSeats = Integer.parseInt(request.getParameter("acSeats"));
            String departureTime = request.getParameter("departureTime");
            String arrivalTime = request.getParameter("arrivalTime");

            Train train = new Train(trainNo, trainName, source, destination, slSeats, acSeats, departureTime,
                    arrivalTime);
            if (trainDAO.updateTrainDetails(train)) {
                response.sendRedirect("admin_dashboard.html?msg=details_updated");
            } else {
                response.sendRedirect("admin_dashboard.html?error=update_failed");
            }
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");

        if ("viewAllStatus".equals(action)) {
            List<Train> allTrains = trainDAO.getAllTrains();
            response.setContentType("text/html");
            response.getWriter().println(
                    "<html><link rel='stylesheet' href='style.css'><body class='admin-page'><div class='container card'><h2>All Trains Status (Next 5 Days)</h2>");

            response.getWriter().println(
                    "<table border='1'><tr><th>Train No</th><th>Date</th><th>Status</th></tr>");

            for (Train t : allTrains) {
                Calendar cal = Calendar.getInstance();
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);

                for (int i = 0; i < 5; i++) {
                    Date currentDate = new Date(cal.getTimeInMillis());
                    TrainAvailability ta = trainDAO.getAvailability(t.getTrainNo(), currentDate);

                    String status;
                    String color;

                    if (ta != null) {
                        status = ta.getStatus();
                        color = "RUNNING".equalsIgnoreCase(status) ? "green" : "red";
                    } else {
                        status = "N/A";
                        color = "gray";
                    }

                    response.getWriter().println("<tr>");
                    response.getWriter().println("<td>" + t.getTrainNo() + "</td>");
                    response.getWriter().println("<td>" + currentDate + "</td>");
                    response.getWriter()
                            .println("<td style='color:" + color + "; font-weight:bold;'>" + status + "</td>");
                    response.getWriter().println("</tr>");

                    cal.add(Calendar.DAY_OF_YEAR, 1);
                }
            }
            response.getWriter().println("</table>");
            response.getWriter().println(
                    "<br><a href='admin_dashboard.html' class='button secondary'>Back</a></div></body></html>");

        } else if ("search".equals(action) || "viewStatus".equals(action)) {
            String source = request.getParameter("source");
            String destination = request.getParameter("destination");
            String dateStr = request.getParameter("date");
            String trainNoStr = request.getParameter("trainNo");

            List<Train> trains = new ArrayList<>();
            if (trainNoStr != null && !trainNoStr.trim().isEmpty()) {
                // Search by Train No
                try {
                    int trainNo = Integer.parseInt(trainNoStr);
                    Train t = trainDAO.getTrain(trainNo);
                    if (t != null) {
                        trains.add(t);
                    }
                } catch (NumberFormatException e) {
                }
            } else if (source != null && !source.trim().isEmpty() && destination != null
                    && !destination.trim().isEmpty()) {
                // Search by Source/Dest
                trains = trainDAO.searchTrains(source, destination);
            } else if (dateStr != null && !dateStr.trim().isEmpty()) {
                // Search by Date ONLY (Show All)
                trains = trainDAO.getAllTrains();
            }

            response.setContentType("text/html");
            response.getWriter().println(
                    "<html><link rel='stylesheet' href='style.css'><body class='user-page'><div class='container card'><h2>Search Results</h2>");
            if (trains.isEmpty()) {
                response.getWriter().println("<p>No trains found.</p>");
            } else {
                response.getWriter().println(
                        "<table border='1'><tr><th>Train No</th><th>Name</th><th>Source</th><th>Dest</th><th>Departure</th><th>Arrival</th><th>Status</th><th>Sleeper Seats</th><th>AC Seats</th><th>Action</th></tr>");
                for (Train t : trains) {
                    // Determine Status
                    String status = "RUNNING"; // Default
                    if (dateStr != null && !dateStr.isEmpty()) {
                        TrainAvailability ta = trainDAO.getAvailability(t.getTrainNo(), Date.valueOf(dateStr));
                        if (ta != null) {
                            status = ta.getStatus();
                        }
                    }

                    response.getWriter().println("<tr>");
                    response.getWriter().println("<td>" + t.getTrainNo() + "</td>");
                    response.getWriter().println("<td>" + t.getTrainName() + "</td>");
                    response.getWriter().println("<td>" + t.getSource() + "</td>");
                    response.getWriter().println("<td>" + t.getDestination() + "</td>");
                    response.getWriter()
                            .println("<td>" + (t.getDepartureTime() != null ? t.getDepartureTime() : "N/A") + "</td>");
                    response.getWriter()
                            .println("<td>" + (t.getArrivalTime() != null ? t.getArrivalTime() : "N/A") + "</td>");

                    // Status Color
                    String color = "RUNNING".equalsIgnoreCase(status) ? "green" : "red";
                    response.getWriter()
                            .println("<td style='color:" + color + "; font-weight:bold;'>" + status + "</td>");

                    response.getWriter().println("<td>" + t.getTotalSleeperSeats() + "</td>");
                    response.getWriter().println("<td>" + t.getTotalAcSeats() + "</td>");

                    // Action Button
                    if ("RUNNING".equalsIgnoreCase(status)) {
                        response.getWriter().println("<td><a href='TrainServlet?action=check&trainNo=" + t.getTrainNo()
                                + "&date=" + dateStr + "'>Check Avail</a></td>");
                    } else {
                        response.getWriter().println("<td>Cancelled</td>");
                    }

                    response.getWriter().println("</tr>");
                }
                response.getWriter().println("</table>");
            }
            response.getWriter()
                    .println("<br><a href='user_dashboard.html' class='button secondary'>Back</a></div></body></html>");

        } else if ("check".equals(action)) {
            int trainNo = Integer.parseInt(request.getParameter("trainNo"));
            Date date = Date.valueOf(request.getParameter("date"));

            TrainAvailability ta = trainDAO.getAvailability(trainNo, date);

            response.setContentType("text/html");
            response.getWriter().println(
                    "<html><link rel='stylesheet' href='style.css'><body class='user-page'><div class='container card'><h2>Availability</h2>");
            if (ta != null) {
                response.getWriter().println("<p>Train: " + ta.getTrainNo() + "</p>");
                response.getWriter().println("<p>Date: " + ta.getJourneyDate() + "</p>");
                response.getWriter().println("<p>Status: " + ta.getStatus() + "</p>");
                response.getWriter()
                        .println("<table border='1'><tr><th>Class</th><th>Available Seats</th><th>Action</th></tr>");

                // Sleeper Row
                response.getWriter().println("<tr><td>Sleeper (SL)</td><td>" + ta.getAvailableSleeperSeats() + "</td>");
                if ("RUNNING".equals(ta.getStatus()) && ta.getAvailableSleeperSeats() > 0) {
                    response.getWriter().println("<td><a href='user_dashboard.html?book=true&trainNo=" + trainNo
                            + "&date=" + date + "&class=SL'>Book SL</a></td>");
                } else {
                    response.getWriter().println("<td>N/A</td>");
                }
                response.getWriter().println("</tr>");

                // AC Row
                response.getWriter().println("<tr><td>AC</td><td>" + ta.getAvailableAcSeats() + "</td>");
                if ("RUNNING".equals(ta.getStatus()) && ta.getAvailableAcSeats() > 0) {
                    response.getWriter().println("<td><a href='user_dashboard.html?book=true&trainNo=" + trainNo
                            + "&date=" + date + "&class=AC'>Book AC</a></td>");
                } else {
                    response.getWriter().println("<td>N/A</td>");
                }
                response.getWriter().println("</tr></table>");

            } else {
                response.getWriter().println("<p>Info not available.</p>");
            }
            response.getWriter()
                    .println("<br><a href='user_dashboard.html' class='button secondary'>Back</a></div></body></html>");

        } else if ("viewStatus".equals(action)) {
            String trainNoStr = request.getParameter("trainNo");
            String dateStr = request.getParameter("date");
            Date date = (dateStr != null && !dateStr.isEmpty()) ? Date.valueOf(dateStr)
                    : new Date(System.currentTimeMillis());

            response.setContentType("text/html");
            response.getWriter().println(
                    "<html><link rel='stylesheet' href='style.css'><body class='admin-page'><div class='container card'><h2>Train Status</h2>");

            if (trainNoStr == null || trainNoStr.trim().isEmpty()) {
                // Show ALL Trains for specific date
                List<Train> allTrains = trainDAO.getAllTrains();
                response.getWriter().println("<h3>All Trains Status for " + date + "</h3>");
                response.getWriter().println(
                        "<table border='1'><tr><th>Train No</th><th>Name</th><th>Status</th><th>Avail SL</th><th>Avail AC</th><th>Booked</th></tr>");

                for (Train t : allTrains) {
                    TrainAvailability ta = trainDAO.getAvailability(t.getTrainNo(), date);
                    String status = (ta != null) ? ta.getStatus() : "RUNNING"; // Default
                    int sl = (ta != null) ? ta.getAvailableSleeperSeats() : t.getTotalSleeperSeats();
                    int ac = (ta != null) ? ta.getAvailableAcSeats() : t.getTotalAcSeats();
                    int booked = bookingDAO.getBookedTicketCount(t.getTrainNo(), date);

                    String color = "RUNNING".equalsIgnoreCase(status) ? "green" : "red";

                    response.getWriter().println("<tr>");
                    response.getWriter().println("<td>" + t.getTrainNo() + "</td>");
                    response.getWriter().println("<td>" + t.getTrainName() + "</td>");
                    response.getWriter().println("<td style='color:" + color + "'>" + status + "</td>");
                    response.getWriter().println("<td>" + sl + "</td>");
                    response.getWriter().println("<td>" + ac + "</td>");
                    response.getWriter().println("<td>" + booked + "</td>");
                    response.getWriter().println("</tr>");
                }
                response.getWriter().println("</table>");

            } else {
                // Show Next 5 Days for Specific Train
                int trainNo = Integer.parseInt(trainNoStr);
                response.getWriter().println("<h3>Status for Train " + trainNo + " (Next 5 Days)</h3>");
                response.getWriter().println(
                        "<table border='1'><tr><th>Date</th><th>Status</th><th>Avail SL</th><th>Avail AC</th><th>Booked</th></tr>");

                java.util.Calendar cal = java.util.Calendar.getInstance();
                cal.setTime(date);

                for (int i = 0; i < 5; i++) {
                    Date currentDate = new Date(cal.getTimeInMillis());
                    TrainAvailability ta = trainDAO.getAvailability(trainNo, currentDate);
                    int booked = bookingDAO.getBookedTicketCount(trainNo, currentDate);

                    // If no availability record, assume default/running
                    String status = "RUNNING";
                    int sl = -1;
                    int ac = -1;

                    if (ta != null) {
                        status = ta.getStatus();
                        sl = ta.getAvailableSleeperSeats();
                        ac = ta.getAvailableAcSeats();
                    } else {
                        // Fetch defaults
                        Train t = trainDAO.getTrain(trainNo);
                        if (t != null) {
                            sl = t.getTotalSleeperSeats();
                            ac = t.getTotalAcSeats();
                        }
                    }

                    String color = "RUNNING".equalsIgnoreCase(status) ? "green" : "red";

                    response.getWriter().println("<tr>");
                    response.getWriter().println("<td>" + currentDate + "</td>");
                    response.getWriter().println("<td style='color:" + color + "'>" + status + "</td>");
                    response.getWriter().println("<td>" + (sl == -1 ? "N/A" : sl) + "</td>");
                    response.getWriter().println("<td>" + (ac == -1 ? "N/A" : ac) + "</td>");
                    response.getWriter().println("<td>" + booked + "</td>");
                    response.getWriter().println("</tr>");

                    // Next day
                    cal.add(java.util.Calendar.DAY_OF_MONTH, 1);
                }
                response.getWriter().println("</table>");
            }

            response.getWriter().println(
                    "<br><a href='admin_dashboard.html' class='button secondary'>Back</a></div></body></html>");
        }
    }
}
