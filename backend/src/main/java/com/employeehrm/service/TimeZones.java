package com.employeehrm.service;

import java.time.ZoneId;
import java.util.Map;

/** The time zone of a location such as "Pune, India", so 9 in the morning is 9 where someone works. */
final class TimeZones {
    /** Cities and states whose time differs from the rest of their country below. */
    private static final Map<String, String> PLACES = Map.of(
            "Vancouver, Canada", "America/Vancouver",
            "Austin, USA", "America/Chicago",
            "Texas, USA", "America/Chicago",
            "Chicago, USA", "America/Chicago",
            "California, USA", "America/Los_Angeles",
            "San Francisco, USA", "America/Los_Angeles",
            "Seattle, USA", "America/Los_Angeles");
    private static final Map<String, String> COUNTRIES = Map.ofEntries(
            Map.entry("Australia", "Australia/Sydney"),
            Map.entry("Brazil", "America/Sao_Paulo"),
            Map.entry("Canada", "America/Toronto"),
            Map.entry("France", "Europe/Paris"),
            Map.entry("Germany", "Europe/Berlin"),
            Map.entry("Ghana", "Africa/Accra"),
            Map.entry("India", "Asia/Kolkata"),
            Map.entry("Ireland", "Europe/Dublin"),
            Map.entry("Italy", "Europe/Rome"),
            Map.entry("Japan", "Asia/Tokyo"),
            Map.entry("Morocco", "Africa/Casablanca"),
            Map.entry("Nigeria", "Africa/Lagos"),
            Map.entry("Norway", "Europe/Oslo"),
            Map.entry("Poland", "Europe/Warsaw"),
            Map.entry("Portugal", "Europe/Lisbon"),
            Map.entry("Singapore", "Asia/Singapore"),
            Map.entry("South Africa", "Africa/Johannesburg"),
            Map.entry("Spain", "Europe/Madrid"),
            Map.entry("Türkiye", "Europe/Istanbul"),
            Map.entry("UAE", "Asia/Dubai"),
            Map.entry("UK", "Europe/London"),
            Map.entry("USA", "America/New_York"));

    private TimeZones() {}

    /** The server's own zone for a country that isn't listed. */
    static ZoneId of(String location) {
        String place = location.trim();
        String country = place.substring(place.lastIndexOf(',') + 1).trim();
        String zone = PLACES.getOrDefault(place, COUNTRIES.get(country));
        return zone == null ? ZoneId.systemDefault() : ZoneId.of(zone);
    }
}
