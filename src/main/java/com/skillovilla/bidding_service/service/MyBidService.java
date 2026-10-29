package com.skillovilla.bidding_service.service;
import com.skillovilla.bidding_service.dto.MyBidResponse;
import com.skillovilla.bidding_service.entity.Bid;
import com.skillovilla.bidding_service.repository.BidRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class MyBidService {
    private final BidRepository bidRepository;
    public MyBidService(BidRepository bidRepository) {
        this.bidRepository = bidRepository;
    }

    @Transactional(readOnly = true)
    public List<MyBidResponse> getMyBids(Long bidderId) {
        if (bidderId == null || bidderId <= 0) throw new IllegalArgumentException("Bidder ID must be a positive number");
        return bidRepository.findByBidderId(bidderId).stream().map(this::toResponse).toList();
    }

    private MyBidResponse toResponse(Bid bid) {
        return new MyBidResponse(bid.getId(), bid.getEvent().getId(), bid.getEvent().getTitle(), bid.getEvent().getType(), bid.getAmount(), bid.getSubmittedAt());
    }
}