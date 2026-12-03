"""Minimal MCP client for Lunacy's stdio helper (Lunacy.exe -mcp). Use as a module: with Lunacy() as L: L.tool("session", {"operation": "get"})
or from the command line: lunacy_mcp.py TOOL '{"operation": ...}'  (prints the result text)."""
import json, subprocess, sys, threading, queue

EXE = "C:/Programs/Lunacy/Lunacy.exe"


class Lunacy:
    def __enter__(self):
        self.p = subprocess.Popen([EXE, "-mcp"], stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
        self.q = queue.Queue()
        threading.Thread(target=lambda: [self.q.put(l) for l in iter(self.p.stdout.readline, b"")], daemon=True).start()
        self.n = 0
        self.rpc("initialize", {"protocolVersion": "2025-03-26", "capabilities": {}, "clientInfo": {"name": "esaifu-session", "version": "1"}})
        self.send({"jsonrpc": "2.0", "method": "notifications/initialized"})
        return self

    def __exit__(self, *a):
        self.p.terminate()
        try:
            self.p.wait(5)
        except Exception:
            self.p.kill()

    def send(self, msg):
        self.p.stdin.write((json.dumps(msg) + "\n").encode()); self.p.stdin.flush()

    def rpc(self, method, params):
        self.n += 1
        self.send({"jsonrpc": "2.0", "id": self.n, "method": method, "params": params})
        while True:
            r = json.loads(self.q.get(timeout=120))
            if r.get("id") == self.n:
                if "error" in r:
                    raise RuntimeError(r["error"])
                return r["result"]

    def tool(self, name, request):
        res = self.rpc("tools/call", {"name": name, "arguments": {"request": request}})
        text = "".join(c.get("text", "") for c in res.get("content", []))
        try:
            data = json.loads(text)
        except Exception:
            data = text
        if res.get("isError") or (isinstance(data, dict) and data.get("ok") is False):
            raise RuntimeError(text[:3000])
        return data

    def schema(self):
        return self.rpc("tools/list", {})["tools"]


if __name__ == "__main__":
    with Lunacy() as L:
        if sys.argv[1] == "--schema":
            for t in L.schema():
                if len(sys.argv) < 3 or t["name"] == sys.argv[2]:
                    print(t["name"], json.dumps(t.get("inputSchema"))[:int(sys.argv[3]) if len(sys.argv) > 3 else 4000])
        else:
            r = L.tool(sys.argv[1], json.loads(sys.argv[2]))
            print(r if isinstance(r, str) else json.dumps(r, indent=1, ensure_ascii=False))
