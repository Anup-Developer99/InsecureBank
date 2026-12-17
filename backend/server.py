"InsecureBankv2 local-only training API. Uses fictional accounts and data."
import os
import sqlite3
import sys
from pathlib import Path

from flask import Flask, jsonify, request

app = Flask(__name__)


def database_path() -> Path:
    override = os.environ.get("INSECUREBANK_DB_PATH")
    if override:
        path = Path(override).expanduser()
    elif getattr(sys, "frozen", False):
        root = Path(os.environ.get("LOCALAPPDATA", Path.home())) / "InsecureBankv2"
        path = root / "insecurebank_demo.sqlite3"
    else:
        path = Path(__file__).with_name("insecurebank_demo.sqlite3")
    path.parent.mkdir(parents=True, exist_ok=True)
    return path


DB = database_path()


def connect():
    db = sqlite3.connect(DB)
    db.row_factory = sqlite3.Row
    return db


def init_db():
    with connect() as db:
        db.execute("""CREATE TABLE IF NOT EXISTS accounts (
            id INTEGER PRIMARY KEY, username TEXT UNIQUE, pin TEXT, name TEXT, balance INTEGER)""")
        db.execute("""CREATE TABLE IF NOT EXISTS transactions (
            id INTEGER PRIMARY KEY AUTOINCREMENT, account_id INTEGER, details TEXT)""")
        count = db.execute("SELECT COUNT(*) FROM accounts").fetchone()[0]
        if count == 0:
            db.executemany("INSERT INTO accounts(id,username,pin,name,balance) VALUES(?,?,?,?,?)", [
                (1, "student", "1234", "Demo Student", 25000),
                (2, "analyst", "0000", "Demo Analyst", 42000),
            ])
            db.executemany("INSERT INTO transactions(account_id,details) VALUES(?,?)", [
                (1, "Welcome credit +₹25,000"), (2, "Welcome credit +₹42,000")])


@app.get("/api/health")
def health():
    return jsonify(status="ok", purpose="local security training only")


@app.post("/api/login")
def login():
    data = request.get_json(silent=True) or {}
    with connect() as db:
        row = db.execute("SELECT id,name FROM accounts WHERE username=? AND pin=?",
                         (data.get("username", ""), data.get("pin", ""))).fetchone()
    if not row:
        return jsonify(error="Invalid demo credentials"), 401
    return jsonify(account_id=row["id"], name=row["name"])


@app.get("/api/accounts/<int:account_id>")
def account(account_id):
    # LAB FINDING: object lookup has no session/ownership check (read-only IDOR exercise).
    with connect() as db:
        row = db.execute("SELECT id,username,name,balance FROM accounts WHERE id=?",
                         (account_id,)).fetchone()
    if not row:
        return jsonify(error="Account not found"), 404
    return jsonify(dict(row))


@app.post("/api/transfer")
def transfer():
    data = request.get_json(silent=True) or {}
    try:
        source_id = int(data.get("from_id"))
        amount = int(data.get("amount"))
    except (TypeError, ValueError):
        return jsonify(error="Invalid transfer details"), 400
    if amount < 1 or amount > 5000:
        return jsonify(error="Demo transfer limit is ₹5,000"), 400
    with connect() as db:
        source = db.execute("SELECT * FROM accounts WHERE id=? AND pin=?",
                            (source_id, str(data.get("pin", "")))).fetchone()
        target = db.execute("SELECT * FROM accounts WHERE username=?",
                            (data.get("to_username", ""),)).fetchone()
        if not source or not target:
            return jsonify(error="Check demo account, recipient, and PIN"), 400
        if source["balance"] < amount:
            return jsonify(error="Insufficient demo balance"), 400
        db.execute("UPDATE accounts SET balance=balance-? WHERE id=?", (amount, source_id))
        db.execute("UPDATE accounts SET balance=balance+? WHERE id=?", (amount, target["id"]))
        db.execute("INSERT INTO transactions(account_id,details) VALUES(?,?)",
                   (source_id, f"Transfer -₹{amount} to {target['username']}"))
        db.execute("INSERT INTO transactions(account_id,details) VALUES(?,?)",
                   (target["id"], f"Transfer +₹{amount} from {source['username']}"))
    app.logger.info("Demo transfer processed for account_id=%s amount=%s", source_id, amount)
    return jsonify(message="Demo transfer successful")


@app.post("/api/change-pin")
def change_pin():
    data = request.get_json(silent=True) or {}
    new_pin = str(data.get("new_pin", ""))
    if not new_pin.isdigit() or len(new_pin) < 4 or len(new_pin) > 8:
        return jsonify(error="PIN must contain 4–8 digits"), 400
    with connect() as db:
        cur = db.execute("UPDATE accounts SET pin=? WHERE id=?",
                         (new_pin, data.get("account_id")))
        if cur.rowcount == 0:
            return jsonify(error="Account not found"), 404
    return jsonify(message="Demo PIN updated")


@app.get("/api/transactions/<int:account_id>")
def transactions(account_id):
    with connect() as db:
        rows = db.execute("SELECT details FROM transactions WHERE account_id=? ORDER BY id DESC LIMIT 20",
                          (account_id,)).fetchall()
    return jsonify(transactions=[r["details"] for r in rows])


if __name__ == "__main__":
    init_db()
    app.run(host="127.0.0.1", port=5000, debug=False)
