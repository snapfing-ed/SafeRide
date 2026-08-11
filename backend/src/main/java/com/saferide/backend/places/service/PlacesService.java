package com.saferide.backend.places.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.saferide.backend.config.PlacesProperties;
import com.saferide.backend.places.dto.EtaResponse;
import com.saferide.backend.places.dto.PlaceDetailsResponse;
import com.saferide.backend.places.dto.PlacePrediction;
import com.saferide.backend.places.dto.ReverseGeocodeResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server-side proxy for Places API (New), classic Geocoding API, and
 * classic Distance Matrix API -- three separate Google products sharing
 * one PLACES_API_KEY (IP-restricted, checked for all three in Cloud
 * Console). Never ships to the mobile client -- see class-level notes
 * on autocomplete() for the full reasoning.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlacesService {

    private final RestTemplate placesRestTemplate;
    private final PlacesProperties placesProperties;

    private static final String AUTOCOMPLETE_URL = "https://places.googleapis.com/v1/places:autocomplete";
    private static final String DETAILS_URL_TEMPLATE = "https://places.googleapis.com/v1/places/%s";
    private static final String GEOCODE_URL = "https://maps.googleapis.com/maps/api/geocode/json";
    private static final String DISTANCE_MATRIX_URL = "https://maps.googleapis.com/maps/api/distancematrix/json";

    private static final int BIAS_RADIUS_METERS = 20_000;

    public List<PlacePrediction> autocomplete(String input, String sessionToken, Double lat, Double lng) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Goog-Api-Key", placesProperties.getApiKey());
        headers.set("X-Goog-FieldMask", "suggestions.placePrediction.placeId,suggestions.placePrediction.text");
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("input", input);
        body.put("sessionToken", sessionToken);
        body.put("includedRegionCodes", List.of("zm"));

        if (lat != null && lng != null) {
            Map<String, Object> center = new LinkedHashMap<>();
            center.put("latitude", lat);
            center.put("longitude", lng);
            Map<String, Object> circle = new LinkedHashMap<>();
            circle.put("center", center);
            circle.put("radius", BIAS_RADIUS_METERS);
            Map<String, Object> locationBias = new LinkedHashMap<>();
            locationBias.put("circle", circle);
            body.put("locationBias", locationBias);
        }

        try {
            ResponseEntity<JsonNode> response = placesRestTemplate.exchange(
                    AUTOCOMPLETE_URL,
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    JsonNode.class
            );
            return parsePredictions(response.getBody());
        } catch (RestClientException e) {
            log.error("Places autocomplete call failed", e);
            return List.of();
        }
    }

    public PlaceDetailsResponse details(String placeId, String sessionToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Goog-Api-Key", placesProperties.getApiKey());
        headers.set("X-Goog-FieldMask", "id,displayName,formattedAddress,location");

        String url = String.format(DETAILS_URL_TEMPLATE, placeId) + "?sessionToken=" + sessionToken;

        ResponseEntity<JsonNode> response = placesRestTemplate.exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(headers),
                JsonNode.class
        );
        return parseDetails(response.getBody());
    }

    public ReverseGeocodeResponse reverseGeocode(double lat, double lng) {
        String url = UriComponentsBuilder.fromHttpUrl(GEOCODE_URL)
                .queryParam("latlng", lat + "," + lng)
                .queryParam("key", placesProperties.getApiKey())
                .toUriString();

        try {
            JsonNode root = placesRestTemplate.getForObject(url, JsonNode.class);
            return parseReverseGeocode(root, lat, lng);
        } catch (RestClientException e) {
            log.error("Reverse geocode call failed", e);
            throw e;
        }
    }

    /**
     * Real driving-time ETA via Distance Matrix API -- not a straight-line
     * estimate. Single origin/destination pair, mode=driving (motorbike
     * isn't a supported mode; driving is the closest approximation).
     */
    public EtaResponse eta(double originLat, double originLng, double destLat, double destLng) {
        String url = UriComponentsBuilder.fromHttpUrl(DISTANCE_MATRIX_URL)
                .queryParam("origins", originLat + "," + originLng)
                .queryParam("destinations", destLat + "," + destLng)
                .queryParam("mode", "driving")
                .queryParam("key", placesProperties.getApiKey())
                .toUriString();

        try {
            JsonNode root = placesRestTemplate.getForObject(url, JsonNode.class);
            return parseEta(root);
        } catch (RestClientException e) {
            log.error("Distance Matrix call failed", e);
            throw e;
        }
    }

    private List<PlacePrediction> parsePredictions(JsonNode root) {
        List<PlacePrediction> predictions = new ArrayList<>();
        if (root == null || !root.has("suggestions")) return predictions;

        for (JsonNode suggestion : root.get("suggestions")) {
            JsonNode prediction = suggestion.path("placePrediction");
            if (prediction.isMissingNode()) continue;

            predictions.add(PlacePrediction.builder()
                    .placeId(prediction.path("placeId").asText(null))
                    .description(prediction.path("text").path("text").asText(null))
                    .build());
        }
        return predictions;
    }

    private PlaceDetailsResponse parseDetails(JsonNode root) {
        if (root == null) {
            throw new RestClientException("No result returned from Place Details API");
        }
        JsonNode location = root.path("location");

        return PlaceDetailsResponse.builder()
                .placeId(root.path("id").asText(null))
                .name(root.path("displayName").path("text").asText(null))
                .formattedAddress(root.path("formattedAddress").asText(null))
                .latitude(location.has("latitude") ? BigDecimal.valueOf(location.get("latitude").asDouble()) : null)
                .longitude(location.has("longitude") ? BigDecimal.valueOf(location.get("longitude").asDouble()) : null)
                .build();
    }

    private ReverseGeocodeResponse parseReverseGeocode(JsonNode root, double lat, double lng) {
        String formattedAddress = null;
        if (root != null && root.has("results") && root.get("results").size() > 0) {
            formattedAddress = root.get("results").get(0).path("formatted_address").asText(null);
        }
        return ReverseGeocodeResponse.builder()
                .formattedAddress(formattedAddress)
                .latitude(BigDecimal.valueOf(lat))
                .longitude(BigDecimal.valueOf(lng))
                .build();
    }

    private EtaResponse parseEta(JsonNode root) {
        if (root == null || !root.has("rows") || root.get("rows").isEmpty()) {
            throw new RestClientException("No result returned from Distance Matrix API");
        }
        JsonNode element = root.get("rows").get(0).path("elements").get(0);
        if (element == null || !"OK".equals(element.path("status").asText())) {
            throw new RestClientException("Distance Matrix returned status: " + (element != null ? element.path("status").asText() : "unknown"));
        }
        JsonNode distance = element.path("distance");
        JsonNode duration = element.path("duration");

        return EtaResponse.builder()
                .distanceMeters(distance.path("value").asInt())
                .distanceText(distance.path("text").asText())
                .durationSeconds(duration.path("value").asInt())
                .durationText(duration.path("text").asText())
                .build();
    }
}
