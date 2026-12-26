package com.mahedi;

// ABSTRACTION: An abstract blueprint for any type of user of the system.
// Concrete user types (e.g. Admin) decide HOW they authenticate.
public abstract class User {
    protected final String username;

    protected User(String username) {
        this.username = username;
    }

    public String getUsername() { return username; }

    // Abstract methods force every child class to define its own behaviour
    public abstract boolean authenticate(String inputUser, String inputPass);

    public abstract String getRole();

    @Override
    public String toString() {
        return getRole() + " (" + username + ")";
    }
}
