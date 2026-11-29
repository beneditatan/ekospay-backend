package com.ekospay.owner;

public class OwnerEmailAlreadyExistsException extends RuntimeException {
    public OwnerEmailAlreadyExistsException() {
        super("An owner with this email already exists.");
    }
}
