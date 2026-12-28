package com.richa.service.impl;


import com.richa.client.*;
import com.richa.enums.BookingStatus;
import com.richa.enums.PaymentGateway;
import com.richa.mapper.BookingMapper;
import com.richa.model.Booking;
import com.richa.model.Passenger;
import com.richa.payload.dto.PaymentDTO;
import com.richa.payload.request.BookingRequest;
import com.richa.payload.request.PassengerRequest;
import com.richa.payload.request.PaymentInitiateRequest;
import com.richa.payload.response.*;
import com.richa.repository.BookingRepository;
import com.richa.service.BookingService;
import com.richa.service.PassengerService;
import com.richa.service.TicketService;
import com.richa.service.integration.FareIntegrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {


    private final BookingRepository bookingRepository;
    private final PassengerService passengerService;
    private final TicketService ticketService;
    private final FlightClient flightClient;
    private final FareIntegrationService fareIntegrationService;
    private final SeatClient seatClient;
    private final AncillaryClient ancillaryClient;
    private final PaymentClient paymentClient;
    private final AirlineClient airlineClient;

    @Override
    public PaymentInitiateResponse createBooking(BookingRequest request, Long userId) {

//      step 1: create uniq booking reference
        String bookingReference=generateBookingReference();

//      step 2: create passenger
        Set<Passenger> passengers=new HashSet<>();
        for(PassengerRequest passengerRequest: request.getPassengers()) {
            Passenger passenger=passengerService.createPassenger(passengerRequest, userId);
            passengers.add(passenger);
        }

//        step 3 flight exist
        FlightResponse flightResponse = flightClient.getFlightById(request.getFlightId());

//        step 4: create booking with pending status
        Booking booking= BookingMapper.toEntity(request,
                userId,passengers,bookingReference);

//       airline id from flightResponse
        booking.setAirlineId(flightResponse.getAirline().getId());

//        step 5: set seat instance ids
        List<Long> seatInstanceIds=request.getPassengers().stream()
                .map(PassengerRequest::getSeatInstanceId)
                .collect(Collectors.toList());

        booking.setSeatInstanceIds(seatInstanceIds);

        booking=bookingRepository.save(booking);

//        set booking reference on passengers
        for(Passenger passenger:passengers){
            passenger.setBooking(booking);
        }

//        step 6: generate tickets for booking
        ticketService.generateTicketsForBooking(booking);

//      step 7 : calculate price
//        1. calculate fareTotal
        Double fareTotal =fareIntegrationService.calculateFareTotal(request.getFareId());
//        2. seat price
        Double seatPrice=seatClient.calculateSeatPrice(booking.getSeatInstanceIds());
//        3. ancillary price
        Double ancillaryPrice = 0.0;
        if (booking.getAncillaryIds() != null && !booking.getAncillaryIds().isEmpty()) {
            ancillaryPrice = ancillaryClient.calculateAncillariesPrice(
                    booking.getAncillaryIds()
            );
        }
//        4. meal price
        // Double mealPrice=ancillaryClient.calculateMealPrice(booking.getMealIds());
        Double mealPrice = 0.0;
        if (booking.getMealIds() != null && !booking.getMealIds().isEmpty()) {
            mealPrice = ancillaryClient.calculateMealPrice(
                    booking.getMealIds()
            );
        }
        Double totalPrice=mealPrice+seatPrice+ancillaryPrice;


//        step 8: initiate payment using payment service
        PaymentInitiateRequest paymentRequest=PaymentInitiateRequest.builder()
                .userId(userId)
                .bookingId(booking.getId())
                .amount(totalPrice)
                .gateway(PaymentGateway.RAZORPAY)
                .description("payment for booking : " + bookingReference)
                .build();


        return paymentClient.initiatePayment(paymentRequest);
    }

    @Override
    public BookingResponse updateBooking(Long id, BookingRequest request) {
        return null;
    }

    @Override
    public BookingResponse getBookingById(Long id) throws Exception {
        Booking booking= bookingRepository.findById(id).orElseThrow(
                ()->new Exception("booking not found with id")
        );
        return convertToBookingResponse(booking);
    }

    @Override
    public List<BookingResponse> getAllBookingsByAirline(Long userId,
                                                         String searchQuery,
                                                         BookingStatus status,
                                                         Long flightInstanceId,
                                                         String sortDirection) {
        AirlineResponse airlineResponse=airlineClient.getAirlineByOwner(userId);
        Sort.Direction direction="asc".equalsIgnoreCase(sortDirection)
                ?Sort.Direction.ASC
                :Sort.Direction.DESC;

        Sort sort=Sort.by(direction, "bookingDate");
        List<Booking> bookings=bookingRepository.findByAirlineWithFilter(
                airlineResponse.getId(),
                searchQuery,
                status,
                flightInstanceId,
                sort
        );

        return bookings.stream().map(
                this::convertToBookingResponse
        ).toList();


    }

    @Override
    public List<BookingResponse> getBookingsByUser(Long userId) {
        return bookingRepository.findByUserId(userId)
                .stream().map(this::convertToBookingResponse).toList();
    }

    @Override
    public BookingResponse cancelBooking(Long id) throws Exception {
        Booking booking= bookingRepository.findById(id).orElseThrow(
                ()->new Exception("booking not found with id")
        );
        booking.setStatus(BookingStatus.CANCELLED);
        Booking updated=bookingRepository.save(booking);
        return convertToBookingResponse(updated);
    }

    @Override
    public void deleteBooking(Long id) throws Exception {
        Booking booking= bookingRepository.findById(id).orElseThrow(
                ()->new Exception("booking not found with id")
        );
        bookingRepository.delete(booking);
    }

    private String generateBookingReference(){
        String reference;
        do{
            reference="BK"+ UUID.randomUUID().toString().substring(0,8).toUpperCase();

        }while (
                bookingRepository.existsByBookingReference(reference)
        );
        return reference;
    }

    private BookingResponse convertToBookingResponse(Booking booking){
//        todo : when enable feign cilent use actual responses

        List<FlightCabinAncillaryResponse> ancillaryResponses=new ArrayList<>();
        List<FlightMealResponse> mealResponses=new ArrayList<>();
        PaymentDTO paymentDTO=new PaymentDTO();
        FareResponse fareResponse=new FareResponse();
        FlightResponse flightResponse=new FlightResponse();

        List<SeatInstanceResponse> seatInstanceResponses=new ArrayList<>();
        FlightInstanceResponse flightInstanceResponse=new FlightInstanceResponse();

        return BookingMapper.toResponse(
                booking,
                paymentDTO,
                fareResponse,
                flightResponse,
                flightInstanceResponse,
                ancillaryResponses,
                mealResponses,
                seatInstanceResponses
        );


    }
}
