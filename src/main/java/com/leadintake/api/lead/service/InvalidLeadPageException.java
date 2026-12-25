package com.leadintake.api.lead.service;

/** The requested offset exceeds the JPA integer offset contract. */
public final class InvalidLeadPageException extends RuntimeException {
    public InvalidLeadPageException() {
        super("Page offset exceeds the supported database range.");
    }
}
