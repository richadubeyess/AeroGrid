package com.richa.service.interservice;

import com.richa.payload.response.AirlineResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor

public class AirlineIntegrationService {
    public final RestTemplate restTemplate;
    public AirlineResponse getAirlineById(long id) {
        String url = "https://localhost:5002/api/airlines " + id;
        return restTemplate.getForObject(url, AirlineResponse.class);
    }
}
