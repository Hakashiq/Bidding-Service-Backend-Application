package com.skillovilla.bidding_service.controller;
import com.skillovilla.bidding_service.dto.MyBidResponse;
import com.skillovilla.bidding_service.service.MyBidService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/bids")
public class MyBidController {
    private final MyBidService myBidService;
    public MyBidController(MyBidService myBidService) {
        this.myBidService = myBidService;
    }
    @GetMapping("/my")
    public List<MyBidResponse> getMyBids(@RequestHeader("X-User-Id") Long bidderId) {
        return myBidService.getMyBids(bidderId);
    }
}