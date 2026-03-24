package com.example.myapplication;

import java.util.List;

public class GeoResponse {
    public List<Result> results;

    public static class Result {
        public double latitude;
        public double longitude;
        public String name;
        public String country;

        // Added fields from the Open‑Meteo Geocoding API
        public String admin1;   // State / region
    }
}
