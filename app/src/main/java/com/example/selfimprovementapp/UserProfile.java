package com.example.selfimprovementapp;
public class UserProfile {
    public double weight;
    public double height;
    public int age;
    public double multiplier;
    public int offset;
    public String goal;

    // Boş constructor (varsayılan değerler için)
    public UserProfile() {
        this.weight = 80.0;
        this.height = 180.0;
        this.age = 20;
        this.multiplier = 1.2;
        this.offset = 0;
        this.goal = "maintenance";
    }
}