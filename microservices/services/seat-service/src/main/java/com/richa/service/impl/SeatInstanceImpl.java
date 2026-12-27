package com.richa.service.impl;


import com.richa.enums.SeatAvailabilityStatus;
import com.richa.mapper.SeatInstanceMapper;
import com.richa.model.SeatInstance;
import com.richa.payload.request.SeatRequest;
import com.richa.payload.response.SeatInstanceResponse;
import com.richa.payload.response.SeatResponse;
import com.richa.repository.SeatInstanceRepository;
import com.richa.service.SeatInstanceService;
import com.richa.service.SeatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SeatInstanceImpl implements SeatInstanceService {

    private final SeatInstanceRepository seatInstanceRepository;

    @Override
    public Double calculateSeatPrice(List<Long> seatInstanceIds) {
        List<SeatInstance> seatInstances=seatInstanceRepository.findAllById(seatInstanceIds);

        double price=0;
        for(SeatInstance si:seatInstances){
            double seatPremium=si.getPremiumSupercharge()!=null?
                    si.getPremiumSupercharge():0;
            price+=seatPremium;
        }
        return price;
    }

    @Override
    public SeatInstanceResponse updateSeatInstanceStatus(Long seatInstanceId,
                                                         SeatAvailabilityStatus status) {
        SeatInstance seatInstance=seatInstanceRepository.findById(seatInstanceId).orElse(null);
        if(seatInstance==null){return null;}
        seatInstance.setStatus(status);
        seatInstanceRepository.save(seatInstance);
        return SeatInstanceMapper.toResponse(seatInstance);
    }
}

