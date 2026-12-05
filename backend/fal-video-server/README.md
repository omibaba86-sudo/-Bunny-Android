# Bunny fal.ai video backend

This service keeps the fal API key on the server and exposes the endpoint expected by Bunny Android.

## Quick deploy with Render Blueprint

1. In Render, choose **New → Blueprint** and connect this GitHub repository.
2. Render detects the root-level `render.yaml` and provisions the `bunny-fal-video-backend` web service (Node runtime, `backend/fal-video-server` root).
3. In the service Environment page, set:
   - `FAL_KEY`: a secret generated in your fal account.
   - `BUNNY_API_TOKEN`: a unique random secret, minimum 24 characters.
4. Deploy and wait for the service to become Live. Check `https://YOUR-HOST/health`; it should return JSON with `ok:true`.

Alternatively deploy on Railway or another Node 20+ host with root directory `backend/fal-video-server`, build command `npm install`, start command `npm start`, and the same two environment variables.

## Connect Bunny

In Bunny Reel Studio, choose “HTTPS AI Reel Backend सेट करा”. Enter:

- Endpoint: `https://YOUR-HOST/generate-daily-reel`
- Access token: the exact value of `BUNNY_API_TOKEN`

Then submit a topic. Bunny sends the request to this server; the server submits it to fal's `minimax/h3-max/text-to-video` queue and waits for the result before returning an MP4 URL. The Android worker downloads the MP4 into `Movies/Bunny`.

## Cost and output

The default is one 6-second, vertical 9:16, 480P generated clip—not a finished multi-scene 30-second edit. Provider pricing changes; check current model pricing and account limits in your fal dashboard before generating. Generation may take several minutes and Bunny waits for the backend response.

## Security

Never put `FAL_KEY` in the Android app or commit it to Git. Use a unique `BUNNY_API_TOKEN`, keep it private, and rotate it if exposed. The token is stored in Bunny's private app preferences. Keep the Render service private to Bunny by requiring the token on generation requests.
