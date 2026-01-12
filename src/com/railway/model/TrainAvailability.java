package com.railway.model;

import java.sql.Date;

public class TrainAvailability {
    private int id;
    private int trainNo;
    private Date journeyDate;
    private int availableSleeperSeats;
    private int availableAcSeats;
    private String status; // "RUNNING" or "CANCELLED"

    public TrainAvailability() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getTrainNo() {
        return trainNo;
    }

    public void setTrainNo(int trainNo) {
        this.trainNo = trainNo;
    }

    public Date getJourneyDate() {
        return journeyDate;
    }

    public void setJourneyDate(Date journeyDate) {
        this.journeyDate = journeyDate;
    }

    public int getAvailableSleeperSeats() {
        return availableSleeperSeats;
    }

    public void setAvailableSleeperSeats(int availableSleeperSeats) {
        this.availableSleeperSeats = availableSleeperSeats;
    }

    public int getAvailableAcSeats() {
        return availableAcSeats;
    }

    public void setAvailableAcSeats(int availableAcSeats) {
        this.availableAcSeats = availableAcSeats;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
