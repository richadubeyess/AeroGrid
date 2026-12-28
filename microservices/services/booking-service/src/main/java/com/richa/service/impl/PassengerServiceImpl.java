package com.richa.service.impl;


import com.richa.mapper.PassengerMapper;
import com.richa.model.Passenger;
import com.richa.payload.request.PassengerRequest;
import com.richa.repository.PassengerRepository;
import com.richa.service.PassengerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PassengerServiceImpl implements PassengerService {


    private final PassengerRepository passengerRepository;

    @Override
    public Passenger createPassenger(PassengerRequest request, Long userId) {

        Passenger passenger = PassengerMapper.toEntity(request);
        passenger.setPrimaryUserId(userId);
        Passenger saved=passengerRepository.save(passenger);
        return saved;
    }


}

