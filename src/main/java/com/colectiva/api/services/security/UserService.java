package com.colectiva.api.services.security;

public interface UserService {

    void registerUser(String username, String rawPassword);
    void addAuthority(String username, String authority);
    void deleteAuthority(String username, String authority);
    void deleteUser(String username);

}
