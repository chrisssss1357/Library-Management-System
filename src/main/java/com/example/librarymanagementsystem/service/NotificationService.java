package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.domain.NotificationType;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.modal.Notification;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.NotificationDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


public interface NotificationService {

    // ==================== BOOK LOAN NOTIFICATION METHODS ====================


    int sendOverdueNotifications();


    int sendDueDateReminders(int daysBeforeDue);


    void sendOverdueNotification(Long bookLoanId);


    void sendDueDateReminder(Long bookLoanId);

    // ==================== USER NOTIFICATION METHODS ====================


    Page<NotificationDTO> getUserNotifications(User user, int page, int size);


//    Page<NotificationDTO> getUnreadNotifications(User user, Pageable pageable);


    Long getUnreadCount(User user);


    NotificationDTO markAsRead(Long notificationId, User user) throws UserException;


    void markAllAsRead(User user);


    void deleteNotification(Long notificationId, User user) throws UserException;


    void deleteAllNotifications(User user);


    Notification createNotification(User user, String title, String message,
                                    NotificationType type, Long relatedEntityId);


    Notification getNotificationById(User user, Long notificationId) throws UserException;
}