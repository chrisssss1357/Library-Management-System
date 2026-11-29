package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.modal.Notification;
import com.example.librarymanagementsystem.modal.NotificationSettings;
import com.example.librarymanagementsystem.modal.User;


public interface NotificationDeliveryService {


    void deliverNotification(Notification notification, NotificationSettings settings);


    void sendEmail(User user, String title, String message);


    void sendPush(User user, String title, String message);
}