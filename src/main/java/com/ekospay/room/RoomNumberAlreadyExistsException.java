package com.ekospay.room;

public class RoomNumberAlreadyExistsException extends RuntimeException {
    RoomNumberAlreadyExistsException() {
        super("A room with this number already exists in the property.");
    }
}
