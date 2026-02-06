package com.example.selfimprovementapp;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface NutritionApi {
    @GET("fdc/v1/foods/search")
    Call<UsdaResponse> searchFood(
            @Query("api_key") String apiKey,
            @Query("query") String foodName
    );
}