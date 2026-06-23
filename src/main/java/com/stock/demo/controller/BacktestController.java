package com.stock.demo.controller;

import com.stock.demo.model.BacktestResult;
import com.stock.demo.service.BacktestingService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin
public class BacktestController {

    private final BacktestingService backtestingService;

    public BacktestController(BacktestingService backtestingService) {
        this.backtestingService = backtestingService;
    }

    @GetMapping("/api/backtest/{symbol}")
    public BacktestResult runBacktest(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "20") int shortPeriod,
            @RequestParam(defaultValue = "50") int longPeriod) {

        return backtestingService.runBacktest(symbol, shortPeriod, longPeriod);
    }

    @GetMapping("/api/health")
    public String healthCheck() {
        return "Stock Decision-Support System backend is running.";
    }
}