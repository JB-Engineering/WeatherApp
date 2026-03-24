package com.example.myapplication;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MainActivity extends AppCompatActivity {

    private AutoCompleteTextView editCity;
    private Button btnSearch;
    private TextView textTemp, textDescription, textHumidity, textWind;
    private Switch switchUnits;

    private GeoApiService geoApiService;
    private WeatherApiService weatherApiService;

    private WeatherResponse.CurrentWeather lastWeather;
    private List<GeoResponse.Result> lastResults = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editCity = findViewById(R.id.editCity);
        btnSearch = findViewById(R.id.btnSearch);
        textTemp = findViewById(R.id.textTemp);
        textDescription = findViewById(R.id.textDescription);
        textHumidity = findViewById(R.id.textHumidity);
        textWind = findViewById(R.id.textWind);
        switchUnits = findViewById(R.id.switchUnits);

        Retrofit geoRetrofit = new Retrofit.Builder()
                .baseUrl("https://geocoding-api.open-meteo.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        Retrofit weatherRetrofit = new Retrofit.Builder()
                .baseUrl("https://api.open-meteo.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        geoApiService = geoRetrofit.create(GeoApiService.class);
        weatherApiService = weatherRetrofit.create(WeatherApiService.class);

        // Autocomplete: fetch suggestions as user types
        editCity.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() >= 2) {
                    searchCitySuggestions(s.toString());
                }
            }
        });

        // When user taps a suggestion
        editCity.setOnItemClickListener((parent, view, position, id) -> {
            if (position < lastResults.size()) {
                GeoResponse.Result selected = lastResults.get(position);
                fetchWeather(selected.latitude, selected.longitude);
            }
        });

        // Manual search button (fallback)
        btnSearch.setOnClickListener(v -> {
            String city = editCity.getText().toString().trim();
            if (city.isEmpty()) {
                editCity.setError("Enter a city");
                return;
            }
            searchCity(city);
        });

        // Unit toggle
        switchUnits.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (lastWeather != null) {
                updateTemperatureDisplay(lastWeather.temperature);
            }
        });
    }

    private void searchCitySuggestions(String query) {
        geoApiService.searchCity(query).enqueue(new Callback<GeoResponse>() {
            @Override
            public void onResponse(Call<GeoResponse> call, Response<GeoResponse> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().results == null)
                    return;

                lastResults = response.body().results;

                List<String> suggestions = new ArrayList<>();
                for (GeoResponse.Result r : lastResults) {
                    String label = r.name;
                    if (r.admin1 != null) label += ", " + r.admin1;
                    if (r.country != null) label += ", " + r.country;
                    suggestions.add(label);
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        MainActivity.this,
                        android.R.layout.simple_dropdown_item_1line,
                        suggestions
                );

                editCity.setAdapter(adapter);
                editCity.showDropDown();
            }

            @Override
            public void onFailure(Call<GeoResponse> call, Throwable t) {}
        });
    }

    private void searchCity(String city) {
        geoApiService.searchCity(city).enqueue(new Callback<GeoResponse>() {
            @Override
            public void onResponse(Call<GeoResponse> call, Response<GeoResponse> response) {
                if (!response.isSuccessful() || response.body() == null ||
                        response.body().results == null || response.body().results.isEmpty()) {

                    Toast.makeText(MainActivity.this, "City not found", Toast.LENGTH_SHORT).show();
                    return;
                }

                GeoResponse.Result result = response.body().results.get(0);
                fetchWeather(result.latitude, result.longitude);
            }

            @Override
            public void onFailure(Call<GeoResponse> call, Throwable t) {
                Toast.makeText(MainActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchWeather(double lat, double lon) {
        weatherApiService.getWeather(lat, lon, true).enqueue(new Callback<WeatherResponse>() {
            @Override
            public void onResponse(Call<WeatherResponse> call, Response<WeatherResponse> response) {
                if (!response.isSuccessful() || response.body() == null ||
                        response.body().current_weather == null) {

                    Toast.makeText(MainActivity.this, "Weather data unavailable", Toast.LENGTH_SHORT).show();
                    return;
                }

                WeatherResponse.CurrentWeather weather = response.body().current_weather;
                lastWeather = weather;

                textDescription.setText("Conditions: " + getWeatherDescription(weather.weathercode));
                textHumidity.setText("Wind Dir: " + weather.winddirection + "°");
                textWind.setText("Wind Speed: " + weather.windspeed + " km/h");

                ImageView weatherIcon = findViewById(R.id.weatherIcon);
                weatherIcon.setImageResource(getWeatherIcon(weather.weathercode));

                updateTemperatureDisplay(weather.temperature);
            }

            @Override
            public void onFailure(Call<WeatherResponse> call, Throwable t) {
                Toast.makeText(MainActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateTemperatureDisplay(double tempC) {
        boolean useF = switchUnits.isChecked();
        double temp = useF ? cToF(tempC) : tempC;
        String unit = useF ? "°F" : "°C";
        textTemp.setText(String.format("Temperature: %.1f%s", temp, unit));
    }

    private double cToF(double c) {
        return (c * 9.0 / 5.0) + 32.0;
    }

    private String getWeatherDescription(int code) {
        switch (code) {
            case 0: return "Clear sky";
            case 1: return "Mainly clear";
            case 2: return "Partly cloudy";
            case 3: return "Overcast";
            case 45: return "Fog";
            case 48: return "Depositing rime fog";
            case 51: return "Light drizzle";
            case 53: return "Moderate drizzle";
            case 55: return "Dense drizzle";
            case 56: return "Light freezing drizzle";
            case 57: return "Dense freezing drizzle";
            case 61: return "Light rain";
            case 63: return "Moderate rain";
            case 65: return "Heavy rain";
            case 66: return "Light freezing rain";
            case 67: return "Heavy freezing rain";
            case 71: return "Light snowfall";
            case 73: return "Moderate snowfall";
            case 75: return "Heavy snowfall";
            case 77: return "Snow grains";
            case 80: return "Light rain showers";
            case 81: return "Moderate rain showers";
            case 82: return "Violent rain showers";
            case 85: return "Light snow showers";
            case 86: return "Heavy snow showers";
            case 95: return "Thunderstorm";
            case 96: return "Thunderstorm with light hail";
            case 99: return "Thunderstorm with heavy hail";
            default: return "Unknown weather";
        }
    }

    private int getWeatherIcon(int code) {
        if (code == 0) return R.drawable.ic_sun;
        if (code == 1 || code == 2 || code == 3) return R.drawable.ic_cloud;
        if (code == 45 || code == 48) return R.drawable.ic_fog;

        if (code == 51 || code == 53 || code == 55 ||
                code == 56 || code == 57 ||
                code == 61 || code == 63 || code == 65 ||
                code == 66 || code == 67 ||
                code == 80 || code == 81 || code == 82)
            return R.drawable.ic_rain;

        if (code == 71 || code == 73 || code == 75 ||
                code == 77 || code == 85 || code == 86)
            return R.drawable.ic_snow;

        if (code == 95 || code == 96 || code == 99)
            return R.drawable.ic_thunder;

        return R.drawable.ic_cloud;
    }
}
