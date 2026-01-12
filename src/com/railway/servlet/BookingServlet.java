package com.railway.servlet;

import com.railway.dao.BookingDAO;
import com.railway.dao.TrainDAO;
import com.railway.model.Booking;
import com.railway.model.Passenger;
import com.railway.model.Train;
import com.railway.model.User;
import java.io.IOException;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/BookingServlet")
public class BookingServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private BookingDAO bookingDAO;
    private TrainDAO trainDAO;

    public void init() {
        bookingDAO = new BookingDAO();
        trainDAO = new TrainDAO();
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("user_login.html");
            return;
        }
        User user = (User) session.getAttribute("user");

        if ("myBookings".equals(action)) {
            java.util.List<Booking> bookings = bookingDAO.getBookingsByUsername(user.getUsername());

            if (!"true".equals(request.getParameter("fragment"))) {
                response.setContentType("text/html");
                response.getWriter().println(
                        "<html><link rel='stylesheet' href='style.css'><body class='user-page'><div class='container card'><h2>My Bookings</h2>");
            } else {
                response.setContentType("text/html"); // still html
            }

            if (bookings.isEmpty()) {
                response.getWriter().println("<p>No bookings found.</p>");
            } else {
                response.getWriter().println(
                        "<table border='1' style='width:100%'><tr><th>PNR</th><th>Train No</th><th>Date</th><th>Passengers</th><th>Class</th><th>Status</th><th>Action</th></tr>");

                for (Booking b : bookings) {
                    // Status logic: DB might have null for confirmed (default)
                    String status = "CONFIRMED";
                    if ("CANCELLED".equalsIgnoreCase(b.getStatus())) {
                        status = "CANCELLED";
                    }

                    String color = "CONFIRMED".equals(status) ? "green" : "red";

                    response.getWriter().println("<tr>");
                    response.getWriter().println("<td>" + b.getPnr() + "</td>");
                    response.getWriter().println("<td>" + b.getTrainNo() + "</td>");
                    response.getWriter().println("<td>" + b.getJourneyDate() + "</td>");
                    response.getWriter().println("<td>" + b.getNoOfPassengers() + "</td>");
                    response.getWriter().println("<td>" + b.getClassType() + "</td>");
                    response.getWriter().println("<td style='color:" + color + "'>" + status + "</td>");

                    // Cancel Action
                    if ("CONFIRMED".equals(status)) {
                        // Using a form for POST request to cancel
                        response.getWriter().println("<td>");
                        response.getWriter().println(
                                "<form action='BookingServlet' method='POST' style='margin:0;' onsubmit='return confirm(\"Are you sure you want to cancel this ticket?\");'>");
                        response.getWriter().println("<input type='hidden' name='action' value='cancel'>");
                        response.getWriter().println("<input type='hidden' name='pnr' value='" + b.getPnr() + "'>");
                        response.getWriter().println(
                                "<button type='submit' class='danger' style='padding:5px 10px; font-size:0.8rem;'>Cancel</button>");
                        response.getWriter().println("</form>");
                        response.getWriter().println("</td>");
                    } else {
                        response.getWriter().println("<td>-</td>");
                    }
                    response.getWriter().println("</tr>");
                }
                response.getWriter().println("</table>");
            }
            if (!"true".equals(request.getParameter("fragment"))) {
                response.getWriter()
                        .println(
                                "<br><a href='user_dashboard.html' class='button secondary'>Back</a></div></body></html>");
            }
        } else if ("viewTicket".equals(action)) {
            String pnr = request.getParameter("pnr");
            Booking b = bookingDAO.getBookingByPNR(pnr);

            response.setContentType("text/html");
            response.getWriter().println(
                    "<html><link rel='stylesheet' href='style.css'><body class='user-page'><div class='container card'><h2>Ticket Details</h2>");

            if (b != null) {
                // Fetch passengers
                List<Passenger> passengers = bookingDAO.getPassengersByPNR(pnr);
                // Fetch Train Details
                Train t = trainDAO.getTrain(b.getTrainNo());

                response.getWriter().println("<div class='ticket-info'>");
                response.getWriter().println("<p><strong>PNR:</strong> " + b.getPnr() + "</p>");
                response.getWriter().println("<p><strong>Train:</strong> " + b.getTrainNo() + " - "
                        + (t != null ? t.getTrainName() : "Unknown") + "<br>");
                response.getWriter().println((t != null ? t.getSource() + " (" + t.getDepartureTime() + ")" : "")
                        + " -> " + (t != null ? t.getDestination() + " (" + t.getArrivalTime() + ")" : "") + "</p>");
                response.getWriter().println("<p><strong>Journey Date:</strong> " + b.getJourneyDate() + "</p>");
                response.getWriter().println("<p><strong>Class:</strong> " + b.getClassType() + "</p>");
                response.getWriter().println("<p><strong>Status:</strong> " + b.getStatus() + "</p>");
                response.getWriter().println("</div>");

                response.getWriter().println("<h3>Passengers</h3>");
                response.getWriter().println("<table border='1'><tr><th>Name</th><th>Age</th></tr>");
                for (Passenger p : passengers) {
                    response.getWriter().println("<tr><td>" + p.getName() + "</td><td>" + p.getAge() + "</td></tr>");
                }
                response.getWriter().println("</table>");

            } else {
                response.getWriter().println("<p>Invalid PNR.</p>");
            }
            response.getWriter().println(
                    "<br><a href='user_dashboard.html' class='button secondary'>Back</a></div></body></html>");
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("user_login.html");
            return;
        }
        User user = (User) session.getAttribute("user");

        if ("book".equals(action)) {
            int trainNo = Integer.parseInt(request.getParameter("trainNo"));
            Date date = Date.valueOf(request.getParameter("date"));
            int passengerCount = Integer.parseInt(request.getParameter("passengerCount"));
            String classType = request.getParameter("classType"); // "SL" or "AC"

            if (passengerCount > 5) {
                response.sendRedirect("user_dashboard.html?error=too_many_passengers");
                return;
            }

            String[] names = new String[passengerCount];
            int[] ages = new int[passengerCount];

            for (int i = 0; i < passengerCount; i++) {
                names[i] = request.getParameter("name_" + i);
                ages[i] = Integer.parseInt(request.getParameter("age_" + i));
            }

            Booking booking = new Booking();
            booking.setUsername(user.getUsername());
            booking.setTrainNo(trainNo);
            booking.setJourneyDate(date);
            booking.setNoOfPassengers(passengerCount);
            booking.setClassType(classType);

            String pnr = bookingDAO.bookTicket(booking, names, ages);

            if (pnr != null && !pnr.equals("WAITLIST")) {
                response.sendRedirect("user_dashboard.html?success=booked&pnr=" + pnr);
            } else {
                response.sendRedirect("user_dashboard.html?error=booking_failed");
            }

        } else if ("cancel".equals(action)) {
            String pnr = request.getParameter("pnr");
            boolean success = bookingDAO.cancelTicket(pnr);

            if (success) {
                response.sendRedirect("user_dashboard.html?success=cancelled");
            } else {
                response.sendRedirect("user_dashboard.html?error=cancellation_failed");
            }
        }
    }
}
