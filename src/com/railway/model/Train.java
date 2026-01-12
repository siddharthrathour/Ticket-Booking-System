package com.railway.model;

public class Train {
    private int trainNo;
    private String trainName;
    private String source;
    private String destination;
    private int totalSleeperSeats;
    private int totalAcSeats;
    private String departureTime;
    private String arrivalTime;

    public Train() {
    }

    public Train(int trainNo, String trainName, String source, String destination, int totalSleeperSeats,
            int totalAcSeats, String departureTime, String arrivalTime) {
        this.trainNo = trainNo;
        this.trainName = trainName;
        this.source = source;
        this.destination = destination;
        this.totalSleeperSeats = totalSleeperSeats;
        this.totalAcSeats = totalAcSeats;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
    }

    public Train(int trainNo, String trainName, String source, String destination, int totalSleeperSeats,
            int totalAcSeats) {
        this(trainNo, trainName, source, destination, totalSleeperSeats, totalAcSeats, "N/A", "N/A");
    }

    public int getTrainNo() {
        return trainNo;
    }

    public void setTrainNo(int trainNo) {
        this.trainNo = trainNo;
    }

    public String getTrainName() {
        return trainName;
    }

    public void setTrainName(String trainName) {
        this.trainName = trainName;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public int getTotalSleeperSeats() {
        return totalSleeperSeats;
    }

    public void setTotalSleeperSeats(int totalSleeperSeats) {
        this.totalSleeperSeats = totalSleeperSeats;
    }

    public int getTotalAcSeats() {
        return totalAcSeats;
    }

    public void setTotalAcSeats(int totalAcSeats) {
        this.totalAcSeats = totalAcSeats;
    }

    public String getDepartureTime() {
        return departureTime;
    }

    public void setDepartureTime(String departureTime) {
        this.departureTime = departureTime;
    }

    public String getArrivalTime() {
        return arrivalTime;
    }

    public void setArrivalTime(String arrivalTime) {
        this.arrivalTime = arrivalTime;
    }
}
