package com.skillovilla.bidding_service.repository;
import com.skillovilla.bidding_service.entity.AuctionEvent;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Optional;

public interface AuctionEventRepository extends JpaRepository<AuctionEvent, Long> {
    Page<AuctionEvent> findByClosingTimeAfter(LocalDateTime now, Pageable pageable);

    Page<AuctionEvent> findByClosingTimeLessThanEqual(LocalDateTime now, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from AuctionEvent e where e.id = :id")
    Optional<AuctionEvent> findByIdForUpdate(@Param("id") Long id);
}