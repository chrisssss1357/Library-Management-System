package com.example.librarymanagementsystem.repository;

import com.example.librarymanagementsystem.domain.FineStatus;
import com.example.librarymanagementsystem.domain.FineType;
import com.example.librarymanagementsystem.modal.Fine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;


@Repository
public interface FineRepository extends JpaRepository<Fine, Long>, JpaSpecificationExecutor<Fine> {

    // ==================== FIND BY RELATIONSHIPS ====================


    List<Fine> findByBookLoanId(Long bookLoanId);

    @Query("""
        SELECT f FROM Fine f
        WHERE (:userId IS NULL OR f.user.id = :userId)
          AND (:status IS NULL OR f.status = :status)
          AND (:type IS NULL OR f.type = :type)
        ORDER BY f.createdAt DESC
    """)
    Page<Fine> findAllWithFilters(
            @Param("userId") Long userId,
            @Param("status") FineStatus status,
            @Param("type") FineType type,
            Pageable pageable
    );




    Page<Fine> findByUserId(Long userId, Pageable pageable);


    List<Fine> findByUserId(Long userId);

    // ==================== FIND BY STATUS ====================


    Page<Fine> findByStatus(FineStatus status, Pageable pageable);



    // ==================== FIND BY TYPE ====================


    Page<Fine> findByType(FineType type, Pageable pageable);


    List<Fine> findByUserIdAndType(Long userId, FineType type);

    // ==================== AGGREGATION QUERIES ====================


    @Query("SELECT COALESCE(SUM(f.amount - f.amountPaid), 0) FROM Fine f " +
            "WHERE f.user.id = :userId AND f.status IN ('PENDING', 'PARTIALLY_PAID')")
    Long getTotalUnpaidFinesByUserId(@Param("userId") Long userId);


    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM Fine f WHERE f.user.id = :userId")
    Long getTotalFinesByUserId(@Param("userId") Long userId);


    @Query("SELECT COALESCE(SUM(f.amountPaid), 0) FROM Fine f WHERE f.status = 'PAID'")
    Long getTotalCollectedFines();


    @Query("SELECT COALESCE(SUM(f.amount - f.amountPaid), 0) FROM Fine f " +
            "WHERE f.status IN ('PENDING', 'PARTIALLY_PAID')")
    Long getTotalOutstandingFines();

    // ==================== COUNT QUERIES ====================



    long countByStatus(FineStatus status);


    long countByType(FineType type);

    // ==================== DATE RANGE QUERIES ====================



    @Query("SELECT f FROM Fine f WHERE f.paidAt BETWEEN :startDate AND :endDate " +
            "AND f.status = 'PAID'")
    Page<Fine> findPaidFinesByDateRange(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable
    );

    // ==================== WAIVED FINES ====================


    @Query("SELECT f FROM Fine f WHERE f.status = 'WAIVED'")
    Page<Fine> findWaivedFines(Pageable pageable);


    List<Fine> findByWaivedById(Long adminId);

    // ==================== COMPLEX QUERIES ====================


    List<Fine> findByBookLoanIdAndType(Long bookLoanId, FineType type);



    @Query("SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END FROM Fine f " +
            "WHERE f.user.id = :userId AND f.status IN ('PENDING', 'PARTIALLY_PAID')")
    boolean hasUnpaidFines(@Param("userId") Long userId);
}