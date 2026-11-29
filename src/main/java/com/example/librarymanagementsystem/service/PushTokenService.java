package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.modal.PushToken;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.request.PushTokenRequest;

import java.util.List;


public interface PushTokenService {


    PushToken registerToken(User user, PushTokenRequest request) throws UserException;


    void deleteToken(User user, String token) throws UserException;


    List<PushToken> getActiveTokens(User user);
}