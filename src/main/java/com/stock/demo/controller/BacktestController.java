package com.stock.demo.controller;

import com.stock.demo.model.BacktestResult;
import com.stock.demo.model.StockData;
import com.stock.demo.service.BacktestingService;
import com.stock.demo.service.CsvLoader;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@CrossOrigin
public class BacktestController {

    private final BacktestingService backtestingService;
    private final CsvLoader csvLoader;

    public BacktestController(BacktestingService backtestingService, CsvLoader csvLoader) {
        this.backtestingService = backtestingService;
        this.csvLoader = csvLoader;
    }

    @GetMapping("/api/backtest/{symbol}")
    public BacktestResult runBacktest(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "20") int shortPeriod,
            @RequestParam(defaultValue = "50") int longPeriod) {

        return backtestingService.runBacktest(symbol, shortPeriod, longPeriod);
    }

    @GetMapping("/api/stocks/{symbol}/prices")
    public List<StockData> getStockPrices(@PathVariable String symbol) {
        String filename = symbol.toUpperCase() + ".csv";
        return csvLoader.loadStockData(filename);
    }

    @GetMapping("/api/health")
    public String healthCheck() {
        return "Stock Decision-Support System backend is running.";
    }
}
