package com.railway.dao;

import com.railway.model.Booking;
import com.railway.util.DBConnection;
import java.sql.*;
import com.railway.model.Passenger;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BookingDAO {

    public String bookTicket(Booking booking, String[] passengerNames, int[] passengerAges) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Start Transaction

            // 1. Check Availability for Class
            String colName = "SL".equals(booking.getClassType()) ? "available_sleeper_seats" : "available_ac_seats";
            String availQuery = "SELECT " + colName
                    + " FROM train_availability WHERE train_no = ? AND journey_date = ?";
            PreparedStatement availStmt = conn.prepareStatement(availQuery);
            availStmt.setInt(1, booking.getTrainNo());
            availStmt.setDate(2, booking.getJourneyDate());
            ResultSet rs = availStmt.executeQuery();

            int currentSeats = 0;
            boolean recordExists = false;

            // NOTE: We need to know if the record exists to decide UPDATE vs INSERT
            // strategy
            // But we also need to know BOTH seat counts if we are inserting for the first
            // time.
            // Simplified logic: If record doesn't exist, we fetch defaults from Trains
            // table.

            if (rs.next()) {
                currentSeats = rs.getInt(colName);
                recordExists = true;
            } else {
                // Fetch defaults
                String trainQuery = "SELECT total_sleeper_seats, total_ac_seats FROM trains WHERE train_no = ?";
                PreparedStatement tStmt = conn.prepareStatement(trainQuery);
                tStmt.setInt(1, booking.getTrainNo());
                ResultSet trs = tStmt.executeQuery();
                if (trs.next()) {
                    if ("SL".equals(booking.getClassType())) {
                        currentSeats = trs.getInt("total_sleeper_seats");
                    } else {
                        currentSeats = trs.getInt("total_ac_seats");
                    }
                    // We will insert later
                } else {
                    conn.rollback();
                    return null; // Train invalid
                }
            }

            if (currentSeats < booking.getNoOfPassengers()) {
                conn.rollback();
                return "WAITLIST";
            }

            // 2. Generate PNR
            String pnr = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            booking.setPnr(pnr);

            // 3. Insert Booking
            String bookQuery = "INSERT INTO bookings (pnr, username, train_no, journey_date, no_of_passengers, class_type) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement bookStmt = conn.prepareStatement(bookQuery);
            bookStmt.setString(1, pnr);
            bookStmt.setString(2, booking.getUsername());
            bookStmt.setInt(3, booking.getTrainNo());
            bookStmt.setDate(4, booking.getJourneyDate());
            bookStmt.setInt(5, booking.getNoOfPassengers());
            bookStmt.setString(6, booking.getClassType());
            bookStmt.executeUpdate();

            // 4. Insert Passengers
            String passQuery = "INSERT INTO passengers (pnr, name, age) VALUES (?, ?, ?)";
            PreparedStatement passStmt = conn.prepareStatement(passQuery);
            for (int i = 0; i < booking.getNoOfPassengers(); i++) {
                passStmt.setString(1, pnr);
                passStmt.setString(2, passengerNames[i]);
                passStmt.setInt(3, passengerAges[i]);
                passStmt.addBatch();
            }
            passStmt.executeBatch();

            // 5. Update Availability
            if (recordExists) {
                String updateAvail = "UPDATE train_availability SET " + colName + " = " + colName
                        + " - ? WHERE train_no = ? AND journey_date = ?";
                PreparedStatement updateStmt = conn.prepareStatement(updateAvail);
                updateStmt.setInt(1, booking.getNoOfPassengers());
                updateStmt.setInt(2, booking.getTrainNo());
                updateStmt.setDate(3, booking.getJourneyDate());
                updateStmt.executeUpdate();
            } else {
                // Need to insert row with defaults for OTHER class and decremented value for
                // THIS class.
                // Fetch defaults again (inefficient but safe)
                String trainQuery = "SELECT total_sleeper_seats, total_ac_seats FROM trains WHERE train_no = ?";
                PreparedStatement tStmt = conn.prepareStatement(trainQuery);
                tStmt.setInt(1, booking.getTrainNo());
                ResultSet trs = tStmt.executeQuery();
                int slSeats = 0;
                int acSeats = 0;
                if (trs.next()) {
                    slSeats = trs.getInt("total_sleeper_seats");
                    acSeats = trs.getInt("total_ac_seats");
                }

                if ("SL".equals(booking.getClassType())) {
                    slSeats -= booking.getNoOfPassengers();
                } else {
                    acSeats -= booking.getNoOfPassengers();
                }

                String insertAvail = "INSERT INTO train_availability (train_no, journey_date, available_sleeper_seats, available_ac_seats, status) VALUES (?, ?, ?, ?, 'RUNNING')";
                PreparedStatement insertStmt = conn.prepareStatement(insertAvail);
                insertStmt.setInt(1, booking.getTrainNo());
                insertStmt.setDate(2, booking.getJourneyDate());
                insertStmt.setInt(3, slSeats);
                insertStmt.setInt(4, acSeats);
                insertStmt.executeUpdate();
            }

            conn.commit();
            return pnr;

        } catch (SQLException e) {
            e.printStackTrace();
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            return null;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public boolean cancelTicket(String pnr) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Get Booking Details
            String getDetails = "SELECT train_no, journey_date, no_of_passengers, status, class_type FROM bookings WHERE pnr = ?";
            PreparedStatement getStmt = conn.prepareStatement(getDetails);
            getStmt.setString(1, pnr);
            ResultSet rs = getStmt.executeQuery();

            if (rs.next()) {
                if ("CANCELLED".equals(rs.getString("status"))) {
                    conn.rollback();
                    return false; // Already cancelled
                }

                int trainNo = rs.getInt("train_no");
                Date date = rs.getDate("journey_date");
                int seats = rs.getInt("no_of_passengers");
                String classType = rs.getString("class_type");

                // 2. Update Booking Status
                String updateBook = "UPDATE bookings SET status = 'CANCELLED' WHERE pnr = ?";
                PreparedStatement upStmt = conn.prepareStatement(updateBook);
                upStmt.setString(1, pnr);
                upStmt.executeUpdate();

                // 3. Restore Availability
                String colName = "SL".equals(classType) ? "available_sleeper_seats" : "available_ac_seats";
                String restoreAvail = "UPDATE train_availability SET " + colName + " = " + colName
                        + " + ? WHERE train_no = ? AND journey_date = ?";
                PreparedStatement restStmt = conn.prepareStatement(restoreAvail);
                restStmt.setInt(1, seats);
                restStmt.setInt(2, trainNo);
                restStmt.setDate(3, date);
                restStmt.executeUpdate();

                conn.commit();
                return true;
            } else {
                conn.rollback();
                return false; // Invalid PNR
            }

        } catch (SQLException e) {
            e.printStackTrace();
            if (conn != null)
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                }
            return false;
        } finally {
            if (conn != null)
                try {
                    conn.close();
                } catch (SQLException e) {
                }
        }
    }

    public java.util.List<Booking> getBookingsByUsername(String username) {
        java.util.List<Booking> list = new java.util.ArrayList<>();
        String query = "SELECT * FROM bookings WHERE username = ? ORDER BY booking_date DESC";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Booking b = new Booking();
                b.setPnr(rs.getString("pnr"));
                b.setUsername(rs.getString("username"));
                b.setTrainNo(rs.getInt("train_no"));
                b.setJourneyDate(rs.getDate("journey_date"));
                b.setNoOfPassengers(rs.getInt("no_of_passengers"));
                b.setClassType(rs.getString("class_type"));
                b.setBookingDate(rs.getTimestamp("booking_date"));
                b.setStatus(rs.getString("status"));
                list.add(b);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // ADMIN: Count total passengers booked for a train on a date (active bookings
    // only)
    public int getBookedTicketCount(int trainNo, Date date) {
        String query = "SELECT SUM(no_of_passengers) FROM bookings WHERE train_no = ? AND journey_date = ? AND status = 'CONFIRMED'"; // Assuming
                                                                                                                                      // CONFIRMED
                                                                                                                                      // is
                                                                                                                                      // default
                                                                                                                                      // logic
                                                                                                                                      // for
                                                                                                                                      // active
        // But status might be null in DB if not set, let's check schema/inserts.
        // In insert: status is NOT set in values list in bookTicket!
        // Wait, step 45 view: "INSERT INTO bookings ... VALUES (?, ?, ?, ?, ?, ?)" -> 6
        // params.
        // Columns: pnr, username, train_no, journey_date, no_of_passengers, class_type.
        // Status column is NOT inserted. Default in DB? Likely 'CONFIRMED' or
        // generated.
        // Cancel logic sets it to 'CANCELLED'.
        // So we should check for status IS NULL OR status != 'CANCELLED'.

        query = "SELECT SUM(no_of_passengers) FROM bookings WHERE train_no = ? AND journey_date = ? AND (status IS NULL OR status != 'CANCELLED')";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, trainNo);
            pstmt.setDate(2, date);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public Booking getBookingByPNR(String pnr) {
        String query = "SELECT * FROM bookings WHERE pnr = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, pnr);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                Booking b = new Booking();
                b.setPnr(rs.getString("pnr"));
                b.setUsername(rs.getString("username"));
                b.setTrainNo(rs.getInt("train_no"));
                b.setJourneyDate(rs.getDate("journey_date"));
                b.setNoOfPassengers(rs.getInt("no_of_passengers"));
                b.setClassType(rs.getString("class_type"));
                b.setBookingDate(rs.getTimestamp("booking_date"));
                b.setStatus(rs.getString("status"));
                return b;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Passenger> getPassengersByPNR(String pnr) {
        List<Passenger> passengers = new ArrayList<>();
        String query = "SELECT name, age FROM passengers WHERE pnr = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, pnr);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                passengers.add(new Passenger(rs.getString("name"), rs.getInt("age")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return passengers;
    }
}
