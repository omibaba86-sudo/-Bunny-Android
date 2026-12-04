# Bunny fal.ai video backend

This service keeps the fal API key on the server and exposes the endpoint expected by Bunny Android.

## Deploy (Render / Railway / any Node 20 host)

1. Create a new web service from this repository.
2. Set the service root directory to `backend/fal-video-server`.
3. Runtime: Node 20 or newer. Build command: leave empty. Start command: `npm start`.
4. Add environment variables:
   - `FAL_KEY`: create a key in your fal account.
   - `BUNNY_API_TOKEN`: create a long random secret (at least 24 characters). Keep it private.
5. Deploy. Verify `https://YOUR-HOST/health` returns `{"ok":true,...}`.

## Connect Bunny

In Bunny Reel Studio, choose “HTTPS AI Reel Backend सेट करा”. Enter:

- Endpoint: `https://YOUR-HOST/generate-daily-reel`
- Access token: the exact value of `BUNNY_API_TOKEN`

Then submit a topic. Bunny sends the request to this server; the server submits it to fal's `minimax/h3-max/text-to-video` queue and waits for the result before returning an MP4 URL. The Android worker downloads the MP4 into `Movies/Bunny`.

## Cost and output

The current conservative default is one 6-second, vertical 9:16, 480P generated clip. fal's published MiniMax H3 Max rate in the linked guide is $0.05/second at 480P (about $0.30 for six seconds, before taxes/other account charges); check current pricing in your fal dashboard before generating. This creates a short video clip, not a finished 30-second multi-scene edit. Generation may take several minutes and the app waits for the backend.

## Security

Never put `FAL_KEY` in the Android app or commit it to Git. Use a unique `BUNNY_API_TOKEN`, keep the backend private to your app, and rotate it if exposed. The token is stored in Bunny's private app preferences.
