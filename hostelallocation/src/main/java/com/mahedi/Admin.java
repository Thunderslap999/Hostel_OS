package com.mahedi;

// INHERITANCE: Admin inherits properties from the abstract User class
public class Admin extends User {
    
    public Admin(String username, String password) {
        super(username, password);
    }

    // POLYMORPHISM: Implementing the abstract method specifically for the Admin
    @Override
    public boolean authenticate(String inputUser, String inputPass) {
        // Checking if the typed credentials match the exact admin credentials
        return this.username.equals(inputUser) && this.password.equals(inputPass);
    }
}