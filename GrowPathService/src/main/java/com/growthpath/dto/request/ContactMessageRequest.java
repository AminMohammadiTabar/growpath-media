package com.growthpath.dto.request;

/** Raw values from the contact form, validated by the contact service. */
public record ContactMessageRequest(String name, String phone, String subject, String email, String message) {
    /** Excludes all submitted personal information from string representations. */
    @Override
    public String toString() {
        return "ContactMessageRequest";
    }
}
