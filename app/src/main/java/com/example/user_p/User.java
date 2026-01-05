package com.example.user_p;

import java.util.ArrayList;
import java.util.List;

public class User {
    private String id;
    private String name;
    private String email;
    private String phone;
    private int avatarResId;
    private String imageUrl; // optional remote profile image URL
    private String photoBase64; // base64 avatar from user app schema
    private String photoUri;    // uri string from user app schema
    private List<Quiz> quizzes;

    // Default constructor required for Firebase
    public User() {
        this.quizzes = new ArrayList<>();
    }

    public User(String name, String email, String phone, int avatarResId) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.avatarResId = avatarResId;
        this.imageUrl = null;
        this.photoBase64 = null;
        this.photoUri = null;
        this.quizzes = new ArrayList<>();
    }

    public void addQuiz(Quiz quiz) {
        quizzes.add(quiz);
    }


    // getters
    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public int getAvatarResId() { return avatarResId; }
    public String getImageUrl() { return imageUrl; }
    public String getPhotoBase64() { return photoBase64; }
    public String getPhotoUri() { return photoUri; }
    public List<Quiz> getQuizzes() { return quizzes; }

    // setters
    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setAvatarResId(int avatarResId) { this.avatarResId = avatarResId; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setPhotoBase64(String photoBase64) { this.photoBase64 = photoBase64; }
    public void setPhotoUri(String photoUri) { this.photoUri = photoUri; }
    public void setQuizzes(List<Quiz> quizzes) { this.quizzes = quizzes; }
}
