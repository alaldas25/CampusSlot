# ClassRoom Booking Portal

### Author
Ritu Kumari
### For
Advanced Programming (CSE201) at IIIT-D

### Languages Used
Java, JavaFX

### Need To Know
Object-Oriented Programming (OOP), Eclipse

### Project Details
[Please find the problem statement here](approjectoption-1-classroomroombookingsystem_14067.pdf)
- #### Additional Features
       - Profile Page For Each User.
       - Students can also be notified of other events (There is a separate section for this)

### Deployment
1. Clone or download the project repo.
2. Move the project to eclipse platform.
3. Change the following images/resources paths:
   - All images in Images directory.
   - AP_Project.csv
   - Post_Conditions.csv

### Project Screenshots
![](https://github.com/28Ritu/Classroom-Booking-System/blob/master/Images/Screenshot%20from%202017-12-24%2012:29:39.png)
![](https://github.com/28Ritu/Classroom-Booking-System/blob/master/Images/Screenshot%20from%202017-12-24%2012:29:47.png)
![](https://github.com/28Ritu/Classroom-Booking-System/blob/master/Images/Screenshot%20from%202017-12-24%2012:29:57.png)
![](https://github.com/28Ritu/Classroom-Booking-System/blob/master/Images/Screenshot%20from%202017-12-24%2012:30:24.png)

### Vercel Deployment (Web Portal)
The web frontend (`src/web/`) and REST API (`api/index.js`) are configured for Vercel via `vercel.json` and `package.json` with zero external npm dependencies:
1. Build command: `node scripts/sync-public.mjs` (syncs `src/web/` to `public/`, `Images/` to `public/images/`, and CSV course data to `api/_data/`).
2. Local Vercel preview & verification:
   - `npm.cmd run build`
   - `npm.cmd run test:vercel`
   - `npm.cmd run dev` (starts preview at `http://localhost:3000`)
3. Deploy with Vercel CLI (`npx vercel --prod`) or connect the repository in the Vercel dashboard (Framework Preset: **Other**).
4. **Environment Variables** (see `.env.example`):
   - Set `AUTH_SECRET` for signing `CBS_SESSION` cookies across serverless instances.
   - Optionally connect **Upstash Redis / Vercel KV** (`KV_REST_API_URL` + `KV_REST_API_TOKEN` or `UPSTASH_REDIS_REST_URL` + `UPSTASH_REDIS_REST_TOKEN`) for durable persistence across cold starts and multiple instances (without KV, serverless `/tmp` + memory resets when lambdas scale/recycle).
