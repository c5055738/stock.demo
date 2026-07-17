import { useEffect, useState } from "react";

export function useStockPrices(symbol) {
  const [requestState, setRequestState] = useState({
    symbol: null,
    prices: [],
    error: "",
    isLoading: false,
  });

  useEffect(() => {
    const controller = new AbortController();
    setRequestState({ symbol, prices: [], error: "", isLoading: true });

    async function fetchPrices() {
      try {
        const response = await fetch(`/api/stocks/${symbol}/prices`, { signal: controller.signal });

        if (!response.ok) {
          throw new Error("Could not load available date range for this stock.");
        }

        const prices = await response.json();
        setRequestState({ symbol, prices, error: "", isLoading: false });
      } catch (error) {
        if (error.name !== "AbortError") {
          setRequestState({ symbol, prices: [], error: error.message, isLoading: false });
        }
      }
    }

    fetchPrices();
    return () => controller.abort();
  }, [symbol]);

  if (requestState.symbol !== symbol) {
    return { prices: [], error: "", isLoading: true };
  }

  return {
    prices: requestState.prices,
    error: requestState.error,
    isLoading: requestState.isLoading,
  };
}
