package com.example.myapplication;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface GeoApiService {

    @GET("v1/search")
    Call<GeoResponse> searchCity(
            @Query("name") String city
    );
}
