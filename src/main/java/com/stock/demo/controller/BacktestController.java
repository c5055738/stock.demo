package com.stock.demo.controller;

import com.stock.demo.model.BacktestResult;
import com.stock.demo.model.StockData;
import com.stock.demo.model.TransactionCostSettings;
import com.stock.demo.service.BacktestingService;
import com.stock.demo.service.CsvLoader;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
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
            @RequestParam(defaultValue = "50") int longPeriod,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(defaultValue = "0") int commissionBps,
            @RequestParam(defaultValue = "0") int slippageBps) {

        TransactionCostSettings costSettings = new TransactionCostSettings(commissionBps, slippageBps);
        return backtestingService.runBacktest(
                symbol,
                shortPeriod,
                longPeriod,
                startDate,
                endDate,
                costSettings
        );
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

    @ExceptionHandler({IllegalArgumentException.class, RuntimeException.class})
    public ResponseEntity<String> handleBacktestError(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }
}
