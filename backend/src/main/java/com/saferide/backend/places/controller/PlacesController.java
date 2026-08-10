package com.saferide.backend.places.controller;

import com.saferide.backend.places.dto.EtaResponse;
import com.saferide.backend.places.dto.PlaceDetailsResponse;
import com.saferide.backend.places.dto.PlacePrediction;
import com.saferide.backend.places.dto.ReverseGeocodeResponse;
import com.saferide.backend.places.service.PlacesService;
import com.saferide.backend.shared.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/places")
@RequiredArgsConstructor
public class PlacesController {

    private final PlacesService placesService;

    @GetMapping("/autocomplete")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ApiResponse<List<PlacePrediction>> autocomplete(
            @RequestParam String input,
            @RequestParam String sessionToken,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng
    ) {
        List<PlacePrediction> predictions = placesService.autocomplete(input, sessionToken, lat, lng);
        return ApiResponse.success(predictions, predictions.size() + " suggestion(s) found.");
    }

    @GetMapping("/details")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ApiResponse<PlaceDetailsResponse> details(
            @RequestParam String placeId,
            @RequestParam String sessionToken
    ) {
        PlaceDetailsResponse response = placesService.details(placeId, sessionToken);
        return ApiResponse.success(response, "Place details retrieved.");
    }

    @GetMapping("/reverse-geocode")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ApiResponse<ReverseGeocodeResponse> reverseGeocode(
            @RequestParam double lat,
            @RequestParam double lng
    ) {
        ReverseGeocodeResponse response = placesService.reverseGeocode(lat, lng);
        return ApiResponse.success(response, "Address resolved.");
    }

    @GetMapping("/eta")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<EtaResponse> eta(
            @RequestParam double originLat,
            @RequestParam double originLng,
            @RequestParam double destLat,
            @RequestParam double destLng
    ) {
        EtaResponse response = placesService.eta(originLat, originLng, destLat, destLng);
        return ApiResponse.success(response, "ETA calculated.");
    }
}
