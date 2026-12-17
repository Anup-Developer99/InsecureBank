"""Small Windows desktop controller for the local InsecureBankv2 training API."""
import threading
import tkinter as tk
from tkinter import messagebox
import webbrowser

from werkzeug.serving import make_server

from backend.server import app, init_db

HOST = "127.0.0.1"
PORT = 5000
HEALTH_URL = f"http://{HOST}:{PORT}/api/health"


class LocalServer:
    def __init__(self):
        self.httpd = None
        self.thread = None

    @property
    def running(self):
        return self.httpd is not None and self.thread is not None and self.thread.is_alive()

    def start(self):
        if self.running:
            return
        init_db()
        self.httpd = make_server(HOST, PORT, app, threaded=True)
        self.thread = threading.Thread(target=self.httpd.serve_forever, daemon=True)
        self.thread.start()

    def stop(self):
        if self.httpd is not None:
            self.httpd.shutdown()
            self.httpd.server_close()
        self.httpd = None
        self.thread = None


class App:
    def __init__(self, root):
        self.root = root
        self.server = LocalServer()
        root.title("InsecureBankv2 — Local Training Server")
        root.geometry("540x330")
        root.minsize(480, 300)
        root.configure(bg="#f3f6fb")

        tk.Label(root, text="InsecureBankv2", font=("Segoe UI", 21, "bold"),
                 bg="#f3f6fb", fg="#183153").pack(pady=(22, 4))
        tk.Label(root, text="LOCAL SECURITY TRAINING ONLY — NOT A REAL BANK",
                 font=("Segoe UI", 9, "bold"), bg="#f3f6fb", fg="#a04428").pack(pady=(0, 18))

        self.status = tk.StringVar(value="Server stopped")
        tk.Label(root, textvariable=self.status, font=("Segoe UI", 12),
                 bg="#f3f6fb", fg="#26364a").pack(pady=8)

        buttons = tk.Frame(root, bg="#f3f6fb")
        buttons.pack(pady=12)
        tk.Button(buttons, text="Start local server", width=19, command=self.start).grid(row=0, column=0, padx=6, pady=6)
        tk.Button(buttons, text="Stop server", width=19, command=self.stop).grid(row=0, column=1, padx=6, pady=6)
        tk.Button(buttons, text="Open health check", width=19, command=self.open_health).grid(row=1, column=0, padx=6, pady=6)
        tk.Button(buttons, text="Open API guide", width=19, command=self.open_guide).grid(row=1, column=1, padx=6, pady=6)

        tk.Label(root, text=f"Address: {HEALTH_URL}\nOnly this Windows PC can connect; the server binds to 127.0.0.1.",
                 font=("Segoe UI", 9), bg="#f3f6fb", fg="#526276", justify="center").pack(pady=10)
        root.protocol("WM_DELETE_WINDOW", self.close)

    def start(self):
        try:
            self.server.start()
            self.status.set("Running — local server is ready")
        except OSError as exc:
            self.status.set("Could not start the local server")
            messagebox.showerror("Server start failed",
                                 f"Port {PORT} may already be in use.\n\nDetails: {exc}")
        except Exception as exc:
            self.status.set("Could not start the local server")
            messagebox.showerror("Startup error", str(exc))

    def stop(self):
        self.server.stop()
        self.status.set("Server stopped")

    def open_health(self):
        if not self.server.running:
            messagebox.showinfo("Server is stopped", "Click Start local server first.")
            return
        webbrowser.open(HEALTH_URL)

    def open_guide(self):
        messagebox.showinfo(
            "Local training API",
            "Health: GET /api/health\n"
            "Login: POST /api/login\n"
            "Demo accounts: student / 1234 and analyst / 0000\n\n"
            "Use fictional data only. Do not connect this lab to real banking services."
        )

    def close(self):
        self.server.stop()
        self.root.destroy()


if __name__ == "__main__":
    window = tk.Tk()
    App(window)
    window.mainloop()
