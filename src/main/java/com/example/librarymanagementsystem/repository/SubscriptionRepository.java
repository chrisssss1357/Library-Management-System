package com.example.librarymanagementsystem.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.librarymanagementsystem.modal.Subscription;


@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {


    @Query("SELECT s FROM Subscription s WHERE s.user.id = :userId " +
            "AND s.isActive = true AND " +
            "s.startDate <= :today AND s.endDate >= :today " +
            "ORDER BY s.endDate DESC"
    )
    Optional<Subscription> findActiveSubscriptionByUserId(
            @Param("userId") Long userId,
            @Param("today") LocalDate today
    );


    List<Subscription> findByUserIdOrderByCreatedAtDesc(Long userId);


    @Query("SELECT s FROM Subscription s WHERE s.isActive = true " +
            "AND s.startDate <= :today AND s.endDate >= :today")
    List<Subscription> findAllActiveSubscriptions(
            @Param("today") LocalDate today

    );


    @Query("SELECT s FROM Subscription s WHERE s.isActive = true " +
            "AND s.endDate < :today")
    List<Subscription> findExpiredActiveSubscriptions(
            @Param("today") LocalDate today);







    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END FROM Subscription s " +
            "WHERE s.user.id = :userId AND s.isActive = true " +
            "AND s.startDate <= :today AND s.endDate >= :today")
    boolean hasActiveSubscription(
            @Param("userId") Long userId,
            @Param("today") LocalDate today
    );

}