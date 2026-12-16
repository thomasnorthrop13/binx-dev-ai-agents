import json
import os
import urllib.request
from collections import defaultdict
from pathlib import Path

from fastapi import FastAPI, HTTPException
from fastapi.responses import FileResponse
from fastapi.staticfiles import StaticFiles
from dotenv import load_dotenv
from pydantic import BaseModel

PROJECT_ROOT = Path(__file__).resolve().parents[2]
WEB_DIR = PROJECT_ROOT / "web"
load_dotenv(PROJECT_ROOT / "server" / ".env")

app = FastAPI(title="Binx AI", version="1.0")
app.mount("/assets", StaticFiles(directory=WEB_DIR / "assets"), name="assets")

conversations = defaultdict(list)


class ChatRequest(BaseModel):
    message: str
    conversation_id: str = "default"


def offline_reply(message: str) -> str:
    text = message.lower()
    if "hello" in text or "hi " in text or text == "hi":
        return "Hello! I'm Binx AI. How can I help you today?"
    if "code" in text or "python" in text or "java" in text:
        return "I can help you understand, design, review, or debug code. Describe the task or paste the relevant snippet."
    if "what can" in text or "help" in text:
        return "I can help with coding, debugging, explanations, planning, and general questions."
    return f"I received your message: \"{message}\". Add an OpenAI API key to enable live model responses."


def openai_reply(message: str, conversation_id: str) -> str:
    api_key = os.getenv("OPENAI_API_KEY")
    if not api_key:
        return offline_reply(message)

    history = conversations[conversation_id][-10:]
    history.append({"role": "user", "content": message})
    payload = json.dumps({
        "model": os.getenv("OPENAI_MODEL", "gpt-4o-mini"),
        "messages": history,
    }).encode("utf-8")

    request = urllib.request.Request(
        "https://api.openai.com/v1/chat/completions",
        data=payload,
        headers={
            "Authorization": f"Bearer {api_key}",
            "Content-Type": "application/json",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            data = json.loads(response.read().decode("utf-8"))
        return data["choices"][0]["message"]["content"]
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"AI provider error: {exc}") from exc


@app.get("/")
def web_app():
    return FileResponse(WEB_DIR / "index.html")


@app.get("/health")
def health():
    return {"status": "ok", "app": "Binx AI"}


@app.get("/manifest.json")
def manifest():
    return FileResponse(WEB_DIR / "manifest.json", media_type="application/manifest+json")


@app.get("/sw.js")
def service_worker():
    return FileResponse(WEB_DIR / "sw.js", media_type="application/javascript")


@app.post("/chat")
def chat(request: ChatRequest):
    message = request.message.strip()
    if not message:
        raise HTTPException(status_code=400, detail="Message cannot be empty")

    reply = openai_reply(message, request.conversation_id)
    conversations[request.conversation_id].append({"role": "user", "content": message})
    conversations[request.conversation_id].append({"role": "assistant", "content": reply})
    return {"reply": reply, "conversation_id": request.conversation_id}
