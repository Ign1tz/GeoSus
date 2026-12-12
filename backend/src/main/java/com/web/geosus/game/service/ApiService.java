package com.web.geosus.game.service;

import com.web.geosus.api.HTTPClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.*;

import static com.web.geosus.api.ApiLocations.LOCATIONS;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApiService {

    public record Location(String name, double lat, double lng) { }

    private static final double DELTA = 0.005;

    public record MatchImages(String crewmateImageUrl, String crewmateLocation, String imposterImageUrl) { }

    private final HTTPClient httpClient;
    private final Random random = new SecureRandom();

    public Location randomLocation() {
        return LOCATIONS.get(random.nextInt(LOCATIONS.size()));
    }

    public MatchImages pickMatchImages(boolean withImposterImage) {
        List<Location> candidates = new ArrayList<>(LOCATIONS);
        Collections.shuffle(candidates, random);

        String crewmateUrl = null;
        String crewmateLocation = null;
        for (Location location : candidates) {
            Optional<String> url = randomImageUrl(location);
            if (url.isEmpty()) {
                continue;
            }
            if (crewmateUrl == null) {
                crewmateUrl = url.get();
                crewmateLocation = location.name();
                if (!withImposterImage) {
                    return new MatchImages(crewmateUrl, crewmateLocation, null);
                }
            } else {
                return new MatchImages(crewmateUrl, crewmateLocation, url.get());
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No Mapillary images available.");
    }

    private Optional<String> randomImageUrl(Location location) {
        try {
            return httpClient.findRandomImage(location.lat(), location.lng(), DELTA)
                    .map(HTTPClient.MapillaryImage::thumbUrl);
        } catch (RestClientException e) {
            log.warn("Mapillary request for {} failed: {}", location.name(), e.getMessage());
            return Optional.empty();
        }
    }
}
