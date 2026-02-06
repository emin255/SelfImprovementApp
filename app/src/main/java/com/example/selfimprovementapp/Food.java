package com.example.selfimprovementapp;

public class Food {
    public String name;
    public double kcal, protein, carb, fat;

    public Food(String name, double kcal, double protein, double carb, double fat) {
        this.name = name;
        this.kcal = kcal;
        this.protein = protein;
        this.carb = carb;
        this.fat = fat;
    }
}