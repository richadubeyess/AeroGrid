package com.richa.event;



import com.richa.client.BookingClient;
import com.richa.enums.SeatAvailabilityStatus;
import com.richa.payload.response.BookingResponse;
import com.richa.payload.response.SeatInstanceResponse;
import com.richa.service.SeatInstanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentEventListener {


    private final BookingClient bookingClient;
    private final SeatInstanceService seatInstanceService;

    @KafkaListener(topics = "payment.completed",groupId = "seat-service-group")
    public void handleBookingConfirmed(PaymentCompletedEvent event){

        BookingResponse bookingResponse=bookingClient.getBookingById(event.getBookingId());

        List<SeatInstanceResponse> seatInstances=bookingResponse.getSeatInstances();

        for(SeatInstanceResponse seatInstanceResponse:seatInstances){
            seatInstanceService.updateSeatInstanceStatus(
                    seatInstanceResponse.getId(),
                    SeatAvailabilityStatus.BOOKED
            );
        }

    }


}

