
import csv
import random
import uuid
from decimal import Decimal

# Configuration
TOTAL_RECORDS = 100_000
VALID_RECORDS = 97_000
INVALID_QUANTITY = 1_000
INVALID_PRICE = 1_000
INVALID_SIDE = 1_000

OUTPUT_FILE = "trades_100k_performance.csv"

symbols = [
    "AAPL", "GOOGL", "MSFT", "AMZN",
    "TSLA", "NVDA", "META", "NFLX",
    "INFY", "TCS"
]

sides = ["BUY", "SELL"]

trades = []


def generate_trade_id():
    # Generates a fresh, practically collision-resistant ID
    return "PERF_" + uuid.uuid4().hex.upper()


# Generate valid records
for _ in range(VALID_RECORDS):
    trade = [
        generate_trade_id(),
        random.choice(symbols),
        random.randint(1, 1000),
        f"{random.uniform(10, 5000):.2f}",
        random.choice(sides),
        "NEW"
    ]

    trades.append(trade)


# Generate invalid records: quantity = 0
for _ in range(INVALID_QUANTITY):
    trades.append([
        generate_trade_id(),
        random.choice(symbols),
        0,
        f"{random.uniform(10, 5000):.2f}",
        random.choice(sides),
        "NEW"
    ])


# Generate invalid records: price = 0
for _ in range(INVALID_PRICE):
    trades.append([
        generate_trade_id(),
        random.choice(symbols),
        random.randint(1, 1000),
        "0.00",
        random.choice(sides),
        "NEW"
    ])


# Generate invalid records: side = HOLD
for _ in range(INVALID_SIDE):
    trades.append([
        generate_trade_id(),
        random.choice(symbols),
        random.randint(1, 1000),
        f"{random.uniform(10, 5000):.2f}",
        "HOLD",
        "NEW"
    ])


# Shuffle records so invalid records are distributed
random.shuffle(trades)


# Write CSV
with open(OUTPUT_FILE, "w", newline="", encoding="utf-8") as file:
    writer = csv.writer(file)

    writer.writerow([
        "tradeId",
        "symbol",
        "quantity",
        "price",
        "side",
        "status"
    ])

    writer.writerows(trades)


print("=" * 50)
print("CSV GENERATION COMPLETED")
print("=" * 50)
print(f"Output file       : {OUTPUT_FILE}")
print(f"Total records     : {len(trades)}")
print(f"Valid records     : {VALID_RECORDS}")
print(f"Invalid quantity  : {INVALID_QUANTITY}")
print(f"Invalid price     : {INVALID_PRICE}")
print(f"Invalid side      : {INVALID_SIDE}")
print(f"Total invalid     : {INVALID_QUANTITY + INVALID_PRICE + INVALID_SIDE}")
print("=" * 50)
