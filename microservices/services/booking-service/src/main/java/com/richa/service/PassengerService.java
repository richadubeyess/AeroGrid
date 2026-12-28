package com.richa.service;


import com.richa.model.Passenger;
import com.richa.payload.request.PassengerRequest;

public interface PassengerService {

    Passenger createPassenger(PassengerRequest request, Long userId);
}
