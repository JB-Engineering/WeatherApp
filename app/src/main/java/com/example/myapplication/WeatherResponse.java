package com.example.myapplication;

public class WeatherResponse {

    public CurrentWeather current_weather;

    public static class CurrentWeather {
        public double temperature;
        public double windspeed;
        public double winddirection;
        public int weathercode;
        public String time;
    }
}
