package com.saferide.backend.location.util;

/**
 * Haversine great-circle distance calculator.
 *
 * The actual "find nearby riders" filtering happens in the database via a
 * native SQL Haversine query (RiderProfileRepository.findNearbyOnlineRiders)
 * for performance — this class exists to recompute the same distance in
 * Java for display purposes (NearbyRiderResponse.distanceKm) and for unit
 * testing the formula in isolation without needing a live database.
 */
public final class DistanceCalculator {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private DistanceCalculator() {
        // static utility, no instances
    }

    /**
     * @return distance in kilometers between two lat/lng points.
     */
    public static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }
}
