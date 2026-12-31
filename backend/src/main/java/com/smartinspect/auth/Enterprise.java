package com.smartinspect.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "enterprise")
class Enterprise {
    @Id @Column(length = 64) private String code;
    @Column(nullable = false, length = 120) private String name;
    @Column(nullable=false) private boolean enabled=true;
    @Column(name="trial_started_at") private OffsetDateTime trialStartedAt;
    @Column(name="trial_ends_at") private OffsetDateTime trialEndsAt;
    @Column(name="trial_device_limit",nullable=false) private int trialDeviceLimit=25;
    @Column(name="trial_user_limit",nullable=false) private int trialUserLimit=10;
    @Column(name="trial_plan",nullable=false,length=30) private String trialPlan="TRIAL";
    @Column(name="contact_email",length=254) private String contactEmail;
    protected Enterprise() {}
    Enterprise(String code, String name) { this.code = code; this.name = name; }
    Enterprise(String code,String name,OffsetDateTime trialStartedAt,OffsetDateTime trialEndsAt,String contactEmail){this.code=code;this.name=name;this.trialStartedAt=trialStartedAt;this.trialEndsAt=trialEndsAt;this.contactEmail=contactEmail;}
    String getCode() { return code; }
    String getName(){return name;} boolean isEnabled(){return enabled;} OffsetDateTime getTrialStartedAt(){return trialStartedAt;} OffsetDateTime getTrialEndsAt(){return trialEndsAt;} int getTrialDeviceLimit(){return trialDeviceLimit;} int getTrialUserLimit(){return trialUserLimit;} String getTrialPlan(){return trialPlan;} String getContactEmail(){return contactEmail;}
    void disable(){enabled=false;} void enable(){enabled=true;}
}
