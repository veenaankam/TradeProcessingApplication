
import csv
import random
from decimal import Decimal
from datetime import datetime, timedelta

# Make the output reproducible
random.seed(42)

FILE_NAME = "trades_100k.csv"

SYMBOLS = ["AAPL", "MSFT", "GOOG", "AMZN", "TSLA"]
SIDES = ["BUY", "SELL"]

trades = []

# 1. Generate 95,000 valid trades
for i in range(1, 95001):
    trade = {
        "tradeId": f"TRD{i:06d}",
        "symbol": random.choice(SYMBOLS),
        "quantity": random.randint(1, 10000),
        "price": f"{Decimal(random.randint(1000, 10000000)) / Decimal('100'):.2f}",
        "side": random.choice(SIDES),
        "status": "NEW"
    }
    trades.append(trade)

# 2. Generate 1,000 records with invalid quantity
for i in range(95001, 96001):
    trade = {
        "tradeId": f"TRD{i:06d}",
        "symbol": random.choice(SYMBOLS),
        "quantity": 0,
        "price": "150.75",
        "side": "BUY",
        "status": "NEW"
    }
    trades.append(trade)

# 3. Generate 1,000 records with invalid price
for i in range(96001, 97001):
    trade = {
        "tradeId": f"TRD{i:06d}",
        "symbol": random.choice(SYMBOLS),
        "quantity": 100,
        "price": "0.00",
        "side": "SELL",
        "status": "NEW"
    }
    trades.append(trade)

# 4. Generate 1,000 records with invalid side
for i in range(97001, 98001):
    trade = {
        "tradeId": f"TRD{i:06d}",
        "symbol": random.choice(SYMBOLS),
        "quantity": 100,
        "price": "250.50",
        "side": "HOLD",
        "status": "NEW"
    }
    trades.append(trade)

# 5. Generate 1,000 records with invalid status
for i in range(98001, 99001):
    trade = {
        "tradeId": f"TRD{i:06d}",
        "symbol": random.choice(SYMBOLS),
        "quantity": 100,
        "price": "250.50",
        "side": "BUY",
        "status": "PENDING"
    }
    trades.append(trade)

# 6. Generate 1,000 duplicate records
# Reuse the IDs of the first 1,000 valid trades.
for i in range(1000):
    duplicate_trade = trades[i].copy()
    trades.append(duplicate_trade)

# Mix valid and invalid records throughout the CSV.
random.shuffle(trades)

# Write CSV file
fieldnames = [
    "tradeId",
    "symbol",
    "quantity",
    "price",
    "side",
    "status"
]

with open(FILE_NAME, "w", newline="", encoding="utf-8") as file:
    writer = csv.DictWriter(file, fieldnames=fieldnames)
    writer.writeheader()
    writer.writerows(trades)

print("CSV generation completed!")
print(f"Total records: {len(trades)}")
print("Valid records: 95000")
print("Invalid quantity: 1000")
print("Invalid price: 1000")
print("Invalid side: 1000")
print("Invalid status: 1000")
print("Duplicate records: 1000")
print(f"Output file: {FILE_NAME}")
