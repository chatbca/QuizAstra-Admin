package com.example.user_p;

public class Category {
    private String id;
    private String name;
    private String description;
    private String color;
    private int questionCount;

    // Default constructor required for Firebase
    public Category() {
    }

    public Category(String id, String name, int questionCount) {
        this.id = id;
        this.name = name;
        this.questionCount = questionCount;
    }

    public Category(String id, String name, String description, String color) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.color = color;
    }

    // Getters
    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getColor() { return color; }
    public int getQuestionCount() { return questionCount; }

    // Setters
    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setColor(String color) { this.color = color; }
    public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }
}
