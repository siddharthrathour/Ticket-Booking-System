package com.railway.dao;

import com.railway.model.Train;
import com.railway.model.TrainAvailability;
import com.railway.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TrainDAO {

    // ADMIN: Add Train
    public boolean addTrain(Train train) {
        String query = "INSERT INTO trains (train_no, train_name, source, destination, total_sleeper_seats, total_ac_seats, departure_time, arrival_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, train.getTrainNo());
            pstmt.setString(2, train.getTrainName());
            pstmt.setString(3, train.getSource());
            pstmt.setString(4, train.getDestination());
            pstmt.setInt(5, train.getTotalSleeperSeats());
            pstmt.setInt(6, train.getTotalAcSeats());
            pstmt.setString(7, train.getDepartureTime());
            pstmt.setString(8, train.getArrivalTime());

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateTrainDetails(Train train) {
        String query = "UPDATE trains SET train_name=?, source=?, destination=?, total_sleeper_seats=?, total_ac_seats=?, departure_time=?, arrival_time=? WHERE train_no=?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, train.getTrainName());
            pstmt.setString(2, train.getSource());
            pstmt.setString(3, train.getDestination());
            pstmt.setInt(4, train.getTotalSleeperSeats());
            pstmt.setInt(5, train.getTotalAcSeats());
            pstmt.setString(6, train.getDepartureTime());
            pstmt.setString(7, train.getArrivalTime());
            pstmt.setInt(8, train.getTrainNo());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Train> getAllTrains() {
        List<Train> trains = new ArrayList<>();
        String query = "SELECT * FROM trains";
        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                trains.add(new Train(
                        rs.getInt("train_no"),
                        rs.getString("train_name"),
                        rs.getString("source"),
                        rs.getString("destination"),
                        rs.getInt("total_sleeper_seats"),
                        rs.getInt("total_ac_seats"),
                        rs.getString("departure_time"),
                        rs.getString("arrival_time")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return trains;
    }

    // USER: Search Trains (Basic: source to destination)
    public List<Train> searchTrains(String source, String destination) {
        List<Train> trains = new ArrayList<>();
        String query = "SELECT * FROM trains WHERE source = ? AND destination = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, source);
            pstmt.setString(2, destination);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                trains.add(new Train(
                        rs.getInt("train_no"),
                        rs.getString("train_name"),
                        rs.getString("source"),
                        rs.getString("destination"),
                        rs.getInt("total_sleeper_seats"),
                        rs.getInt("total_ac_seats"),
                        rs.getString("departure_time"),
                        rs.getString("arrival_time")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return trains;
    }

    // USER & ADMIN: Check Availability for specific date
    public TrainAvailability getAvailability(int trainNo, Date date) {
        String query = "SELECT * FROM train_availability WHERE train_no = ? AND journey_date = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, trainNo);
            pstmt.setDate(2, date);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                TrainAvailability ta = new TrainAvailability();
                ta.setId(rs.getInt("id"));
                ta.setTrainNo(rs.getInt("train_no"));
                ta.setJourneyDate(rs.getDate("journey_date"));
                ta.setAvailableSleeperSeats(rs.getInt("available_sleeper_seats"));
                ta.setAvailableAcSeats(rs.getInt("available_ac_seats"));
                ta.setStatus(rs.getString("status"));
                return ta;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Train getTrain(int trainNo) {
        String query = "SELECT * FROM trains WHERE train_no = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, trainNo);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return new Train(
                        rs.getInt("train_no"),
                        rs.getString("train_name"),
                        rs.getString("source"),
                        rs.getString("destination"),
                        rs.getInt("total_sleeper_seats"),
                        rs.getInt("total_ac_seats"),
                        rs.getString("departure_time"),
                        rs.getString("arrival_time"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // ADMIN: Update Train (Cancel / Change Date)
    public boolean updateTrainStatus(int trainNo, Date date, String status) {
        try (Connection conn = DBConnection.getConnection()) {
            String checkQuery = "SELECT id FROM train_availability WHERE train_no = ? AND journey_date = ?";
            PreparedStatement checkStmt = conn.prepareStatement(checkQuery);
            checkStmt.setInt(1, trainNo);
            checkStmt.setDate(2, date);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                String update = "UPDATE train_availability SET status = ? WHERE train_no = ? AND journey_date = ?";
                PreparedStatement uStmt = conn.prepareStatement(update);
                uStmt.setString(1, status);
                uStmt.setInt(2, trainNo);
                uStmt.setDate(3, date);
                return uStmt.executeUpdate() > 0;
            } else {
                Train t = getTrain(trainNo);
                if (t == null)
                    return false;

                String insert = "INSERT INTO train_availability (train_no, journey_date, available_sleeper_seats, available_ac_seats, status) VALUES (?, ?, ?, ?, ?)";
                PreparedStatement iStmt = conn.prepareStatement(insert);
                iStmt.setInt(1, trainNo);
                iStmt.setDate(2, date);
                iStmt.setInt(3, t.getTotalSleeperSeats());
                iStmt.setInt(4, t.getTotalAcSeats());
                iStmt.setString(5, status);
                return iStmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ADMIN: Update Availability (Increase/Decrease seats)
    // Updated to accept sleeper and ac seats separately.
    // If one is -1, we assume no change (or simplified to update both if provided).
    // For now, let's assume admin provides both.
    public boolean updateSeats(int trainNo, Date date, int sleeperSeats, int acSeats) {
        try (Connection conn = DBConnection.getConnection()) {
            String checkQuery = "SELECT id FROM train_availability WHERE train_no = ? AND journey_date = ?";
            PreparedStatement checkStmt = conn.prepareStatement(checkQuery);
            checkStmt.setInt(1, trainNo);
            checkStmt.setDate(2, date);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                String update = "UPDATE train_availability SET available_sleeper_seats = ?, available_ac_seats = ? WHERE train_no = ? AND journey_date = ?";
                PreparedStatement uStmt = conn.prepareStatement(update);
                uStmt.setInt(1, sleeperSeats);
                uStmt.setInt(2, acSeats);
                uStmt.setInt(3, trainNo);
                uStmt.setDate(4, date);
                return uStmt.executeUpdate() > 0;
            } else {
                Train t = getTrain(trainNo);
                if (t == null)
                    return false;

                String insert = "INSERT INTO train_availability (train_no, journey_date, available_sleeper_seats, available_ac_seats, status) VALUES (?, ?, ?, ?, 'RUNNING')";
                PreparedStatement iStmt = conn.prepareStatement(insert);
                iStmt.setInt(1, trainNo);
                iStmt.setDate(2, date);
                iStmt.setInt(3, sleeperSeats);
                iStmt.setInt(4, acSeats);
                return iStmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
