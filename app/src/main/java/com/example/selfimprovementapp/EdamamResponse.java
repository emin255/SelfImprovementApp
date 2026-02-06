package com.example.selfimprovementapp;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class EdamamResponse {
    @SerializedName("calories")
    public double calories;

    @SerializedName("totalNutrients")
    public TotalNutrients totalNutrients;

    public static class TotalNutrients {
        @SerializedName("PROCNT")
        public Nutrient protein;
        @SerializedName("CHOCDF")
        public Nutrient carbs;
        @SerializedName("FAT")
        public Nutrient fat;
    }

    public static class Nutrient {
        @SerializedName("quantity")
        public double quantity;
        @SerializedName("unit")
        public String unit;
    }
}