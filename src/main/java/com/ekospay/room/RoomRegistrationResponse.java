package com.ekospay.room;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;

record RoomRegistrationResponse(@JsonValue List<RegisteredRoom> rooms) {}
