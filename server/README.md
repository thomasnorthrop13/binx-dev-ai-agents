# Binx AI server

The OpenAI API key belongs on the server only. Never put it in `web/index.html`,
the Android app, or a checked-in file.

1. Copy `.env.example` to `.env` in this directory.
2. Set `OPENAI_API_KEY` in `server/.env`. Optionally change `OPENAI_MODEL` to a
   model available to your API account.
3. Install dependencies and start the web app from the repository root:

   ```sh
   python -m pip install -r server/requirements.txt
   cp server/.env.example server/.env
   # Edit server/.env with your API key
   uvicorn app.main:app --app-dir server --host 0.0.0.0 --port 8000
   ```

Without a key, the server runs with simple offline demo replies. OpenAI API
usage is billed separately by OpenAI.

This starter has no user authentication or rate limiting. Do not expose it as a
public service until you add authentication, request quotas, and abuse controls.
