
package com.richa.service.interservice;

import com.richa.payload.response.AircraftResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class AircraftIntegrationService {

    private final RestTemplate restTemplate;

    public AircraftResponse getAircraftById(long id) {
        String url = "http://airline-core-service/api/aircraft/" + id;

        return restTemplate.getForObject(url, AircraftResponse.class);
    }
}


