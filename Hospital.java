package com.gov.register.model;

import java.sql.Timestamp;

/**
 * Represents an accredited hospital or health center in the hospitals table.
 */
public class Hospital {

    private int hospitalId;
    private String registrationCode;
    private String name;
    private String hospitalType;
    private String district;
    private String stateName;
    private String contactNumber;
    private Timestamp createdAt;

    public Hospital() {
    }

    public Hospital(int hospitalId, String registrationCode, String name, String hospitalType,
                    String district, String stateName, String contactNumber) {
        this.hospitalId = hospitalId;
        this.registrationCode = registrationCode;
        this.name = name;
        this.hospitalType = hospitalType;
        this.district = district;
        this.stateName = stateName;
        this.contactNumber = contactNumber;
    }

    public int getHospitalId() {
        return hospitalId;
    }

    public void setHospitalId(int hospitalId) {
        this.hospitalId = hospitalId;
    }

    public String getRegistrationCode() {
        return registrationCode;
    }

    public void setRegistrationCode(String registrationCode) {
        this.registrationCode = registrationCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getHospitalType() {
        return hospitalType;
    }

    public void setHospitalType(String hospitalType) {
        this.hospitalType = hospitalType;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getStateName() {
        return stateName;
    }

    public void setStateName(String stateName) {
        this.stateName = stateName;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        if (hospitalId <= 0) {
            return name == null ? "" : name;
        }
        return name + " (" + registrationCode + ")";
    }
}
