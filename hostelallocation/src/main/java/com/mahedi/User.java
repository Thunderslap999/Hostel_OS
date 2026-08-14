package com.mahedi;

// ABSTRACTION: An abstract blueprint for any type of user
public abstract class User {
    protected String username;
    protected String password;

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    // Abstract method that forces child classes to define how they login
    public abstract boolean authenticate(String inputUser, String inputPass);
}