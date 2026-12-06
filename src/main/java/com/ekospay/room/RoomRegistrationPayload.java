package com.ekospay.room;

import java.util.List;

record RoomRegistrationPayload(List<RoomRegistrationRequest> rooms) {
}
