"""
Small stand-ins for the pandas-ta indicators this project uses.
pandas-ta was removed from requirements.txt (PR 6), so these keep the
same function names, defaults and output column names.
"""
import numpy as np
import pandas as pd


def sma(close: pd.Series, length: int = 10) -> pd.Series:
    return close.rolling(window=length, min_periods=length).mean().rename(f"SMA_{length}")


def rsi(close: pd.Series, length: int = 14) -> pd.Series:
    delta = close.diff()
    gain = delta.clip(lower=0)
    loss = -delta.clip(upper=0)
    # Wilder smoothing, as pandas-ta does
    avg_gain = gain.ewm(alpha=1 / length, adjust=False, min_periods=length).mean()
    avg_loss = loss.ewm(alpha=1 / length, adjust=False, min_periods=length).mean()
    rs = avg_gain / avg_loss
    return (100 - (100 / (1 + rs))).rename(f"RSI_{length}")


def _ema(close: pd.Series, length: int) -> pd.Series:
    """EMA seeded with the simple average of the first `length` values, as pandas-ta does."""
    vals = close.astype("float64").to_numpy(copy=True)
    out = np.full(len(vals), np.nan)
    valid = np.flatnonzero(~np.isnan(vals))
    if len(valid) == 0 or len(vals) - valid[0] < length:
        return pd.Series(out, index=close.index)
    start = valid[0] + length - 1
    out[start] = vals[valid[0] : start + 1].mean()
    alpha = 2 / (length + 1)
    for i in range(start + 1, len(vals)):
        out[i] = alpha * vals[i] + (1 - alpha) * out[i - 1]
    return pd.Series(out, index=close.index)


def macd(close: pd.Series, fast: int = 12, slow: int = 26, signal: int = 9) -> pd.DataFrame:
    line = _ema(close, fast) - _ema(close, slow)
    sig = _ema(line, signal)
    suffix = f"_{fast}_{slow}_{signal}"
    return pd.DataFrame({
        f"MACD{suffix}": line,
        f"MACDh{suffix}": line - sig,
        f"MACDs{suffix}": sig,
    })


def bbands(close: pd.Series, length: int = 5, std: float = 2.0) -> pd.DataFrame:
    mid = close.rolling(window=length, min_periods=length).mean()
    dev = close.rolling(window=length, min_periods=length).std(ddof=1)
    lower = mid - std * dev
    upper = mid + std * dev
    suffix = f"_{length}_{std}"
    return pd.DataFrame({
        f"BBL{suffix}": lower,
        f"BBM{suffix}": mid,
        f"BBU{suffix}": upper,
        f"BBB{suffix}": 100 * (upper - lower) / mid,
        f"BBP{suffix}": (close - lower) / (upper - lower),
    })
