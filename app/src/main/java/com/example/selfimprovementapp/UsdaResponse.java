package com.example.selfimprovementapp;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class UsdaResponse {
    @SerializedName("foods")
    public List<UsdaFood> foods;

    public static class UsdaFood {
        @SerializedName("description")
        public String description;
        @SerializedName("foodNutrients")
        public List<Nutrient> nutrients;
    }

    public static class Nutrient {
        @SerializedName("nutrientId")
        public int id; // 1008=Kcal, 1003=Protein, 1005=Karb, 1004=Yağ
        @SerializedName("value")
        public double value;
    }
}