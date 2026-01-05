package com.example.user_p;

public class Quiz {
    private String name;
    private int score;
    private int maxScore;
    private String category;

    // Default constructor required for Firebase
    public Quiz() {
    }
    
    public Quiz(String name, int score, int maxScore) {
        this.name = name;
        this.score = score;
        this.maxScore = maxScore;
    }
    
    public Quiz(String name, int score, int maxScore, String category) {
        this.name = name;
        this.score = score;
        this.maxScore = maxScore;
        this.category = category;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(int maxScore) {
        this.maxScore = maxScore;
    }

    public String getScoreText() {
        return "Score: " + score + "/" + maxScore;
    }

    public int getProgressPercentage() {
        return (score * 100) / maxScore;
    }
    
    public String getCategory() {
        return category;
    }
    
    public void setCategory(String category) {
        this.category = category;
    }
}