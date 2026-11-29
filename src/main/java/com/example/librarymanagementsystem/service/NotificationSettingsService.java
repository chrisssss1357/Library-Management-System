package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.modal.NotificationSettings;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.NotificationSettingsDTO;
import com.example.librarymanagementsystem.payload.request.UpdateNotificationSettingsRequest;


public interface NotificationSettingsService {


    NotificationSettingsDTO getSettings(User user);


    NotificationSettings getOrCreateSettings(User user);


    NotificationSettingsDTO updateSettings(User user, UpdateNotificationSettingsRequest request);


    NotificationSettings createDefaultSettings(User user);
}