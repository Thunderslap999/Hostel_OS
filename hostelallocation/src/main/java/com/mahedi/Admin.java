package com.mahedi;

// INHERITANCE: Admin inherits the username and contract from the abstract User class
public class Admin extends User {

    // ENCAPSULATION: fields are private, the password is never stored in plain text
    private final String fullName;
    private final String phone;
    private final String passwordHash;

    public Admin(String username, String fullName, String phone, String passwordHash) {
        super(username);
        this.fullName = fullName;
        this.phone = phone;
        this.passwordHash = passwordHash;
    }

    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }

    // Package-private: only the Database layer needs to know whether the hash must be upgraded
    String getPasswordHash() { return passwordHash; }

    // POLYMORPHISM: Admin's own implementation of the abstract authenticate() method
    @Override
    public boolean authenticate(String inputUser, String inputPass) {
        return username.equals(inputUser) && PasswordHasher.verify(inputPass, passwordHash);
    }

    @Override
    public String getRole() { return "System Admin"; }
}
